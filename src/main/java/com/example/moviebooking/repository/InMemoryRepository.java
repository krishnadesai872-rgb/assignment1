package com.example.moviebooking.repository;

import com.example.moviebooking.model.*;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

@Repository
public class InMemoryRepository {
    private final Map<Long, Show> shows = new ConcurrentHashMap<>();
    private final Map<Long, Map<String, Seat>> seatsByShow = new ConcurrentHashMap<>();
    private final Map<String, SeatHold> holds = new ConcurrentHashMap<>();
    private final Map<String, Booking> bookings = new ConcurrentHashMap<>();
    private final Map<String, String> idempotencyKeys = new ConcurrentHashMap<>();
    private final Map<Long, ReentrantLock> showLocks = new ConcurrentHashMap<>();

    @PostConstruct
    public void loadSampleData() {
        Show show = new Show(1L, "MOVIE-101", "SCREEN-1", Instant.now().plusSeconds(3600));
        shows.put(show.id(), show);
        Map<String, Seat> seats = new LinkedHashMap<>();
        for (int row = 0; row < 5; row++) {
            String rowName = String.valueOf((char) ('A' + row));
            for (int col = 1; col <= 10; col++) {
                String seatId = rowName + col;
                seats.put(seatId, new Seat(seatId, show.screenId(), rowName, col));
            }
        }
        seatsByShow.put(show.id(), seats);
    }

    public Show getShow(Long showId) { return shows.get(showId); }
    public Map<String, Seat> getSeats(Long showId) { return seatsByShow.get(showId); }
    public Collection<SeatHold> getAllHolds() { return holds.values(); }
    public SeatHold getHold(String holdId) { return holds.get(holdId); }
    public void saveHold(SeatHold hold) { holds.put(hold.getId(), hold); }
    public Booking getBooking(String bookingId) { return bookings.get(bookingId); }
    public void saveBooking(Booking booking) { bookings.put(booking.getId(), booking); }
    public String getBookingIdByIdempotencyKey(String key) { return idempotencyKeys.get(key); }
    public void saveIdempotencyKey(String key, String bookingId) { idempotencyKeys.put(key, bookingId); }
    public ReentrantLock lockForShow(Long showId) { return showLocks.computeIfAbsent(showId, id -> new ReentrantLock()); }
}
