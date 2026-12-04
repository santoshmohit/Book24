package Book24.service;

import Book24.dto.BookingDtos.LockRequest;
import Book24.dto.BookingDtos.LockResponse;
import Book24.entity.Seat;
import Book24.entity.SeatLock;
import Book24.entity.Show;
import Book24.entity.User;
import Book24.repository.BookedSeatRepository;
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
import java.util.List;

@Service
public class SeatLockService {

    private static final int LOCK_MINUTES = 5;

    private final SeatLockRepository seatLockRepository;
    private final BookedSeatRepository bookedSeatRepository;
    private final ShowRepository showRepository;
    private final SeatRepository seatRepository;
    private final UserRepository userRepository;

    public SeatLockService(SeatLockRepository seatLockRepository,
                           BookedSeatRepository bookedSeatRepository,
                           ShowRepository showRepository,
                           SeatRepository seatRepository,
                           UserRepository userRepository) {
        this.seatLockRepository = seatLockRepository;
        this.bookedSeatRepository = bookedSeatRepository;
        this.showRepository = showRepository;
        this.seatRepository = seatRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public LockResponse lock(String email, LockRequest request) {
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

        seatLockRepository.deleteByExpiresAtBefore(now);
        List<SeatLock> existing = seatLockRepository.findByShowIdAndSeatIdIn(show.getId(), request.seatIds());
        for (SeatLock lock : existing) {
            if (!lock.getUser().getId().equals(user.getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Some seats are being held by another user");
            }
        }
        seatLockRepository.deleteAll(existing);
        seatLockRepository.flush();

        LocalDateTime expiresAt = now.plusMinutes(LOCK_MINUTES);
        List<SeatLock> locks = seats.stream()
                .map(seat -> new SeatLock(null, show, seat, user, expiresAt))
                .toList();
        try {
            seatLockRepository.saveAllAndFlush(locks);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A seat was just taken by someone else");
        }
        return new LockResponse(show.getId(), request.seatIds(), expiresAt);
    }

    @Transactional
    public void release(String email, LockRequest request) {
        if (request.seatIds() == null || request.seatIds().isEmpty()) {
            return;
        }
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        List<SeatLock> mine = seatLockRepository
                .findByShowIdAndSeatIdIn(request.showId(), request.seatIds()).stream()
                .filter(lock -> lock.getUser().getId().equals(user.getId()))
                .toList();
        seatLockRepository.deleteAll(mine);
    }

    @Scheduled(fixedRate = 60000)
    @Transactional
    public void clearExpiredLocks() {
        seatLockRepository.deleteByExpiresAtBefore(LocalDateTime.now());
    }
}