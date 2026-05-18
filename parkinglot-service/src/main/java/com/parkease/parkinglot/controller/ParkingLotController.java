package com.parkease.parkinglot.controller;

import com.parkease.parkinglot.dto.CreateLotRequest;
import com.parkease.parkinglot.dto.ParkingLotResponse;
import com.parkease.parkinglot.service.ParkingLotService;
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
@RequestMapping("/api/v1/lots")
@RequiredArgsConstructor
@Tag(name = "Parking Lot API", description = "Parking lot management endpoints")
public class ParkingLotController {

    private final ParkingLotService lotService;

    @PostMapping
    @Operation(summary = "Create a new parking lot (LOT_MANAGER)", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<ParkingLotResponse> createLot(
            @RequestHeader("X-User-Id") Long managerId,
            @Valid @RequestBody CreateLotRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(lotService.createLot(managerId, request));
    }

    @GetMapping("/{lotId}")
    @Operation(summary = "Get lot by ID")
    public ResponseEntity<ParkingLotResponse> getLotById(@PathVariable Long lotId) {
        return ResponseEntity.ok(lotService.getLotById(lotId));
    }

    @GetMapping("/city/{city}")
    @Operation(summary = "Get approved lots by city")
    public ResponseEntity<List<ParkingLotResponse>> getLotsByCity(@PathVariable String city) {
        return ResponseEntity.ok(lotService.getLotsByCity(city));
    }

    @GetMapping("/nearby")
    @Operation(summary = "Get nearby lots using GPS (Haversine formula)")
    public ResponseEntity<List<ParkingLotResponse>> getNearbyLots(
            @RequestParam Double lat,
            @RequestParam Double lng,
            @RequestParam(defaultValue = "10.0") Double radiusKm) {
        return ResponseEntity.ok(lotService.getNearbyLots(lat, lng, radiusKm));
    }

    @GetMapping("/search")
    @Operation(summary = "Search available lots by keyword")
    public ResponseEntity<List<ParkingLotResponse>> searchLots(@RequestParam String keyword) {
        return ResponseEntity.ok(lotService.searchLots(keyword));
    }

    @GetMapping("/manager")
    @Operation(summary = "Get lots managed by current manager", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<List<ParkingLotResponse>> getLotsByManager(
            @RequestHeader("X-User-Id") Long managerId) {
        return ResponseEntity.ok(lotService.getLotsByManager(managerId));
    }

    @PutMapping("/{lotId}")
    @Operation(summary = "Update lot details (LOT_MANAGER)", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<ParkingLotResponse> updateLot(
            @PathVariable Long lotId,
            @RequestHeader("X-User-Id") Long managerId,
            @Valid @RequestBody CreateLotRequest request) {
        return ResponseEntity.ok(lotService.updateLot(lotId, managerId, request));
    }

    @PutMapping("/{lotId}/toggle")
    @Operation(summary = "Toggle lot open/closed (LOT_MANAGER)", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<ParkingLotResponse> toggleOpen(
            @PathVariable Long lotId,
            @RequestHeader("X-User-Id") Long managerId) {
        return ResponseEntity.ok(lotService.toggleOpen(lotId, managerId));
    }

    @DeleteMapping("/{lotId}")
    @Operation(summary = "Delete a lot (LOT_MANAGER/ADMIN)", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<Map<String, String>> deleteLot(
            @PathVariable Long lotId,
            @RequestHeader("X-User-Id") Long managerId,
            @RequestHeader(value = "X-User-Role", defaultValue = "USER") String role) {
        lotService.deleteLot(lotId, managerId, role);
        return ResponseEntity.ok(Map.of("message", "Lot deleted successfully"));
    }

    // Admin endpoints
    @GetMapping("/admin/pending")
    @Operation(summary = "Get pending lot approvals (ADMIN)", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<List<ParkingLotResponse>> getPendingLots() {
        return ResponseEntity.ok(lotService.getPendingLots());
    }

    @PutMapping("/admin/{lotId}/approve")
    @Operation(summary = "Approve a parking lot (ADMIN)", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<ParkingLotResponse> approveLot(@PathVariable Long lotId) {
        return ResponseEntity.ok(lotService.approveLot(lotId));
    }

    @PutMapping("/admin/{lotId}/reject")
    @Operation(summary = "Reject a parking lot (ADMIN)", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<ParkingLotResponse> rejectLot(
            @PathVariable Long lotId,
            @RequestParam String reason) {
        return ResponseEntity.ok(lotService.rejectLot(lotId, reason));
    }

    @GetMapping
    @Operation(summary = "Get all lots (ADMIN)", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<List<ParkingLotResponse>> getAllLots() {
        return ResponseEntity.ok(lotService.getAllLots());
    }

    // Internal endpoints (called by booking-service)
    @PutMapping("/{lotId}/decrement")
    @Operation(summary = "Decrement available spots (internal)")
    public ResponseEntity<Void> decrementSpots(@PathVariable Long lotId) {
        lotService.decrementAvailableSpots(lotId);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{lotId}/increment")
    @Operation(summary = "Increment available spots (internal)")
    public ResponseEntity<Void> incrementSpots(@PathVariable Long lotId) {
        lotService.incrementAvailableSpots(lotId);
        return ResponseEntity.ok().build();
    }
}
