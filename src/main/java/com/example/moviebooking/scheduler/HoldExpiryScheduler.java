package com.example.moviebooking.scheduler;

import com.example.moviebooking.service.SeatHoldService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class HoldExpiryScheduler {
    private final SeatHoldService holdService;
    public HoldExpiryScheduler(SeatHoldService holdService) { this.holdService = holdService; }

    // Background cleanup is a convenience; API operations also perform lazy expiry checks.
    @Scheduled(fixedDelayString = "${booking.expiry-scan-ms:1000}")
    public void releaseExpiredHolds() { holdService.expireAllActiveHolds(); }
}
