 package com.parkease.spot.repository;

import com.parkease.spot.entity.ParkingSpot;
import com.parkease.spot.entity.SpotStatus;
import com.parkease.spot.entity.SpotType;
import com.parkease.spot.entity.VehicleType;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SpotRepository extends JpaRepository<ParkingSpot, Long> {

    List<ParkingSpot> findByLotId(Long lotId);

    List<ParkingSpot> findByLotIdAndStatus(Long lotId, SpotStatus status);

    List<ParkingSpot> findByLotIdAndSpotType(Long lotId, SpotType spotType);

    List<ParkingSpot> findByLotIdAndVehicleType(Long lotId, VehicleType vehicleType);

    List<ParkingSpot> findByIsEVChargingAndStatus(Boolean isEVCharging, SpotStatus status);

    List<ParkingSpot> findByIsHandicappedAndStatus(Boolean isHandicapped, SpotStatus status);

    long countByLotIdAndStatus(Long lotId, SpotStatus status);

    long countByLotId(Long lotId);

    Optional<ParkingSpot> findByLotIdAndSpotNumber(Long lotId, String spotNumber);

    void deleteBySpotId(Long spotId);
    
    @org.springframework.transaction.annotation.Transactional
    @org.springframework.data.jpa.repository.Modifying
    void deleteByLotId(Long lotId);

    // Pessimistic lock for safe status transition
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM ParkingSpot s WHERE s.spotId = :spotId")
    Optional<ParkingSpot> findByIdWithLock(@Param("spotId") Long spotId);

    @Query("SELECT s FROM ParkingSpot s WHERE s.lotId = :lotId AND s.status = 'AVAILABLE' AND s.vehicleType = :vt")
    List<ParkingSpot> findAvailableByLotAndVehicleType(@Param("lotId") Long lotId, @Param("vt") VehicleType vt);
}
