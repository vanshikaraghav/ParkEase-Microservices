package com.parkease.spot.service.impl;

import com.parkease.spot.dto.AddSpotRequest;
import com.parkease.spot.dto.BulkAddSpotRequest;
import com.parkease.spot.dto.SpotResponse;
import com.parkease.spot.entity.*;
import com.parkease.spot.exception.SpotNotFoundException;
import com.parkease.spot.exception.SpotStatusException;
import com.parkease.spot.repository.SpotRepository;
import com.parkease.spot.service.SpotService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class SpotServiceImpl implements SpotService {

    private final SpotRepository spotRepository;

    @Override
    @Transactional
    @CacheEvict(value = {"available-spots", "spots-by-lot"}, allEntries = true)
    public SpotResponse addSpot(AddSpotRequest request) {
        ParkingSpot spot = ParkingSpot.builder()
                .lotId(request.getLotId())
                .spotNumber(request.getSpotNumber())
                .floor(request.getFloor())
                .spotType(request.getSpotType())
                .vehicleType(request.getVehicleType())
                .pricePerHour(request.getPricePerHour())
                .isHandicapped(request.getIsHandicapped() != null && request.getIsHandicapped())
                .isEVCharging(request.getIsEVCharging() != null && request.getIsEVCharging())
                .status(SpotStatus.AVAILABLE)
                .build();
        return mapToResponse(spotRepository.save(spot));
    }

    @Override
    @Transactional
    @CacheEvict(value = {"available-spots", "spots-by-lot"}, allEntries = true)
    public List<SpotResponse> addBulkSpots(BulkAddSpotRequest request) {
        List<ParkingSpot> spotsToSave = new ArrayList<>();
        // Start counter AFTER existing spots so spot numbers are always unique per lot
        long existingCount = spotRepository.countByLotId(request.getLotId());
        int counter = (int) existingCount + 1;
        for (BulkAddSpotRequest.SpotDetail detail : request.getSpots()) {
            int count = detail.getCount() != null ? detail.getCount() : 1;
            for (int i = 0; i < count; i++) {
                String spotNum = detail.getSpotType().name().charAt(0) + "-"
                        + detail.getFloor() + "-" + String.format("%03d", counter++);
                spotsToSave.add(ParkingSpot.builder()
                        .lotId(request.getLotId())
                        .spotNumber(spotNum)
                        .floor(detail.getFloor())
                        .spotType(detail.getSpotType())
                        .vehicleType(detail.getVehicleType())
                        .pricePerHour(detail.getPricePerHour())
                        .isHandicapped(Boolean.TRUE.equals(detail.getIsHandicapped()))
                        .isEVCharging(Boolean.TRUE.equals(detail.getIsEVCharging()))
                        .status(SpotStatus.AVAILABLE)
                        .build());
            }
        }
        return spotRepository.saveAll(spotsToSave).stream()
                .map(this::mapToResponse).collect(Collectors.toList());
    }

    @Override
    @Cacheable(value = "spot-details", key = "#spotId")
    public SpotResponse getSpotById(Long spotId) {
        return mapToResponse(findSpotOrThrow(spotId));
    }

    @Override
    @Cacheable(value = "spots-by-lot", key = "#lotId")
    public List<SpotResponse> getSpotsByLot(Long lotId) {
        return spotRepository.findByLotId(lotId).stream()
                .map(this::mapToResponse).collect(Collectors.toList());
    }

    @Override
    @Cacheable(value = "available-spots", key = "#lotId")
    public List<SpotResponse> getAvailableSpots(Long lotId) {
        return spotRepository.findByLotIdAndStatus(lotId, SpotStatus.AVAILABLE).stream()
                .map(this::mapToResponse).collect(Collectors.toList());
    }

    @Override
    public List<SpotResponse> getByTypeAndLot(Long lotId, SpotType type) {
        return spotRepository.findByLotIdAndSpotType(lotId, type).stream()
                .map(this::mapToResponse).collect(Collectors.toList());
    }

    @Override
    public List<SpotResponse> getByVehicleTypeAndLot(Long lotId, VehicleType vehicleType) {
        return spotRepository.findByLotIdAndVehicleType(lotId, vehicleType).stream()
                .map(this::mapToResponse).collect(Collectors.toList());
    }

    /**
     * AVAILABLE → RESERVED (on booking creation)
     * Uses pessimistic lock to prevent race conditions / double-booking.
     */
    @Override
    @Transactional
    @CacheEvict(value = {"available-spots", "spot-details", "spots-by-lot"}, allEntries = true)
    public SpotResponse reserveSpot(Long spotId) {
        ParkingSpot spot = spotRepository.findByIdWithLock(spotId)
                .orElseThrow(() -> new SpotNotFoundException("Spot not found: " + spotId));
        if (spot.getStatus() != SpotStatus.AVAILABLE) {
            throw new SpotStatusException("Spot " + spotId + " is not AVAILABLE (current: " + spot.getStatus() + ")");
        }
        spot.setStatus(SpotStatus.RESERVED);
        log.info("Spot {} reserved (AVAILABLE → RESERVED)", spotId);
        return mapToResponse(spotRepository.save(spot));
    }

    /**
     * RESERVED → OCCUPIED (on check-in)
     */
    @Override
    @Transactional
    @CacheEvict(value = {"available-spots", "spot-details", "spots-by-lot"}, allEntries = true)
    public SpotResponse occupySpot(Long spotId) {
        ParkingSpot spot = spotRepository.findByIdWithLock(spotId)
                .orElseThrow(() -> new SpotNotFoundException("Spot not found: " + spotId));
        if (spot.getStatus() != SpotStatus.RESERVED) {
            throw new SpotStatusException("Spot must be RESERVED before check-in (current: " + spot.getStatus() + ")");
        }
        spot.setStatus(SpotStatus.OCCUPIED);
        log.info("Spot {} occupied (RESERVED → OCCUPIED)", spotId);
        return mapToResponse(spotRepository.save(spot));
    }

    /**
     * OCCUPIED/RESERVED → AVAILABLE (on checkout or cancellation)
     */
    @Override
    @Transactional
    @CacheEvict(value = {"available-spots", "spot-details", "spots-by-lot"}, allEntries = true)
    public SpotResponse releaseSpot(Long spotId) {
        ParkingSpot spot = spotRepository.findByIdWithLock(spotId)
                .orElseThrow(() -> new SpotNotFoundException("Spot not found: " + spotId));
        if (spot.getStatus() == SpotStatus.AVAILABLE) {
            throw new SpotStatusException("Spot is already AVAILABLE");
        }
        spot.setStatus(SpotStatus.AVAILABLE);
        log.info("Spot {} released → AVAILABLE", spotId);
        return mapToResponse(spotRepository.save(spot));
    }

    @Override
    @Transactional
    @CacheEvict(value = {"spot-details", "spots-by-lot", "available-spots"}, allEntries = true)
    public SpotResponse updateSpot(Long spotId, AddSpotRequest request) {
        ParkingSpot spot = findSpotOrThrow(spotId);
        spot.setSpotType(request.getSpotType());
        spot.setVehicleType(request.getVehicleType());
        spot.setPricePerHour(request.getPricePerHour());
        spot.setIsHandicapped(request.getIsHandicapped());
        spot.setIsEVCharging(request.getIsEVCharging());
        spot.setFloor(request.getFloor());
        return mapToResponse(spotRepository.save(spot));
    }

    @Override
    @Transactional
    @CacheEvict(value = {"spot-details", "spots-by-lot", "available-spots"}, allEntries = true)
    public void deleteSpot(Long spotId) {
        findSpotOrThrow(spotId);
        spotRepository.deleteBySpotId(spotId);
    }

    @Override
    @Transactional
    @CacheEvict(value = {"spot-details", "spots-by-lot", "available-spots"}, allEntries = true)
    public void deleteSpotsByLot(Long lotId) {
        spotRepository.deleteByLotId(lotId);
    }

    @Override
    public long countAvailableSpots(Long lotId) {
        return spotRepository.countByLotIdAndStatus(lotId, SpotStatus.AVAILABLE);
    }

    private ParkingSpot findSpotOrThrow(Long spotId) {
        return spotRepository.findById(spotId)
                .orElseThrow(() -> new SpotNotFoundException("Spot not found: " + spotId));
    }

    private SpotResponse mapToResponse(ParkingSpot spot) {
        return SpotResponse.builder()
                .spotId(spot.getSpotId())
                .lotId(spot.getLotId())
                .spotNumber(spot.getSpotNumber())
                .floor(spot.getFloor())
                .spotType(spot.getSpotType())
                .vehicleType(spot.getVehicleType())
                .status(spot.getStatus())
                .isHandicapped(spot.getIsHandicapped())
                .isEVCharging(spot.getIsEVCharging())
                .pricePerHour(spot.getPricePerHour())
                .version(spot.getVersion())
                .createdAt(spot.getCreatedAt())
                .build();
    }
}
