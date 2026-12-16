package com.example.moviebooking.dto;

import jakarta.validation.constraints.NotBlank;

public record BookingRequest(@NotBlank String holdId, @NotBlank String userId) { }
