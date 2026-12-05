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
            String status,
            LocalDateTime expiresAt) {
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

    public record PaymentRequest(String method, Boolean simulateFailure) {
    }

    public record PaymentResponse(
            Long paymentId,
            Long bookingId,
            Double amount,
            String method,
            String status,
            String transactionId,
            LocalDateTime paidAt) {
    }
}