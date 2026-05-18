package com.parkease.spot.controller;

import com.parkease.spot.dto.AddSpotRequest;
import com.parkease.spot.dto.BulkAddSpotRequest;
import com.parkease.spot.dto.SpotResponse;
import com.parkease.spot.entity.SpotType;
import com.parkease.spot.entity.VehicleType;
import com.parkease.spot.service.SpotService;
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
@RequestMapping("/api/v1/spots")
@RequiredArgsConstructor
@Tag(name = "Spot API", description = "Parking spot management and status transitions")
public class SpotController {

    private final SpotService spotService;

    @PostMapping
    @Operation(summary = "Add a single spot (LOT_MANAGER)", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<SpotResponse> addSpot(@Valid @RequestBody AddSpotRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(spotService.addSpot(request));
    }

    @PostMapping("/bulk")
    @Operation(summary = "Bulk add spots (LOT_MANAGER)", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<List<SpotResponse>> addBulkSpots(@Valid @RequestBody BulkAddSpotRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(spotService.addBulkSpots(request));
    }

    @GetMapping("/{spotId}")
    @Operation(summary = "Get spot by ID")
    public ResponseEntity<SpotResponse> getSpotById(@PathVariable Long spotId) {
        return ResponseEntity.ok(spotService.getSpotById(spotId));
    }

    @GetMapping("/lot/{lotId}")
    @Operation(summary = "Get all spots for a lot")
    public ResponseEntity<List<SpotResponse>> getSpotsByLot(@PathVariable Long lotId) {
        return ResponseEntity.ok(spotService.getSpotsByLot(lotId));
    }

    @GetMapping("/lot/{lotId}/available")
    @Operation(summary = "Get available spots for a lot")
    public ResponseEntity<List<SpotResponse>> getAvailableSpots(@PathVariable Long lotId) {
        return ResponseEntity.ok(spotService.getAvailableSpots(lotId));
    }

    @GetMapping("/lot/{lotId}/available/count")
    @Operation(summary = "Count available spots in a lot")
    public ResponseEntity<Map<String, Long>> countAvailableSpots(@PathVariable Long lotId) {
        return ResponseEntity.ok(Map.of("availableSpots", spotService.countAvailableSpots(lotId)));
    }

    @GetMapping("/lot/{lotId}/type/{type}")
    @Operation(summary = "Get spots by type in a lot")
    public ResponseEntity<List<SpotResponse>> getByType(@PathVariable Long lotId,
                                                         @PathVariable SpotType type) {
        return ResponseEntity.ok(spotService.getByTypeAndLot(lotId, type));
    }

    @GetMapping("/lot/{lotId}/vehicle/{vehicleType}")
    @Operation(summary = "Get spots by vehicle type in a lot")
    public ResponseEntity<List<SpotResponse>> getByVehicleType(@PathVariable Long lotId,
                                                                 @PathVariable VehicleType vehicleType) {
        return ResponseEntity.ok(spotService.getByVehicleTypeAndLot(lotId, vehicleType));
    }

    @PutMapping("/{spotId}/reserve")
    @Operation(summary = "Reserve a spot (AVAILABLE → RESERVED)", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<SpotResponse> reserveSpot(@PathVariable Long spotId) {
        return ResponseEntity.ok(spotService.reserveSpot(spotId));
    }

    @PutMapping("/{spotId}/occupy")
    @Operation(summary = "Mark spot as occupied (RESERVED → OCCUPIED)", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<SpotResponse> occupySpot(@PathVariable Long spotId) {
        return ResponseEntity.ok(spotService.occupySpot(spotId));
    }

    @PutMapping("/{spotId}/release")
    @Operation(summary = "Release a spot (OCCUPIED/RESERVED → AVAILABLE)", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<SpotResponse> releaseSpot(@PathVariable Long spotId) {
        return ResponseEntity.ok(spotService.releaseSpot(spotId));
    }

    @PutMapping("/{spotId}")
    @Operation(summary = "Update spot details (LOT_MANAGER)", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<SpotResponse> updateSpot(@PathVariable Long spotId,
                                                    @Valid @RequestBody AddSpotRequest request) {
        return ResponseEntity.ok(spotService.updateSpot(spotId, request));
    }

    @DeleteMapping("/{spotId}")
    @Operation(summary = "Delete a spot (LOT_MANAGER)", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<Map<String, String>> deleteSpot(@PathVariable Long spotId) {
        spotService.deleteSpot(spotId);
        return ResponseEntity.ok(Map.of("message", "Spot deleted successfully"));
    }

    @DeleteMapping("/lot/{lotId}")
    @Operation(summary = "Delete all spots for a lot (LOT_MANAGER)", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<Map<String, String>> deleteSpotsByLot(@PathVariable Long lotId) {
        spotService.deleteSpotsByLot(lotId);
        return ResponseEntity.ok(Map.of("message", "Spots deleted successfully"));
    }
}
