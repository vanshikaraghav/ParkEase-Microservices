package com.parkease.parkinglot.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Map;

@FeignClient(name = "spot-service")
public interface SpotClient {

    @DeleteMapping("/api/v1/spots/lot/{lotId}")
    Map<String, String> deleteSpotsByLot(@PathVariable("lotId") Long lotId);
}
