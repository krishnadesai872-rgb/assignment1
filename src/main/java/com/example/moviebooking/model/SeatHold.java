package com.example.moviebooking.model;

import java.time.Instant;
import java.util.List;

public class SeatHold {
    private final String id;
    private final Long showId;
    private final String userId;
    private final List<String> seatIds;
    private final Instant expiresAt;
    private HoldStatus status;

    public SeatHold(String id, Long showId, String userId, List<String> seatIds, Instant expiresAt) {
        this.id = id; this.showId = showId; this.userId = userId;
        this.seatIds = List.copyOf(seatIds); this.expiresAt = expiresAt; this.status = HoldStatus.ACTIVE;
    }
    public String getId() { return id; }
    public Long getShowId() { return showId; }
    public String getUserId() { return userId; }
    public List<String> getSeatIds() { return seatIds; }
    public Instant getExpiresAt() { return expiresAt; }
    public HoldStatus getStatus() { return status; }
    public void setStatus(HoldStatus status) { this.status = status; }
}
