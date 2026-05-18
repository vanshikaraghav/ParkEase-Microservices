package com.parkease.vehicle.service.impl;

import com.parkease.vehicle.dto.VehicleRequest;
import com.parkease.vehicle.dto.VehicleResponse;
import com.parkease.vehicle.entity.Vehicle;
import com.parkease.vehicle.exception.VehicleAlreadyExistsException;
import com.parkease.vehicle.exception.VehicleNotFoundException;
import com.parkease.vehicle.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class VehicleServiceImpl {

    private final VehicleRepository vehicleRepository;

    @Transactional
    public VehicleResponse addVehicle(Long ownerId, VehicleRequest request) {
        if (vehicleRepository.existsByPlateNumber(request.getPlateNumber().toUpperCase())) {
            throw new VehicleAlreadyExistsException("Vehicle already registered: " + request.getPlateNumber());
        }

        // If this is set as default, unset previous default
        if (Boolean.TRUE.equals(request.getIsDefault())) {
            vehicleRepository.findByOwnerIdAndIsDefaultTrue(ownerId)
                    .ifPresent(v -> { v.setIsDefault(false); vehicleRepository.save(v); });
        }

        Vehicle vehicle = Vehicle.builder()
                .ownerId(ownerId)
                .plateNumber(request.getPlateNumber().toUpperCase())
                .make(request.getMake())
                .model(request.getModel())
                .year(request.getYear())
                .category(request.getCategory())
                .color(request.getColor())
                .rcNumber(request.getRcNumber())
                .isDefault(Boolean.TRUE.equals(request.getIsDefault()))
                .isEv(Boolean.TRUE.equals(request.getIsEv()))
                .isActive(true)
                .build();

        return mapToResponse(vehicleRepository.save(vehicle));
    }

    public List<VehicleResponse> getMyVehicles(Long ownerId) {
        return vehicleRepository.findByOwnerId(ownerId)
                .stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    public VehicleResponse getVehicleById(Long vehicleId) {
        return mapToResponse(findOrThrow(vehicleId));
    }

    public VehicleResponse getByPlate(String plateNumber) {
        return vehicleRepository.findByPlateNumber(plateNumber.toUpperCase())
                .map(this::mapToResponse)
                .orElseThrow(() -> new VehicleNotFoundException("Vehicle not found with plate: " + plateNumber));
    }

    @Transactional
    public VehicleResponse updateVehicle(Long vehicleId, Long ownerId, VehicleRequest request) {
        Vehicle vehicle = findOrThrow(vehicleId);
        if (!vehicle.getOwnerId().equals(ownerId)) {
            throw new SecurityException("Not your vehicle");
        }

        if (Boolean.TRUE.equals(request.getIsDefault()) && !vehicle.getIsDefault()) {
            vehicleRepository.findByOwnerIdAndIsDefaultTrue(ownerId)
                    .ifPresent(v -> { v.setIsDefault(false); vehicleRepository.save(v); });
        }

        vehicle.setMake(request.getMake());
        vehicle.setModel(request.getModel());
        vehicle.setYear(request.getYear());
        vehicle.setColor(request.getColor());
        vehicle.setRcNumber(request.getRcNumber());
        vehicle.setIsEv(Boolean.TRUE.equals(request.getIsEv()));
        vehicle.setIsDefault(Boolean.TRUE.equals(request.getIsDefault()));
        return mapToResponse(vehicleRepository.save(vehicle));
    }

    @Transactional
    public void deleteVehicle(Long vehicleId, Long ownerId) {
        Vehicle vehicle = findOrThrow(vehicleId);
        if (!vehicle.getOwnerId().equals(ownerId)) throw new SecurityException("Not your vehicle");
        vehicle.setIsActive(false);
        vehicleRepository.save(vehicle);
    }

    @Transactional
    public VehicleResponse setDefault(Long vehicleId, Long ownerId) {
        Vehicle vehicle = findOrThrow(vehicleId);
        if (!vehicle.getOwnerId().equals(ownerId)) throw new SecurityException("Not your vehicle");

        vehicleRepository.findByOwnerIdAndIsDefaultTrue(ownerId)
                .ifPresent(v -> { v.setIsDefault(false); vehicleRepository.save(v); });

        vehicle.setIsDefault(true);
        return mapToResponse(vehicleRepository.save(vehicle));
    }

    private Vehicle findOrThrow(Long vehicleId) {
        return vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new VehicleNotFoundException("Vehicle not found: " + vehicleId));
    }

    private VehicleResponse mapToResponse(Vehicle v) {
        return VehicleResponse.builder()
                .vehicleId(v.getVehicleId()).ownerId(v.getOwnerId())
                .plateNumber(v.getPlateNumber()).make(v.getMake()).model(v.getModel())
                .year(v.getYear()).category(v.getCategory()).color(v.getColor())
                .rcNumber(v.getRcNumber()).isEv(v.getIsEv()).isDefault(v.getIsDefault())
                .isActive(v.getIsActive()).createdAt(v.getCreatedAt()).build();
    }
}
