package com.parkease.spot.service;

import com.parkease.spot.dto.AddSpotRequest;
import com.parkease.spot.dto.BulkAddSpotRequest;
import com.parkease.spot.dto.SpotResponse;
import com.parkease.spot.entity.SpotType;
import com.parkease.spot.entity.VehicleType;

import java.util.List;

public interface SpotService {
    SpotResponse addSpot(AddSpotRequest request);
    List<SpotResponse> addBulkSpots(BulkAddSpotRequest request);
    SpotResponse getSpotById(Long spotId);
    List<SpotResponse> getSpotsByLot(Long lotId);
    List<SpotResponse> getAvailableSpots(Long lotId);
    List<SpotResponse> getByTypeAndLot(Long lotId, SpotType type);
    List<SpotResponse> getByVehicleTypeAndLot(Long lotId, VehicleType vehicleType);
    SpotResponse reserveSpot(Long spotId);
    SpotResponse occupySpot(Long spotId);
    SpotResponse releaseSpot(Long spotId);
    SpotResponse updateSpot(Long spotId, AddSpotRequest request);
    void deleteSpot(Long spotId);
    void deleteSpotsByLot(Long lotId);
    long countAvailableSpots(Long lotId);
}