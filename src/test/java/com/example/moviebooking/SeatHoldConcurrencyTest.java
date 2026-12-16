package com.example.moviebooking;

import com.example.moviebooking.dto.HoldRequest;
import com.example.moviebooking.dto.HoldResponse;
import com.example.moviebooking.exception.ConflictException;
import com.example.moviebooking.service.SeatHoldService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class SeatHoldConcurrencyTest {
    @Autowired private SeatHoldService holdService;

    @Test
    void onlyOneOfOneHundredUsersCanHoldTheSameSeat() throws Exception {
        int users = 100;
        ExecutorService pool = Executors.newFixedThreadPool(users);
        CountDownLatch ready = new CountDownLatch(users);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successful = new AtomicInteger();
        AtomicInteger conflicts = new AtomicInteger();

        try {
            List<Future<?>> tasks = java.util.stream.IntStream.range(0, users)
                    .mapToObj(i -> pool.submit(() -> {
                        ready.countDown();
                        try {
                            start.await();
                            HoldResponse ignored = holdService.holdSeats(1L,
                                    new HoldRequest("USER-" + i, List.of("A1")));
                            successful.incrementAndGet();
                        } catch (ConflictException ex) {
                            conflicts.incrementAndGet();
                        } catch (InterruptedException ex) {
                            Thread.currentThread().interrupt();
                            throw new RuntimeException(ex);
                        }
                    })).toList();
            ready.await(5, TimeUnit.SECONDS);
            start.countDown();
            for (Future<?> task : tasks) task.get(10, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, successful.get(), "Exactly one request should hold A1");
        assertEquals(99, conflicts.get(), "All other requests should receive a conflict");
    }
}
