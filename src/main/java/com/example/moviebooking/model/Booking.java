package com.example.moviebooking.model;

import java.time.Instant;
import java.util.List;

public class Booking {
    private final String id;
    private final String holdId;
    private final Long showId;
    private final String userId;
    private final List<String> seatIds;
    private final Instant createdAt;
    private volatile BookingStatus status;
    private volatile String paymentReference;
    private volatile String failureReason;

    public Booking(String id, SeatHold hold, Instant createdAt) {
        this.id = id; this.holdId = hold.getId(); this.showId = hold.getShowId();
        this.userId = hold.getUserId(); this.seatIds = hold.getSeatIds();
        this.createdAt = createdAt; this.status = BookingStatus.PENDING_PAYMENT;
    }
    public String getId() { return id; }
    public String getHoldId() { return holdId; }
    public Long getShowId() { return showId; }
    public String getUserId() { return userId; }
    public List<String> getSeatIds() { return seatIds; }
    public Instant getCreatedAt() { return createdAt; }
    public BookingStatus getStatus() { return status; }
    public void setStatus(BookingStatus status) { this.status = status; }
    public String getPaymentReference() { return paymentReference; }
    public void setPaymentReference(String paymentReference) { this.paymentReference = paymentReference; }
    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }
}
