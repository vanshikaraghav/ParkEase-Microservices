package com.parkease.analytics.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;
import java.util.Map;

@FeignClient(name = "booking-service")
public interface BookingServiceClient {

    @GetMapping("/api/v1/bookings/lot/{lotId}")
    List<Map<String, Object>> getBookingsByLot(@PathVariable("lotId") Long lotId);
}
