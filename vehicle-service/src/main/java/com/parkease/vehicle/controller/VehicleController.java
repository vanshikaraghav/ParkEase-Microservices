package com.parkease.vehicle.controller;

import com.parkease.vehicle.dto.VehicleRequest;
import com.parkease.vehicle.dto.VehicleResponse;
import com.parkease.vehicle.service.impl.VehicleServiceImpl;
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
@RequestMapping("/api/v1/vehicles")
@RequiredArgsConstructor
@Tag(name = "Vehicle API", description = "Driver vehicle fleet management")
public class VehicleController {

    private final VehicleServiceImpl vehicleService;

    @PostMapping
    @Operation(summary = "Add a vehicle to your fleet", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<VehicleResponse> addVehicle(
            @RequestHeader("X-User-Id") Long ownerId,
            @Valid @RequestBody VehicleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(vehicleService.addVehicle(ownerId, request));
    }

    @GetMapping("/my")
    @Operation(summary = "Get all my vehicles", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<List<VehicleResponse>> getMyVehicles(@RequestHeader("X-User-Id") Long ownerId) {
        return ResponseEntity.ok(vehicleService.getMyVehicles(ownerId));
    }

    @GetMapping("/{vehicleId}")
    @Operation(summary = "Get vehicle by ID", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<VehicleResponse> getVehicleById(@PathVariable Long vehicleId) {
        return ResponseEntity.ok(vehicleService.getVehicleById(vehicleId));
    }

    @GetMapping("/plate/{plateNumber}")
    @Operation(summary = "Get vehicle by plate number")
    public ResponseEntity<VehicleResponse> getByPlate(@PathVariable String plateNumber) {
        return ResponseEntity.ok(vehicleService.getByPlate(plateNumber));
    }

    @PutMapping("/{vehicleId}")
    @Operation(summary = "Update vehicle details", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<VehicleResponse> updateVehicle(
            @PathVariable Long vehicleId,
            @RequestHeader("X-User-Id") Long ownerId,
            @Valid @RequestBody VehicleRequest request) {
        return ResponseEntity.ok(vehicleService.updateVehicle(vehicleId, ownerId, request));
    }

    @DeleteMapping("/{vehicleId}")
    @Operation(summary = "Deactivate a vehicle", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<Map<String, String>> deleteVehicle(
            @PathVariable Long vehicleId,
            @RequestHeader("X-User-Id") Long ownerId) {
        vehicleService.deleteVehicle(vehicleId, ownerId);
        return ResponseEntity.ok(Map.of("message", "Vehicle deactivated successfully"));
    }

    @PutMapping("/{vehicleId}/default")
    @Operation(summary = "Set vehicle as default", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<VehicleResponse> setDefault(
            @PathVariable Long vehicleId,
            @RequestHeader("X-User-Id") Long ownerId) {
        return ResponseEntity.ok(vehicleService.setDefault(vehicleId, ownerId));
    }
}
