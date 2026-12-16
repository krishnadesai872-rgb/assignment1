package com.example.moviebooking.service;

import com.example.moviebooking.dto.SeatMapResponse;
import com.example.moviebooking.dto.SeatResponse;
import com.example.moviebooking.exception.NotFoundException;
import com.example.moviebooking.repository.InMemoryRepository;
import org.springframework.stereotype.Service;

import java.util.concurrent.locks.ReentrantLock;

@Service
public class ShowService {
    private final InMemoryRepository repository;
    private final SeatHoldService holdService;
    public ShowService(InMemoryRepository repository, SeatHoldService holdService) {
        this.repository = repository; this.holdService = holdService;
    }
    public SeatMapResponse getSeatMap(Long showId) {
        ReentrantLock lock = repository.lockForShow(showId);
        lock.lock();
        try {
            if (repository.getShow(showId) == null) throw new NotFoundException("Show not found: " + showId);
            holdService.expireHoldsForShow(showId);
            return new SeatMapResponse(showId, repository.getSeats(showId).values().stream()
                    .map(SeatResponse::from).toList());
        } finally { lock.unlock(); }
    }
}
