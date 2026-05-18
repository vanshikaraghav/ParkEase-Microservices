package com.parkease.parkinglot.service;

import com.parkease.parkinglot.dto.CreateLotRequest;
import com.parkease.parkinglot.dto.ParkingLotResponse;

import java.util.List;

public interface ParkingLotService {
    void updateAvailableSpots(Long lotId, Integer delta);
    ParkingLotResponse createLot(Long managerId, CreateLotRequest request);
    ParkingLotResponse getLotById(Long lotId);
    List<ParkingLotResponse> getLotsByCity(String city);
    List<ParkingLotResponse> getNearbyLots(Double lat, Double lng, Double radiusKm);
    List<ParkingLotResponse> getLotsByManager(Long managerId);
    ParkingLotResponse updateLot(Long lotId, Long managerId, CreateLotRequest request);
    ParkingLotResponse toggleOpen(Long lotId, Long managerId);
    void deleteLot(Long lotId, Long managerId, String role);
    ParkingLotResponse approveLot(Long lotId);
    ParkingLotResponse rejectLot(Long lotId, String reason);
    List<ParkingLotResponse> getPendingLots();
    List<ParkingLotResponse> searchLots(String keyword);
    void decrementAvailableSpots(Long lotId);
    void incrementAvailableSpots(Long lotId);
    List<ParkingLotResponse> getAllLots();
}
