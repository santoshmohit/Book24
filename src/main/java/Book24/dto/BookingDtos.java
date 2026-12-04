package Book24.dto;

import java.time.LocalDateTime;
import java.util.List;

public class BookingDtos {

    public record BookingRequest(Long showId, List<Long> seatIds) {
    }

    public record BookingResponse(
            Long bookingId,
            String movieTitle,
            String theatreName,
            String screenName,
            LocalDateTime startTime,
            List<String> seats,
            Double totalPrice,
            String status) {
    }

    public record SeatStatus(
            Long seatId,
            String rowLabel,
            Integer seatNumber,
            boolean booked,
            boolean locked) {
    }

    public record LockRequest(Long showId, List<Long> seatIds) {
    }

    public record LockResponse(Long showId, List<Long> seatIds, LocalDateTime expiresAt) {
    }
}