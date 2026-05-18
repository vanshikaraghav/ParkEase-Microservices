package com.parkease.booking.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;

@FeignClient(name = "parkinglot-service", fallback = ParkingLotClientFallback.class)
public interface ParkingLotClient {

    @PutMapping("/api/v1/lots/{lotId}/decrement")
    void decrementSpots(@PathVariable Long lotId);

    @PutMapping("/api/v1/lots/{lotId}/increment")
    void incrementSpots(@PathVariable("lotId") Long lotId);

    @org.springframework.web.bind.annotation.GetMapping("/api/v1/lots/{lotId}")
    java.util.Map<String, Object> getLotById(@PathVariable("lotId") Long lotId);
}
