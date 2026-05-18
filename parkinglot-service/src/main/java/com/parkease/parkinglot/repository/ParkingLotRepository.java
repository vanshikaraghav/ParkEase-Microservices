package com.parkease.parkinglot.repository;

import com.parkease.parkinglot.entity.ApprovalStatus;
import com.parkease.parkinglot.entity.ParkingLot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ParkingLotRepository extends JpaRepository<ParkingLot, Long> {

    List<ParkingLot> findByCityIgnoreCaseAndApprovalStatus(String city, ApprovalStatus status);

    List<ParkingLot> findByManagerId(Long managerId);

    List<ParkingLot> findByIsOpenAndApprovalStatus(Boolean isOpen, ApprovalStatus status);

    List<ParkingLot> findByApprovalStatus(ApprovalStatus status);

    List<ParkingLot> findByAvailableSpotsGreaterThan(Integer minSpots);

    long countByCity(String city);

    void deleteByLotId(Long lotId);

    @Query("SELECT p FROM ParkingLot p WHERE p.approvalStatus = 'APPROVED' AND p.isOpen = true " +
           "AND p.availableSpots > 0 AND p.city LIKE %:keyword%")
    List<ParkingLot> searchAvailableLots(@Param("keyword") String keyword);

    // Haversine formula — find lots within radius km
    @Query(value = "SELECT *, " +
           "(6371 * acos(cos(radians(:lat)) * cos(radians(latitude)) * cos(radians(longitude) - radians(:lng)) " +
           "+ sin(radians(:lat)) * sin(radians(latitude)))) AS distance " +
           "FROM parking_lots " +
           "WHERE approval_status = 'APPROVED' AND is_open = 1 " +
           "HAVING distance <= :radiusKm ORDER BY distance",
           nativeQuery = true)
    List<ParkingLot> findNearby(@Param("lat") Double lat,
                                @Param("lng") Double lng,
                                @Param("radiusKm") Double radiusKm);

    @Modifying
    @Query("UPDATE ParkingLot p SET p.availableSpots = p.availableSpots - 1 WHERE p.lotId = :lotId AND p.availableSpots > 0")
    int decrementAvailableSpots(@Param("lotId") Long lotId);

    @Modifying
    @Query("UPDATE ParkingLot p SET p.availableSpots = p.availableSpots + 1 WHERE p.lotId = :lotId")
    int incrementAvailableSpots(@Param("lotId") Long lotId);
}
