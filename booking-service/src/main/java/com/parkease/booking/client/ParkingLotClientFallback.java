package com.parkease.booking.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class ParkingLotClientFallback implements ParkingLotClient {
    @Override
    public void decrementSpots(Long lotId) {
        log.error("ParkingLot service unavailable — could not decrement spots for lot {}", lotId);
    }

    @Override
    public void incrementSpots(Long lotId) {
        log.error("ParkingLot service unavailable — could not increment spots for lot {}", lotId);
    }

    @Override
    public java.util.Map<String, Object> getLotById(Long lotId) {
        log.error("ParkingLot service unavailable — could not get lot {}", lotId);
        return java.util.Collections.emptyMap();
    }
}
