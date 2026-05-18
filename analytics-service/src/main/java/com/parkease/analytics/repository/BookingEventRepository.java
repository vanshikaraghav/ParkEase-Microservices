package com.parkease.analytics.repository;

import com.parkease.analytics.entity.BookingEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface BookingEventRepository extends JpaRepository<BookingEvent, Long> {

    List<BookingEvent> findByLotId(Long lotId);

    List<BookingEvent> findByUserId(Long userId);

    List<BookingEvent> findByEventType(String eventType);

    long countByLotIdAndEventType(Long lotId, String eventType);

    long countByEventTypeAndCreatedAtBetween(String eventType, LocalDateTime from, LocalDateTime to);

    @Query("SELECT SUM(e.amount) FROM BookingEvent e WHERE e.eventType = 'CHECKOUT_COMPLETED' AND e.lotId = :lotId")
    BigDecimal sumRevenueByLot(@Param("lotId") Long lotId);

    @Query("SELECT SUM(e.amount) FROM BookingEvent e WHERE e.eventType = 'CHECKOUT_COMPLETED' AND e.createdAt BETWEEN :from AND :to")
    BigDecimal sumRevenueBetween(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("SELECT e.lotId, COUNT(e) as bookings FROM BookingEvent e WHERE e.eventType = 'BOOKING_CREATED' GROUP BY e.lotId ORDER BY bookings DESC")
    List<Object[]> findTopLotsByBookings();

    @Query("SELECT AVG(e.durationMinutes) FROM BookingEvent e WHERE e.lotId = :lotId AND e.durationMinutes IS NOT NULL")
    Double avgDurationByLot(@Param("lotId") Long lotId);

    long countByLotIdInAndEventTypeAndCreatedAtBetween(List<Long> lotIds, String eventType, LocalDateTime from, LocalDateTime to);

    @Query("SELECT SUM(e.amount) FROM BookingEvent e WHERE e.eventType = 'CHECKOUT_COMPLETED' AND e.lotId IN :lotIds AND e.createdAt BETWEEN :from AND :to")
    BigDecimal sumRevenueByLotIdsBetween(@Param("lotIds") List<Long> lotIds, @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
