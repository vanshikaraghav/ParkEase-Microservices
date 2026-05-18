package com.parkease.booking.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class SpotClientFallback implements SpotClient {

    @Override
    public void reserveSpot(Long spotId) {
        log.error("Spot service unavailable — could not reserve spot {}", spotId);
        throw new RuntimeException("Spot service unavailable. Cannot reserve spot.");
    }

    @Override
    public void occupySpot(Long spotId) {
        log.error("Spot service unavailable — could not occupy spot {}", spotId);
        throw new RuntimeException("Spot service unavailable. Cannot occupy spot.");
    }

    @Override
    public void releaseSpot(Long spotId) {
        log.error("Spot service unavailable — could not release spot {}", spotId);
    }
}
