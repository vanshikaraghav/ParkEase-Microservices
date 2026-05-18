package com.parkease.booking.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;

@FeignClient(name = "spot-service", fallback = SpotClientFallback.class)
public interface SpotClient {

    @PutMapping("/api/v1/spots/{spotId}/reserve")
    void reserveSpot(@PathVariable Long spotId);

    @PutMapping("/api/v1/spots/{spotId}/occupy")
    void occupySpot(@PathVariable Long spotId);

    @PutMapping("/api/v1/spots/{spotId}/release")
    void releaseSpot(@PathVariable Long spotId);
}
