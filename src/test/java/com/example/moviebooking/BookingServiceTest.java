package com.example.moviebooking;

import com.example.moviebooking.dto.BookingRequest;
import com.example.moviebooking.dto.HoldRequest;
import com.example.moviebooking.exception.ConflictException;
import com.example.moviebooking.model.Booking;
import com.example.moviebooking.model.BookingStatus;
import com.example.moviebooking.model.SeatStatus;
import com.example.moviebooking.service.BookingService;
import com.example.moviebooking.service.PaymentService;
import com.example.moviebooking.service.SeatHoldService;
import com.example.moviebooking.service.ShowService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@SpringBootTest
class BookingServiceTest {
    @Autowired private SeatHoldService holdService;
    @Autowired private BookingService bookingService;
    @Autowired private ShowService showService;
    @MockBean private PaymentService paymentService;

    @Test
    void successfulPaymentConfirmsBookingAndIdempotentRetryReturnsSameBooking() {
        when(paymentService.processPayment(anyString()))
                .thenReturn(new PaymentService.PaymentResult(true, "PAY-TEST-1", null));
        var hold = holdService.holdSeats(1L, new HoldRequest("BOOKING-USER", List.of("B1")));
        BookingRequest request = new BookingRequest(hold.holdId(), "BOOKING-USER");

        Booking first = bookingService.createBooking(request, "request-unique-1");
        Booking retry = bookingService.createBooking(request, "request-unique-1");

        assertEquals(BookingStatus.CONFIRMED, first.getStatus());
        assertEquals(first.getId(), retry.getId());
    }

    @Test
    void failedPaymentReleasesAllHeldSeats() {
        when(paymentService.processPayment(anyString()))
                .thenReturn(new PaymentService.PaymentResult(false, null, "Payment declined by test"));
        var hold = holdService.holdSeats(1L, new HoldRequest("FAILED-PAYMENT-USER", List.of("B2", "B3")));

        Booking booking = bookingService.createBooking(
                new BookingRequest(hold.holdId(), "FAILED-PAYMENT-USER"), "failed-payment-key");

        assertEquals(BookingStatus.PAYMENT_FAILED, booking.getStatus());
        var seatMap = showService.getSeatMap(1L);
        assertEquals(SeatStatus.AVAILABLE, seatMap.seats().stream()
                .filter(s -> s.seatId().equals("B2")).findFirst().orElseThrow().status());
        assertEquals(SeatStatus.AVAILABLE, seatMap.seats().stream()
                .filter(s -> s.seatId().equals("B3")).findFirst().orElseThrow().status());
    }

    @Test
    void multiSeatHoldIsAllOrNothingWhenOneSeatIsUnavailable() {
        holdService.holdSeats(1L, new HoldRequest("FIRST-USER", List.of("B4")));

        assertThrows(ConflictException.class, () -> holdService.holdSeats(1L,
                new HoldRequest("SECOND-USER", List.of("B5", "B4"))));

        var seatMap = showService.getSeatMap(1L);
        assertEquals(SeatStatus.AVAILABLE, seatMap.seats().stream()
                .filter(s -> s.seatId().equals("B5")).findFirst().orElseThrow().status());
    }

    @Test
    void concurrentRetryWithSameIdempotencyKeyCreatesOnlyOneBooking() throws Exception {
        when(paymentService.processPayment(anyString()))
                .thenReturn(new PaymentService.PaymentResult(true, "PAY-CONCURRENT", null));
        var hold = holdService.holdSeats(1L, new HoldRequest("IDEMPOTENT-USER", List.of("B6")));
        BookingRequest request = new BookingRequest(hold.holdId(), "IDEMPOTENT-USER");
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<Booking> first = executor.submit(() -> { start.await(); return bookingService.createBooking(request, "same-key"); });
            Future<Booking> second = executor.submit(() -> { start.await(); return bookingService.createBooking(request, "same-key"); });
            start.countDown();
            Booking one = first.get();
            Booking two = second.get();
            assertEquals(one.getId(), two.getId());
        } finally {
            executor.shutdownNow();
        }
    }
}
