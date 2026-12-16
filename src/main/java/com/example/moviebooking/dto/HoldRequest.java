package com.example.moviebooking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record HoldRequest(
        @NotBlank String userId,
        @NotEmpty List<@NotBlank String> seatIds
) { }
