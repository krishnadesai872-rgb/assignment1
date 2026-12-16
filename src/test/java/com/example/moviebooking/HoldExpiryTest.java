package com.example.moviebooking;

import com.example.moviebooking.dto.BookingRequest;
import com.example.moviebooking.dto.HoldRequest;
import com.example.moviebooking.dto.SeatMapResponse;
import com.example.moviebooking.exception.GoneException;
import com.example.moviebooking.model.SeatStatus;
import com.example.moviebooking.service.BookingService;
import com.example.moviebooking.service.SeatHoldService;
import com.example.moviebooking.service.ShowService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "booking.hold-duration-seconds=1")
class HoldExpiryTest {
    @Autowired private SeatHoldService holdService;
    @Autowired private ShowService showService;
    @Autowired private BookingService bookingService;

    @Test
    void expiredHoldMakesSeatAvailableAgain() throws Exception {
        holdService.holdSeats(1L, new HoldRequest("EXPIRY-USER", List.of("C1")));
        Thread.sleep(1200);

        SeatMapResponse seatMap = showService.getSeatMap(1L);
        SeatStatus status = seatMap.seats().stream()
                .filter(seat -> seat.seatId().equals("C1"))
                .findFirst().orElseThrow().status();

        assertEquals(SeatStatus.AVAILABLE, status);
    }

    @Test
    void expiredHoldCannotBeConfirmedAsBooking() throws Exception {
        var hold = holdService.holdSeats(1L, new HoldRequest("EXPIRED-BOOKING-USER", List.of("C2")));
        Thread.sleep(1200);

        assertThrows(GoneException.class, () -> bookingService.createBooking(
                new BookingRequest(hold.holdId(), "EXPIRED-BOOKING-USER"), "expired-booking-key"));
    }
}
