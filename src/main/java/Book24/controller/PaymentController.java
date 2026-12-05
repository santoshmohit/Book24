package Book24.controller;

import Book24.dto.BookingDtos.PaymentRequest;
import Book24.dto.BookingDtos.PaymentResponse;
import Book24.service.PaymentService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/{bookingId}/pay")
    public PaymentResponse pay(@PathVariable Long bookingId,
                               @RequestBody PaymentRequest request,
                               Authentication authentication) {
        return paymentService.pay(authentication.getName(), bookingId, request);
    }

    @GetMapping("/booking/{bookingId}")
    public List<PaymentResponse> paymentsForBooking(@PathVariable Long bookingId,
                                                    Authentication authentication) {
        return paymentService.paymentsForBooking(authentication.getName(), bookingId);
    }
}