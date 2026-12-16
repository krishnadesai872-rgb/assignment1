package com.example.moviebooking.dto;

import com.example.moviebooking.model.Booking;
import com.example.moviebooking.model.BookingStatus;
import java.time.Instant;
import java.util.List;
public record BookingResponse(String bookingId, String holdId, Long showId, String userId,
                              List<String> seatIds, BookingStatus status, String paymentReference,
                              String failureReason, Instant createdAt) {
    public static BookingResponse from(Booking b) {
        return new BookingResponse(b.getId(), b.getHoldId(), b.getShowId(), b.getUserId(),
                b.getSeatIds(), b.getStatus(), b.getPaymentReference(), b.getFailureReason(), b.getCreatedAt());
    }
}
