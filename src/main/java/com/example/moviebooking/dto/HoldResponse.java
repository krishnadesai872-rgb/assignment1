package com.example.moviebooking.dto;

import com.example.moviebooking.model.HoldStatus;
import java.time.Instant;
import java.util.List;
public record HoldResponse(String holdId, Long showId, String userId, List<String> seatIds,
                           HoldStatus status, Instant expiresAt) { }
