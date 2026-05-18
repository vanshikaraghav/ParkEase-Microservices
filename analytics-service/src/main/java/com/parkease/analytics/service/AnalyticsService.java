package com.parkease.analytics.service;

import com.parkease.analytics.client.BookingServiceClient;
import com.parkease.analytics.repository.BookingEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class AnalyticsService {

    private final BookingEventRepository eventRepository;

    public Map<String, Object> getDashboardStats() {
        LocalDateTime today = LocalDateTime.now().toLocalDate().atStartOfDay();
        LocalDateTime weekStart = today.minusDays(7);
        LocalDateTime monthStart = today.minusDays(30);

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalBookings", eventRepository.countByEventTypeAndCreatedAtBetween("BOOKING_CREATED", monthStart, LocalDateTime.now().plusDays(1)));
        stats.put("totalCancellations", eventRepository.countByEventTypeAndCreatedAtBetween("BOOKING_CANCELLED", monthStart, LocalDateTime.now().plusDays(1)));
        stats.put("bookingsToday", eventRepository.countByEventTypeAndCreatedAtBetween("BOOKING_CREATED", today, LocalDateTime.now().plusDays(1)));
        stats.put("bookingsThisWeek", eventRepository.countByEventTypeAndCreatedAtBetween("BOOKING_CREATED", weekStart, LocalDateTime.now().plusDays(1)));

        BigDecimal monthRevenue = eventRepository.sumRevenueBetween(monthStart, LocalDateTime.now().plusDays(1));
        stats.put("revenueThisMonth", monthRevenue != null ? monthRevenue : BigDecimal.ZERO);

        BigDecimal weekRevenue = eventRepository.sumRevenueBetween(weekStart, LocalDateTime.now().plusDays(1));
        stats.put("revenueThisWeek", weekRevenue != null ? weekRevenue : BigDecimal.ZERO);

        return stats;
    }

    public Map<String, Object> getLotStats(Long lotId) {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("lotId", lotId);
        stats.put("totalBookings", eventRepository.countByLotIdAndEventType(lotId, "BOOKING_CREATED"));
        stats.put("totalCancellations", eventRepository.countByLotIdAndEventType(lotId, "BOOKING_CANCELLED"));
        stats.put("totalCheckouts", eventRepository.countByLotIdAndEventType(lotId, "CHECKOUT_COMPLETED"));

        BigDecimal revenue = eventRepository.sumRevenueByLot(lotId);
        stats.put("totalRevenue", revenue != null ? revenue : BigDecimal.ZERO);

        Double avgDuration = eventRepository.avgDurationByLot(lotId);
        stats.put("avgParkingDurationMinutes", avgDuration != null ? Math.round(avgDuration) : 0);
        return stats;
    }

    public List<Map<String, Object>> getTopLots() {
        return eventRepository.findTopLotsByBookings().stream()
                .limit(10)
                .map(row -> Map.of("lotId", row[0], "bookingCount", row[1]))
                .toList();
    }

    public BigDecimal getTotalRevenue() {
        BigDecimal rev = eventRepository.sumRevenueBetween(
                LocalDateTime.now().minusYears(1), LocalDateTime.now().plusDays(1));
        return rev != null ? rev : BigDecimal.ZERO;
    }

    private final BookingServiceClient bookingClient;

    public Map<String, Object> getAggregateStats(List<Long> lotIds) {
        if (lotIds == null || lotIds.isEmpty()) {
            return Map.of(
                "totalBookings", 0,
                "totalCancellations", 0,
                "bookingsToday", 0,
                "bookingsThisWeek", 0,
                "revenueThisMonth", BigDecimal.ZERO,
                "revenueThisWeek", BigDecimal.ZERO
            );
        }

        LocalDateTime today = LocalDateTime.now().toLocalDate().atStartOfDay();
        LocalDateTime weekStart = today.minusDays(7);
        LocalDateTime monthStart = today.minusDays(30);

        Map<String, Object> stats = new LinkedHashMap<>();
        
        long totalBookings = eventRepository.countByLotIdInAndEventTypeAndCreatedAtBetween(lotIds, "BOOKING_CREATED", monthStart, LocalDateTime.now().plusDays(1));
        
        if (totalBookings == 0) {
            log.info("Event table empty for lotIds={}, falling back to booking-service", lotIds);
            long fallbackTotalBookings = 0;
            long fallbackCancellations = 0;
            long fallbackToday = 0;
            long fallbackWeek = 0;
            BigDecimal fallbackMonthRev = BigDecimal.ZERO;
            BigDecimal fallbackWeekRev = BigDecimal.ZERO;

            for (Long lotId : lotIds) {
                try {
                    List<Map<String, Object>> bookings = bookingClient.getBookingsByLot(lotId);
                    if (bookings != null) {
                        for (Map<String, Object> b : bookings) {
                            String status = (String) b.get("status");
                            String createdAtStr = (String) b.get("createdAt");
                            LocalDateTime createdAt = createdAtStr != null ? LocalDateTime.parse(createdAtStr) : null;
                            
                            if (createdAt != null && createdAt.isAfter(monthStart)) {
                                fallbackTotalBookings++;
                                if ("CANCELLED".equals(status)) {
                                    fallbackCancellations++;
                                }
                                if (createdAt.isAfter(today)) {
                                    fallbackToday++;
                                }
                                if (createdAt.isAfter(weekStart)) {
                                    fallbackWeek++;
                                }
                            }
                            
                            if ("COMPLETED".equals(status)) {
                                Object amountObj = b.get("totalAmount");
                                if (amountObj != null) {
                                    BigDecimal amount = new BigDecimal(amountObj.toString());
                                    if (createdAt != null && createdAt.isAfter(monthStart)) {
                                        fallbackMonthRev = fallbackMonthRev.add(amount);
                                    }
                                    if (createdAt != null && createdAt.isAfter(weekStart)) {
                                        fallbackWeekRev = fallbackWeekRev.add(amount);
                                    }
                                }
                            }
                        }
                    }
                } catch (Exception e) {
                    log.error("Failed to fetch fallback bookings for lot {}", lotId, e);
                }
            }
            stats.put("totalBookings", fallbackTotalBookings);
            stats.put("totalCancellations", fallbackCancellations);
            stats.put("bookingsToday", fallbackToday);
            stats.put("bookingsThisWeek", fallbackWeek);
            stats.put("revenueThisMonth", fallbackMonthRev);
            stats.put("revenueThisWeek", fallbackWeekRev);
            return stats;
        }

        stats.put("totalBookings", totalBookings);
        stats.put("totalCancellations", eventRepository.countByLotIdInAndEventTypeAndCreatedAtBetween(lotIds, "BOOKING_CANCELLED", monthStart, LocalDateTime.now().plusDays(1)));
        stats.put("bookingsToday", eventRepository.countByLotIdInAndEventTypeAndCreatedAtBetween(lotIds, "BOOKING_CREATED", today, LocalDateTime.now().plusDays(1)));
        stats.put("bookingsThisWeek", eventRepository.countByLotIdInAndEventTypeAndCreatedAtBetween(lotIds, "BOOKING_CREATED", weekStart, LocalDateTime.now().plusDays(1)));

        BigDecimal monthRevenue = eventRepository.sumRevenueByLotIdsBetween(lotIds, monthStart, LocalDateTime.now().plusDays(1));
        stats.put("revenueThisMonth", monthRevenue != null ? monthRevenue : BigDecimal.ZERO);

        BigDecimal weekRevenue = eventRepository.sumRevenueByLotIdsBetween(lotIds, weekStart, LocalDateTime.now().plusDays(1));
        stats.put("revenueThisWeek", weekRevenue != null ? weekRevenue : BigDecimal.ZERO);

        return stats;
    }
}
