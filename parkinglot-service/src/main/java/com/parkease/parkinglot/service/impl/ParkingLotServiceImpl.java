package com.parkease.parkinglot.service.impl;

import com.parkease.parkinglot.dto.CreateLotRequest;
import com.parkease.parkinglot.dto.ParkingLotResponse;
import com.parkease.parkinglot.entity.ApprovalStatus;
import com.parkease.parkinglot.entity.ParkingLot;
import com.parkease.parkinglot.exception.LotNotFoundException;
import com.parkease.parkinglot.exception.UnauthorizedException;
import com.parkease.parkinglot.repository.ParkingLotRepository;
import com.parkease.parkinglot.service.ParkingLotService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ParkingLotServiceImpl implements ParkingLotService {

    private final ParkingLotRepository lotRepository;
    private final com.parkease.parkinglot.client.SpotClient spotClient;

    @Override
    @Transactional
    public ParkingLotResponse createLot(Long managerId, CreateLotRequest request) {
        log.info("Creating parking lot for manager: {}", managerId);
        ParkingLot lot = ParkingLot.builder()
                .name(request.getName())
                .address(request.getAddress())
                .city(request.getCity())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .totalSpots(request.getTotalSpots())
                .availableSpots(request.getTotalSpots())
                .managerId(managerId)
                .isOpen(false)
                .openTime(request.getOpenTime())
                .closeTime(request.getCloseTime())
                .imageUrl(request.getImageUrl())
                .description(request.getDescription())
                .pricePerHour(request.getPricePerHour())
                .approvalStatus(ApprovalStatus.PENDING)
                .build();
        ParkingLot saved = lotRepository.save(lot);
        log.info("Parking lot created with id: {}. Awaiting admin approval.", saved.getLotId());
        return mapToResponse(saved, null);
    }
    @Override
public void updateAvailableSpots(Long lotId, Integer delta) {
    if (delta < 0) {
        decrementAvailableSpots(lotId);
    } else if (delta > 0) {
        incrementAvailableSpots(lotId);
    }
}

    @Override
    @Cacheable(value = "lot-details", key = "#lotId")
    public ParkingLotResponse getLotById(Long lotId) {
        ParkingLot lot = lotRepository.findById(lotId)
                .orElseThrow(() -> new LotNotFoundException("Parking lot not found: " + lotId));
        return mapToResponse(lot, null);
    }

    @Override
    @Cacheable(value = "lots-by-city", key = "#city.toLowerCase()")
    public List<ParkingLotResponse> getLotsByCity(String city) {
        return lotRepository.findByCityIgnoreCaseAndApprovalStatus(city, ApprovalStatus.APPROVED)
                .stream().map(l -> mapToResponse(l, null)).collect(Collectors.toList());
    }

    @Override
    @Cacheable(value = "nearby-lots", key = "#lat + '-' + #lng + '-' + #radiusKm")
    public List<ParkingLotResponse> getNearbyLots(Double lat, Double lng, Double radiusKm) {
        log.info("Finding lots within {}km of ({}, {})", radiusKm, lat, lng);
        List<ParkingLot> lots = lotRepository.findNearby(lat, lng, radiusKm);
        return lots.stream()
                .map(l -> {
                    double dist = haversineDistance(lat, lng, l.getLatitude(), l.getLongitude());
                    return mapToResponse(l, dist);
                })
                .collect(Collectors.toList());
    }

    @Override
    public List<ParkingLotResponse> getLotsByManager(Long managerId) {
        return lotRepository.findByManagerId(managerId)
                .stream().map(l -> mapToResponse(l, null)).collect(Collectors.toList());
    }

    @Override
    @Transactional
    @CachePut(value = "lot-details", key = "#lotId")
    @CacheEvict(value = {"lots-by-city", "nearby-lots"}, allEntries = true)
    public ParkingLotResponse updateLot(Long lotId, Long managerId, CreateLotRequest request) {
        ParkingLot lot = lotRepository.findById(lotId)
                .orElseThrow(() -> new LotNotFoundException("Parking lot not found: " + lotId));
        if (!lot.getManagerId().equals(managerId)) {
            throw new UnauthorizedException("You are not authorized to update this lot");
        }
        lot.setName(request.getName());
        lot.setAddress(request.getAddress());
        lot.setCity(request.getCity());
        lot.setLatitude(request.getLatitude());
        lot.setLongitude(request.getLongitude());
        lot.setTotalSpots(request.getTotalSpots());
        lot.setOpenTime(request.getOpenTime());
        lot.setCloseTime(request.getCloseTime());
        lot.setImageUrl(request.getImageUrl());
        lot.setDescription(request.getDescription());
        lot.setPricePerHour(request.getPricePerHour());
        return mapToResponse(lotRepository.save(lot), null);
    }

    @Override
    @Transactional
    @CacheEvict(value = {"lot-details", "lots-by-city", "nearby-lots"}, allEntries = true)
    public ParkingLotResponse toggleOpen(Long lotId, Long managerId) {
        ParkingLot lot = lotRepository.findById(lotId)
                .orElseThrow(() -> new LotNotFoundException("Parking lot not found: " + lotId));
        if (!lot.getManagerId().equals(managerId)) {
            throw new UnauthorizedException("You are not authorized to toggle this lot");
        }
        if (lot.getApprovalStatus() != ApprovalStatus.APPROVED) {
            throw new IllegalStateException("Lot must be approved before it can be opened");
        }
        lot.setIsOpen(!lot.getIsOpen());
        return mapToResponse(lotRepository.save(lot), null);
    }

    @Override
    @Transactional
    @CacheEvict(value = {"lot-details", "lots-by-city", "nearby-lots"}, allEntries = true)
    public void deleteLot(Long lotId, Long managerId, String role) {
        ParkingLot lot = lotRepository.findById(lotId)
                .orElseThrow(() -> new LotNotFoundException("Parking lot not found: " + lotId));
        if (!lot.getManagerId().equals(managerId) && !"ADMIN".equals(role)) {
            throw new UnauthorizedException("You are not authorized to delete this lot");
        }
        try {
            log.info("Deleting spots for lot: {}", lotId);
            spotClient.deleteSpotsByLot(lotId);
        } catch (Exception e) {
            log.error("Failed to delete spots for lot {}: {}", lotId, e.getMessage());
        }
        lotRepository.delete(lot);
    }

    @Override
    @Transactional
    @CacheEvict(value = {"lot-details", "lots-by-city", "nearby-lots"}, allEntries = true)
    public ParkingLotResponse approveLot(Long lotId) {
        ParkingLot lot = lotRepository.findById(lotId)
                .orElseThrow(() -> new LotNotFoundException("Parking lot not found: " + lotId));
        lot.setApprovalStatus(ApprovalStatus.APPROVED);
        lot.setIsOpen(true);
        log.info("Lot {} approved by admin", lotId);
        return mapToResponse(lotRepository.save(lot), null);
    }

    @Override
    @Transactional
    @CacheEvict(value = {"lot-details", "lots-by-city", "nearby-lots"}, allEntries = true)
    public ParkingLotResponse rejectLot(Long lotId, String reason) {
        ParkingLot lot = lotRepository.findById(lotId)
                .orElseThrow(() -> new LotNotFoundException("Parking lot not found: " + lotId));
        lot.setApprovalStatus(ApprovalStatus.REJECTED);
        lot.setRejectionReason(reason);
        return mapToResponse(lotRepository.save(lot), null);
    }

    @Override
    public List<ParkingLotResponse> getPendingLots() {
        return lotRepository.findByApprovalStatus(ApprovalStatus.PENDING)
                .stream().map(l -> mapToResponse(l, null)).collect(Collectors.toList());
    }

    @Override
    public List<ParkingLotResponse> searchLots(String keyword) {
        return lotRepository.searchAvailableLots(keyword)
                .stream().map(l -> mapToResponse(l, null)).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void decrementAvailableSpots(Long lotId) {
        int rows = lotRepository.decrementAvailableSpots(lotId);
        if (rows == 0) {
            throw new IllegalStateException("No available spots to decrement for lot: " + lotId);
        }
    }

    @Override
    @Transactional
    public void incrementAvailableSpots(Long lotId) {
        lotRepository.incrementAvailableSpots(lotId);
    }

    @Override
    public List<ParkingLotResponse> getAllLots() {
        return lotRepository.findAll().stream().map(l -> mapToResponse(l, null)).collect(Collectors.toList());
    }

    /**
     * Haversine formula to calculate distance between two GPS coordinates.
     * Returns distance in kilometres.
     */
    private double haversineDistance(double lat1, double lon1, double lat2, double lon2) {
        final double R = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                 + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                 * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    private ParkingLotResponse mapToResponse(ParkingLot lot, Double distance) {
        return ParkingLotResponse.builder()
                .lotId(lot.getLotId())
                .name(lot.getName())
                .address(lot.getAddress())
                .city(lot.getCity())
                .latitude(lot.getLatitude())
                .longitude(lot.getLongitude())
                .totalSpots(lot.getTotalSpots())
                .availableSpots(lot.getAvailableSpots())
                .managerId(lot.getManagerId())
                .isOpen(lot.getIsOpen())
                .openTime(lot.getOpenTime())
                .closeTime(lot.getCloseTime())
                .imageUrl(lot.getImageUrl())
                .approvalStatus(lot.getApprovalStatus())
                .description(lot.getDescription())
                .pricePerHour(lot.getPricePerHour())
                .distanceKm(distance)
                .createdAt(lot.getCreatedAt())
                .build();
    }
}
