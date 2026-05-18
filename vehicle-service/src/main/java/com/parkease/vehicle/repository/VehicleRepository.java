package com.parkease.vehicle.repository;

import com.parkease.vehicle.entity.Vehicle;
import com.parkease.vehicle.entity.VehicleCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VehicleRepository extends JpaRepository<Vehicle, Long> {
    List<Vehicle> findByOwnerId(Long ownerId);
    Optional<Vehicle> findByPlateNumber(String plateNumber);
    boolean existsByPlateNumber(String plateNumber);
    List<Vehicle> findByOwnerIdAndCategory(Long ownerId, VehicleCategory category);
    Optional<Vehicle> findByOwnerIdAndIsDefaultTrue(Long ownerId);
    List<Vehicle> findByOwnerIdAndIsActive(Long ownerId, Boolean isActive);
}
