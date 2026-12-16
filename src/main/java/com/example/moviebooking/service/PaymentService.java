package com.example.moviebooking.service;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

@Service
public class PaymentService {
    private final Executor executor;
    private final long timeoutMillis;
    private final long minLatencyMillis;
    private final long maxLatencyMillis;
    private final double successRate;

    public PaymentService(@Qualifier("paymentExecutor") Executor executor,
                          @Value("${payment.timeout-ms:3000}") long timeoutMillis,
                          @Value("${payment.min-latency-ms:300}") long minLatencyMillis,
                          @Value("${payment.max-latency-ms:1500}") long maxLatencyMillis,
                          @Value("${payment.success-rate:0.85}") double successRate) {
        if (timeoutMillis <= 0) throw new IllegalArgumentException("payment.timeout-ms must be positive");
        if (minLatencyMillis < 0 || maxLatencyMillis < minLatencyMillis)
            throw new IllegalArgumentException("Payment latency range is invalid");
        if (successRate < 0.0 || successRate > 1.0)
            throw new IllegalArgumentException("payment.success-rate must be between 0.0 and 1.0");
        this.executor = executor;
        this.timeoutMillis = timeoutMillis;
        this.minLatencyMillis = minLatencyMillis;
        this.maxLatencyMillis = maxLatencyMillis;
        this.successRate = successRate;
    }

    public PaymentResult processPayment(String bookingId) {
        try {
            return CompletableFuture.supplyAsync(() -> simulatePayment(), executor)
                    .orTimeout(timeoutMillis, TimeUnit.MILLISECONDS).join();
        } catch (RuntimeException ex) {
            return new PaymentResult(false, null,
                    ex.getCause() instanceof java.util.concurrent.TimeoutException ? "Payment timed out" : "Payment service failed");
        }
    }

    private PaymentResult simulatePayment() {
        long delay = ThreadLocalRandom.current().nextLong(minLatencyMillis, maxLatencyMillis + 1);
        try { Thread.sleep(delay); }
        catch (InterruptedException ex) { Thread.currentThread().interrupt(); return new PaymentResult(false, null, "Payment interrupted"); }
        if (ThreadLocalRandom.current().nextDouble() <= successRate) {
            return new PaymentResult(true, "PAY-" + UUID.randomUUID(), null);
        }
        return new PaymentResult(false, null, "Payment declined by simulator");
    }

    public record PaymentResult(boolean successful, String paymentReference, String failureReason) { }
}
