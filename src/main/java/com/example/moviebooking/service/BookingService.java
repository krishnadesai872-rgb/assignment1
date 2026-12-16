package com.example.moviebooking.service;

import com.example.moviebooking.dto.BookingRequest;
import com.example.moviebooking.exception.ConflictException;
import com.example.moviebooking.exception.GoneException;
import com.example.moviebooking.exception.NotFoundException;
import com.example.moviebooking.model.*;
import com.example.moviebooking.repository.InMemoryRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.locks.ReentrantLock;

@Service
public class BookingService {
    private final InMemoryRepository repository;
    private final SeatHoldService holdService;
    private final PaymentService paymentService;
    private final Clock clock;

    public BookingService(InMemoryRepository repository, SeatHoldService holdService,
                          PaymentService paymentService, Clock clock) {
        this.repository = repository; this.holdService = holdService;
        this.paymentService = paymentService; this.clock = clock;
    }

    public Booking createBooking(BookingRequest request, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new ConflictException("Idempotency-Key header is required");
        }
        SeatHold hold = repository.getHold(request.holdId());
        if (hold == null) throw new NotFoundException("Hold not found: " + request.holdId());
        if (!hold.getUserId().equals(request.userId())) throw new ConflictException("Hold does not belong to this user");

        String scopedKey = request.userId() + ":" + idempotencyKey;
        ReentrantLock lock = repository.lockForShow(hold.getShowId());
        Booking booking;
        lock.lock();
        try {
            // The repository monitor also protects an idempotency key reused across different shows.
            synchronized (repository) {
                String existingBookingId = repository.getBookingIdByIdempotencyKey(scopedKey);
                if (existingBookingId != null) {
                    Booking existing = repository.getBooking(existingBookingId);
                    if (!existing.getHoldId().equals(request.holdId())) {
                        throw new ConflictException("Idempotency key was already used for another booking");
                    }
                    return existing;
                }

                holdService.expireHoldsForShow(hold.getShowId());
                if (hold.getStatus() == HoldStatus.EXPIRED) throw new GoneException("Hold has expired");
                if (hold.getStatus() != HoldStatus.ACTIVE) throw new ConflictException("Hold cannot be booked: " + hold.getStatus());

                // The hold becomes CONFIRMING before payment. Expiry cleanup only releases ACTIVE holds.
                hold.setStatus(HoldStatus.CONFIRMING);
                booking = new Booking(UUID.randomUUID().toString(), hold, Instant.now(clock));
                repository.saveBooking(booking);
                repository.saveIdempotencyKey(scopedKey, booking.getId());
            }
        } finally { lock.unlock(); }

        // Never keep the show lock while calling the simulated downstream payment service.
        PaymentService.PaymentResult payment = paymentService.processPayment(booking.getId());

        lock.lock();
        try {
            if (payment.successful()) {
                for (String seatId : hold.getSeatIds()) {
                    Seat seat = repository.getSeats(hold.getShowId()).get(seatId);
                    if (seat == null || !hold.getId().equals(seat.getHoldId())) {
                        throw new IllegalStateException("Seat/hold state became inconsistent for " + seatId);
                    }
                    seat.setStatus(SeatStatus.BOOKED);
                    seat.setHoldId(null);
                }
                hold.setStatus(HoldStatus.CONFIRMED);
                booking.setPaymentReference(payment.paymentReference());
                booking.setStatus(BookingStatus.CONFIRMED);
            } else {
                for (String seatId : hold.getSeatIds()) {
                    Seat seat = repository.getSeats(hold.getShowId()).get(seatId);
                    if (seat != null && hold.getId().equals(seat.getHoldId())) {
                        seat.setStatus(SeatStatus.AVAILABLE);
                        seat.setHoldId(null);
                    }
                }
                hold.setStatus(HoldStatus.RELEASED);
                booking.setFailureReason(payment.failureReason());
                booking.setStatus(BookingStatus.PAYMENT_FAILED);
            }
            return booking;
        } finally { lock.unlock(); }
    }

    public Booking getBooking(String bookingId) {
        Booking booking = repository.getBooking(bookingId);
        if (booking == null) throw new NotFoundException("Booking not found: " + bookingId);
        return booking;
    }
}
