package com.example.moviebooking.controller;

import com.example.moviebooking.dto.*;
import com.example.moviebooking.service.SeatHoldService;
import com.example.moviebooking.service.ShowService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/shows")
public class ShowController {
    private final ShowService showService;
    private final SeatHoldService holdService;
    public ShowController(ShowService showService, SeatHoldService holdService) {
        this.showService = showService; this.holdService = holdService;
    }
    @GetMapping("/{showId}/seats")
    public SeatMapResponse getSeats(@PathVariable Long showId) { return showService.getSeatMap(showId); }

    @PostMapping("/{showId}/hold")
    @ResponseStatus(HttpStatus.CREATED)
    public HoldResponse holdSeats(@PathVariable Long showId, @Valid @RequestBody HoldRequest request) {
        return holdService.holdSeats(showId, request);
    }
}
