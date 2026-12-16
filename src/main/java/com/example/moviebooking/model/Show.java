package com.example.moviebooking.model;

import java.time.Instant;

public record Show(Long id, String movieId, String screenId, Instant startTime) { }
