package com.example.moviebooking;

import com.example.moviebooking.service.PaymentService;
import org.junit.jupiter.api.Test;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

class PaymentServiceTest {
    @Test
    void paymentTimeoutIsReturnedAsAFailedPaymentResult() {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            PaymentService paymentService = new PaymentService(
                    executor, 20, 200, 200, 1.0);

            PaymentService.PaymentResult result = paymentService.processPayment("BOOKING-TIMEOUT-TEST");

            assertFalse(result.successful());
            assertEquals("Payment timed out", result.failureReason());
        } finally {
            executor.shutdownNow();
        }
    }
}
