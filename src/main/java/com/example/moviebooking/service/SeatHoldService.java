package com.example.moviebooking.service;

import com.example.moviebooking.dto.HoldRequest;
import com.example.moviebooking.dto.HoldResponse;
import com.example.moviebooking.exception.ConflictException;
import com.example.moviebooking.exception.NotFoundException;
import com.example.moviebooking.model.*;
import com.example.moviebooking.repository.InMemoryRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.locks.ReentrantLock;

@Service
public class SeatHoldService {
    private final InMemoryRepository repository;
    private final Clock clock;
    private final long holdDurationSeconds;

    public SeatHoldService(InMemoryRepository repository, Clock clock,
                           @Value("${booking.hold-duration-seconds:180}") long holdDurationSeconds) {
        this.repository = repository; this.clock = clock; this.holdDurationSeconds = holdDurationSeconds;
    }

    public HoldResponse holdSeats(Long showId, HoldRequest request) {
        ReentrantLock lock = repository.lockForShow(showId);
        lock.lock();
        try {
            requireShow(showId);
            expireHoldsForShow(showId);
            Map<String, Seat> seats = repository.getSeats(showId);

            // Reject duplicate seat IDs instead of silently processing them.
            if (new HashSet<>(request.seatIds()).size() != request.seatIds().size()) {
                throw new ConflictException("The same seat was requested more than once");
            }

            // Validate every seat first. No seat is changed until all pass.
            for (String seatId : request.seatIds()) {
                Seat seat = seats.get(seatId);
                if (seat == null) throw new NotFoundException("Seat not found: " + seatId);
                if (seat.getStatus() != SeatStatus.AVAILABLE) {
                    throw new ConflictException("Seat is not available: " + seatId);
                }
            }

            Instant expiresAt = Instant.now(clock).plusSeconds(holdDurationSeconds);
            String holdId = UUID.randomUUID().toString();
            SeatHold hold = new SeatHold(holdId, showId, request.userId(), request.seatIds(), expiresAt);
            repository.saveHold(hold);
            for (String seatId : request.seatIds()) {
                Seat seat = seats.get(seatId);
                seat.setStatus(SeatStatus.HELD);
                seat.setHoldId(holdId);
            }
            return toResponse(hold);
        } finally {
            lock.unlock();
        }
    }

    public void expireHoldsForShow(Long showId) {
        Instant now = Instant.now(clock);
        for (SeatHold hold : repository.getAllHolds()) {
            if (hold.getShowId().equals(showId)
                    && hold.getStatus() == HoldStatus.ACTIVE
                    && !hold.getExpiresAt().isAfter(now)) {
                Map<String, Seat> seats = repository.getSeats(showId);
                for (String seatId : hold.getSeatIds()) {
                    Seat seat = seats.get(seatId);
                    if (seat != null && hold.getId().equals(seat.getHoldId())) {
                        seat.setStatus(SeatStatus.AVAILABLE);
                        seat.setHoldId(null);
                    }
                }
                hold.setStatus(HoldStatus.EXPIRED);
            }
        }
    }

    public void expireAllActiveHolds() {
        Set<Long> showIds = new HashSet<>();
        for (SeatHold hold : repository.getAllHolds()) showIds.add(hold.getShowId());
        for (Long showId : showIds) {
            ReentrantLock lock = repository.lockForShow(showId);
            lock.lock();
            try { expireHoldsForShow(showId); }
            finally { lock.unlock(); }
        }
    }

    private void requireShow(Long showId) {
        if (repository.getShow(showId) == null) throw new NotFoundException("Show not found: " + showId);
    }

    public HoldResponse toResponse(SeatHold hold) {
        return new HoldResponse(hold.getId(), hold.getShowId(), hold.getUserId(), hold.getSeatIds(),
                hold.getStatus(), hold.getExpiresAt());
    }
}
