package com.example.moviebooking.dto;

import com.example.moviebooking.model.Seat;
import com.example.moviebooking.model.SeatStatus;

public record SeatResponse(String seatId, String row, int col, SeatStatus status) {
    public static SeatResponse from(Seat seat) {
        return new SeatResponse(seat.getId(), seat.getRow(), seat.getCol(), seat.getStatus());
    }
}
