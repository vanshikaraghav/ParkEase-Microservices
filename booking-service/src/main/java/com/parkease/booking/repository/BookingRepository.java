package com.parkease.booking.repository;

import com.parkease.booking.entity.Booking;
import com.parkease.booking.entity.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByUserId(Long userId);

    List<Booking> findByLotId(Long lotId);

    List<Booking> findBySpotId(Long spotId);

    List<Booking> findByStatus(BookingStatus status);

    List<Booking> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<Booking> findByLotIdAndStatus(Long lotId, BookingStatus status);

    long countByLotIdAndStatus(Long lotId, BookingStatus status);

    @Query("SELECT b FROM Booking b WHERE b.spotId = :spotId AND b.status IN ('RESERVED','ACTIVE')")
    Optional<Booking> findActiveBySpotId(@Param("spotId") Long spotId);

    List<Booking> findByVehiclePlate(String vehiclePlate);

    // Find expired pre-bookings — status RESERVED, past grace period
    @Query("SELECT b FROM Booking b WHERE b.status = 'RESERVED' AND b.startTime < :cutoff AND b.bookingType = 'PRE_BOOKING'")
    List<Booking> findExpiredPreBookings(@Param("cutoff") LocalDateTime cutoff);

    // Find bookings ending soon (for expiry reminders)
    @Query("SELECT b FROM Booking b WHERE b.status = 'ACTIVE' AND b.endTime BETWEEN :from AND :to")
    List<Booking> findBookingsEndingSoon(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("SELECT b FROM Booking b WHERE b.userId = :userId AND b.status IN ('RESERVED','ACTIVE')")
    List<Booking> findActiveBookingsByUser(@Param("userId") Long userId);
}
