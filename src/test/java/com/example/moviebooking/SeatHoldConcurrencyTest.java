
package com.example.moviebooking;

import com.example.moviebooking.dto.HoldRequest;
import com.example.moviebooking.dto.HoldResponse;
import com.example.moviebooking.exception.ConflictException;
import com.example.moviebooking.service.SeatHoldService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class SeatHoldConcurrencyTest {

    @Autowired
    private SeatHoldService holdService;

    @Test
    void onlyOneOfOneHundredUsersCanHoldTheSameSeat()
            throws Exception {

        int users = 100;

        ExecutorService pool =
                Executors.newFixedThreadPool(users);

        CountDownLatch ready =
                new CountDownLatch(users);

        CountDownLatch start =
                new CountDownLatch(1);

        AtomicInteger successful =
                new AtomicInteger(0);

        AtomicInteger conflicts =
                new AtomicInteger(0);

        List<Future<?>> tasks = new ArrayList<>();

        try {
            for (int i = 0; i < users; i++) {

                final int userId = i;

                Future<?> task = pool.submit(() -> {

                    ready.countDown();

                    try {
                        start.await();

                        HoldRequest request =
                                new HoldRequest(
                                        "USER-" + userId,
                                        List.of("A1")
                                );

                        HoldResponse response =
                                holdService.holdSeats(1L, request);

                        successful.incrementAndGet();

                    } catch (ConflictException ex) {

                        conflicts.incrementAndGet();

                    } catch (InterruptedException ex) {

                        Thread.currentThread().interrupt();
                        throw new RuntimeException(ex);
                    }
                });

                tasks.add(task);
            }

            assertTrue(
                    ready.await(10, TimeUnit.SECONDS),
                    "All threads should be ready"
            );

            start.countDown();

            for (Future<?> task : tasks) {
                task.get(15, TimeUnit.SECONDS);
            }

        } finally {

            start.countDown();
            pool.shutdownNow();

            assertTrue(
                    pool.awaitTermination(10, TimeUnit.SECONDS),
                    "Thread pool should terminate"
            );
        }

        assertEquals(
                1,
                successful.get(),
                "Exactly one user should hold the seat"
        );

        assertEquals(
                99,
                conflicts.get(),
                "Other users should receive conflicts"
        );
    }
}
