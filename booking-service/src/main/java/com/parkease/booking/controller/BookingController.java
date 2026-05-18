package com.parkease.booking.controller;

import com.parkease.booking.dto.*;
import com.parkease.booking.service.BookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/bookings")
@RequiredArgsConstructor
@Tag(name = "Booking API", description = "Core booking lifecycle: create, check-in, check-out, cancel, extend")
public class BookingController {

    private final BookingService bookingService;

    @PostMapping
    @Operation(summary = "Create a booking (DRIVER)", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<BookingResponse> createBooking(
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody CreateBookingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bookingService.createBooking(userId, request));
    }

    @GetMapping("/{bookingId}")
    @Operation(summary = "Get booking by ID", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<BookingResponse> getBookingById(@PathVariable Long bookingId) {
        return ResponseEntity.ok(bookingService.getBookingById(bookingId));
    }

    @GetMapping("/my")
    @Operation(summary = "Get current user bookings", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<List<BookingResponse>> getMyBookings(@RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(bookingService.getBookingsByUser(userId));
    }

    @GetMapping("/my/active")
    @Operation(summary = "Get current user active/reserved bookings", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<List<BookingResponse>> getActiveBookings(@RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(bookingService.getActiveBookings(userId));
    }

    @PutMapping("/{bookingId}/cancel")
    @Operation(summary = "Cancel a booking", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<BookingResponse> cancelBooking(
            @PathVariable Long bookingId,
            @RequestHeader("X-User-Id") Long userId,
            @RequestParam(defaultValue = "Cancelled by user") String reason) {
        return ResponseEntity.ok(bookingService.cancelBooking(bookingId, userId, reason));
    }

    @PutMapping("/{bookingId}/checkin")
    @Operation(summary = "Check in (RESERVED → ACTIVE)", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<BookingResponse> checkIn(
            @PathVariable Long bookingId,
            @RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(bookingService.checkIn(bookingId, userId));
    }

    @PutMapping("/{bookingId}/checkout")
    @Operation(summary = "Check out (ACTIVE → COMPLETED) — computes fare", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<BookingResponse> checkOut(
            @PathVariable Long bookingId,
            @RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(bookingService.checkOut(bookingId, userId));
    }

    @PutMapping("/{bookingId}/extend")
    @Operation(summary = "Extend booking end time", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<BookingResponse> extendBooking(
            @PathVariable Long bookingId,
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody ExtendBookingRequest request) {
        return ResponseEntity.ok(bookingService.extendBooking(bookingId, userId, request));
    }

    // Manager / Admin
    @GetMapping("/lot/{lotId}")
    @Operation(summary = "Get bookings for a lot (LOT_MANAGER/ADMIN)", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<List<BookingResponse>> getBookingsByLot(@PathVariable Long lotId) {
        return ResponseEntity.ok(bookingService.getBookingsByLot(lotId));
    }

    @GetMapping("/lot/{lotId}/count")
    @Operation(summary = "Count active bookings for a lot")
    public ResponseEntity<Map<String, Long>> countActiveBookings(
            @PathVariable Long lotId,
            @RequestParam(defaultValue = "ACTIVE") String status) {
        return ResponseEntity.ok(Map.of("count", bookingService.countByLotAndStatus(lotId, status)));
    }

    @GetMapping
    @Operation(summary = "Get all bookings (ADMIN)", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<List<BookingResponse>> getAllBookings() {
        return ResponseEntity.ok(bookingService.getAllBookings());
    }
}
