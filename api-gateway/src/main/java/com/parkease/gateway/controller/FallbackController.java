package com.parkease.gateway.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/fallback")
public class FallbackController {

    @GetMapping("/auth")
    public ResponseEntity<Map<String, String>> authFallback() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(Map.of("error", "Auth Service is currently unavailable. Please try again later."));
    }

    @GetMapping("/lots")
    public ResponseEntity<Map<String, String>> lotsFallback() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(Map.of("error", "Parking Lot Service is currently unavailable. Please try again later."));
    }

    @GetMapping("/spots")
    public ResponseEntity<Map<String, String>> spotsFallback() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(Map.of("error", "Spot Service is currently unavailable. Please try again later."));
    }

    @GetMapping("/bookings")
    public ResponseEntity<Map<String, String>> bookingsFallback() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(Map.of("error", "Booking Service is currently unavailable. Please try again later."));
    }

    @GetMapping("/payments")
    public ResponseEntity<Map<String, String>> paymentsFallback() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(Map.of("error", "Payment Service is currently unavailable. Please try again later."));
    }

    @GetMapping("/vehicles")
    public ResponseEntity<Map<String, String>> vehiclesFallback() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(Map.of("error", "Vehicle Service is currently unavailable. Please try again later."));
    }

    @GetMapping("/notifications")
    public ResponseEntity<Map<String, String>> notificationsFallback() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(Map.of("error", "Notification Service is currently unavailable. Please try again later."));
    }

    @GetMapping("/analytics")
    public ResponseEntity<Map<String, String>> analyticsFallback() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(Map.of("error", "Analytics Service is currently unavailable. Please try again later."));
    }
}
