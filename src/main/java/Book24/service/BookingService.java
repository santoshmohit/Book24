package Book24.service;

import Book24.dto.BookingDtos.BookingRequest;
import Book24.dto.BookingDtos.BookingResponse;
import Book24.entity.BookedSeat;
import Book24.entity.Booking;
import Book24.entity.Seat;
import Book24.entity.SeatLock;
import Book24.entity.Show;
import Book24.entity.User;
import Book24.repository.BookedSeatRepository;
import Book24.repository.BookingRepository;
import Book24.repository.PaymentRepository;
import Book24.repository.SeatLockRepository;
import Book24.repository.SeatRepository;
import Book24.repository.ShowRepository;
import Book24.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class BookingService {

    private static final int PAYMENT_WINDOW_MINUTES = 5;

    private final BookingRepository bookingRepository;
    private final BookedSeatRepository bookedSeatRepository;
    private final ShowRepository showRepository;
    private final SeatRepository seatRepository;
    private final UserRepository userRepository;
    private final SeatLockRepository seatLockRepository;
    private final PaymentRepository paymentRepository;

    public BookingService(BookingRepository bookingRepository,
                          BookedSeatRepository bookedSeatRepository,
                          ShowRepository showRepository,
                          SeatRepository seatRepository,
                          UserRepository userRepository,
                          SeatLockRepository seatLockRepository,
                          PaymentRepository paymentRepository) {
        this.bookingRepository = bookingRepository;
        this.bookedSeatRepository = bookedSeatRepository;
        this.showRepository = showRepository;
        this.seatRepository = seatRepository;
        this.userRepository = userRepository;
        this.seatLockRepository = seatLockRepository;
        this.paymentRepository = paymentRepository;
    }

    @Transactional
    public BookingResponse book(String email, BookingRequest request) {
        if (request.seatIds() == null || request.seatIds().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select at least one seat");
        }
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        Show show = showRepository.findById(request.showId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Show not found"));
        LocalDateTime now = LocalDateTime.now();
        if (show.getStartTime().isBefore(now)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This show has already started");
        }

        List<Seat> seats = seatRepository.findAllById(request.seatIds());
        if (seats.size() != request.seatIds().size()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Some seats do not exist");
        }
        for (Seat seat : seats) {
            if (!seat.getScreen().getId().equals(show.getScreen().getId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A seat does not belong to this screen");
            }
        }
        if (bookedSeatRepository.existsByShowIdAndSeatIdIn(show.getId(), request.seatIds())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "One or more seats are already booked");
        }

        List<SeatLock> locks = seatLockRepository.findByShowIdAndSeatIdIn(show.getId(), request.seatIds());
        for (SeatLock lock : locks) {
            boolean active = lock.getExpiresAt().isAfter(now);
            if (active && !lock.getUser().getId().equals(user.getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Some seats are being held by another user");
            }
        }

        Booking booking = new Booking(null, user, show, "PENDING_PAYMENT",
                show.getPrice() * seats.size(), now, now.plusMinutes(PAYMENT_WINDOW_MINUTES));
        booking = bookingRepository.save(booking);

        List<BookedSeat> rows = new ArrayList<>();
        for (Seat seat : seats) {
            rows.add(new BookedSeat(null, booking, show, seat));
        }
        try {
            bookedSeatRepository.saveAllAndFlush(rows);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A seat was just booked by someone else");
        }
        seatLockRepository.deleteAll(locks);
        return toResponse(booking, seats);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> myBookings(String email) {
        return bookingRepository.findByUserEmailOrderByCreatedAtDesc(email).stream()
                .map(b -> toResponse(b, bookedSeatRepository.findByBookingId(b.getId()).stream()
                        .map(BookedSeat::getSeat).toList()))
                .toList();
    }

    @Transactional
    public BookingResponse cancel(String email, Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));
        if (!booking.getUser().getEmail().equals(email)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This is not your booking");
        }
        String status = booking.getStatus();
        if (!"CONFIRMED".equals(status) && !"PENDING_PAYMENT".equals(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This booking cannot be cancelled");
        }
        if (booking.getShow().getStartTime().isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This show has already started");
        }
        List<BookedSeat> rows = bookedSeatRepository.findByBookingId(bookingId);
        List<Seat> seats = rows.stream().map(BookedSeat::getSeat).toList();
        bookedSeatRepository.deleteAll(rows);
        paymentRepository.findFirstByBookingIdAndStatus(bookingId, "SUCCESS").ifPresent(payment -> {
            payment.setStatus("REFUNDED");
            paymentRepository.save(payment);
        });
        booking.setStatus("CANCELLED");
        bookingRepository.save(booking);
        return toResponse(booking, seats);
    }

    @Scheduled(fixedRate = 60000)
    @Transactional
    public void expireUnpaidBookings() {
        List<Booking> expired = bookingRepository
                .findByStatusAndExpiresAtBefore("PENDING_PAYMENT", LocalDateTime.now());
        for (Booking booking : expired) {
            bookedSeatRepository.deleteAll(bookedSeatRepository.findByBookingId(booking.getId()));
            booking.setStatus("EXPIRED");
            bookingRepository.save(booking);
        }
    }

    private BookingResponse toResponse(Booking booking, List<Seat> seats) {
        Show show = booking.getShow();
        List<String> labels = seats.stream()
                .map(s -> s.getRowLabel() + s.getSeatNumber())
                .sorted()
                .toList();
        return new BookingResponse(
                booking.getId(),
                show.getMovie().getTitle(),
                show.getScreen().getTheatre().getName(),
                show.getScreen().getName(),
                show.getStartTime(),
                labels,
                booking.getTotalPrice(),
                booking.getStatus(),
                booking.getExpiresAt());
    }
}