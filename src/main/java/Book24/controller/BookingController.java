package Book24.controller;

import Book24.dto.BookingDtos.BookingRequest;
import Book24.dto.BookingDtos.BookingResponse;
import Book24.dto.BookingDtos.LockRequest;
import Book24.dto.BookingDtos.LockResponse;
import Book24.service.BookingService;
import Book24.service.SeatLockService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;
    private final SeatLockService seatLockService;

    public BookingController(BookingService bookingService, SeatLockService seatLockService) {
        this.bookingService = bookingService;
        this.seatLockService = seatLockService;
    }

    @PostMapping
    public BookingResponse book(@RequestBody BookingRequest request, Authentication authentication) {
        return bookingService.book(authentication.getName(), request);
    }

    @GetMapping("/my")
    public List<BookingResponse> myBookings(Authentication authentication) {
        return bookingService.myBookings(authentication.getName());
    }

    @PostMapping("/{id}/cancel")
    public BookingResponse cancel(@PathVariable Long id, Authentication authentication) {
        return bookingService.cancel(authentication.getName(), id);
    }

    @PostMapping("/lock")
    public LockResponse lock(@RequestBody LockRequest request, Authentication authentication) {
        return seatLockService.lock(authentication.getName(), request);
    }

    @PostMapping("/unlock")
    public void unlock(@RequestBody LockRequest request, Authentication authentication) {
        seatLockService.release(authentication.getName(), request);
    }
}