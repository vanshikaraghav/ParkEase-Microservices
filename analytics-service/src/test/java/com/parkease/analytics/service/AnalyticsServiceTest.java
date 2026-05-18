package com.parkease.analytics.service;

import com.parkease.analytics.repository.BookingEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AnalyticsService Unit Tests")
class AnalyticsServiceTest {

    @Mock private BookingEventRepository eventRepository;

    @InjectMocks
    private AnalyticsService analyticsService;

    @Nested
    @DisplayName("getDashboardStats()")
    class GetDashboardStats {

        @Test
        @DisplayName("Should return correctly populated dashboard stats")
        void shouldReturnDashboardStats() {
            when(eventRepository.countByEventTypeAndCreatedAtBetween(eq("BOOKING_CREATED"), any(LocalDateTime.class), any(LocalDateTime.class)))
                    .thenReturn(150L, 10L, 50L);
            when(eventRepository.countByEventTypeAndCreatedAtBetween(eq("BOOKING_CANCELLED"), any(LocalDateTime.class), any(LocalDateTime.class)))
                    .thenReturn(20L);
            when(eventRepository.sumRevenueBetween(any(LocalDateTime.class), any(LocalDateTime.class)))
                    .thenReturn(new BigDecimal("5000.00"), new BigDecimal("1500.00"));

            Map<String, Object> stats = analyticsService.getDashboardStats();

            assertThat(stats).containsKeys("totalBookings", "totalCancellations", "bookingsToday", "revenueThisMonth", "revenueThisWeek");
            assertThat(stats.get("totalBookings")).isEqualTo(150L);
            assertThat(stats.get("totalCancellations")).isEqualTo(20L);
            assertThat(stats.get("bookingsToday")).isEqualTo(10L);
            assertThat(stats.get("bookingsThisWeek")).isEqualTo(50L);
            assertThat(stats.get("revenueThisMonth")).isEqualTo(new BigDecimal("5000.00"));
            assertThat(stats.get("revenueThisWeek")).isEqualTo(new BigDecimal("1500.00"));
        }
    }

    @Nested
    @DisplayName("getLotStats()")
    class GetLotStats {

        @Test
        @DisplayName("Should return correctly populated lot stats")
        void shouldReturnLotStats() {
            Long lotId = 1L;
            when(eventRepository.countByLotIdAndEventType(lotId, "BOOKING_CREATED")).thenReturn(200L);
            when(eventRepository.countByLotIdAndEventType(lotId, "BOOKING_CANCELLED")).thenReturn(15L);
            when(eventRepository.countByLotIdAndEventType(lotId, "CHECKOUT_COMPLETED")).thenReturn(180L);
            when(eventRepository.sumRevenueByLot(lotId)).thenReturn(new BigDecimal("8000.00"));
            when(eventRepository.avgDurationByLot(lotId)).thenReturn(125.6);

            Map<String, Object> stats = analyticsService.getLotStats(lotId);

            assertThat(stats.get("lotId")).isEqualTo(lotId);
            assertThat(stats.get("totalBookings")).isEqualTo(200L);
            assertThat(stats.get("totalCancellations")).isEqualTo(15L);
            assertThat(stats.get("totalCheckouts")).isEqualTo(180L);
            assertThat(stats.get("totalRevenue")).isEqualTo(new BigDecimal("8000.00"));
            assertThat(stats.get("avgParkingDurationMinutes")).isEqualTo(126L); // Rounded
        }
    }

    @Nested
    @DisplayName("getTopLots()")
    class GetTopLots {

        @Test
        @DisplayName("Should return top lots list")
        void shouldReturnTopLots() {
            when(eventRepository.findTopLotsByBookings()).thenReturn(List.of(
                    new Object[]{10L, 500L},
                    new Object[]{20L, 400L}
            ));

            List<Map<String, Object>> topLots = analyticsService.getTopLots();

            assertThat(topLots).hasSize(2);
            assertThat(topLots.get(0).get("lotId")).isEqualTo(10L);
            assertThat(topLots.get(0).get("bookingCount")).isEqualTo(500L);
        }
    }

    @Nested
    @DisplayName("getTotalRevenue()")
    class GetTotalRevenue {

        @Test
        @DisplayName("Should return total revenue or ZERO if null")
        void shouldReturnTotalRevenue() {
            when(eventRepository.sumRevenueBetween(any(LocalDateTime.class), any(LocalDateTime.class)))
                    .thenReturn(new BigDecimal("12000.00"));

            BigDecimal revenue = analyticsService.getTotalRevenue();
            assertThat(revenue).isEqualTo(new BigDecimal("12000.00"));
        }
    }

    @Nested
    @DisplayName("getAggregateStats()")
    class GetAggregateStats {

        @Test
        @DisplayName("Should return empty stats if lotIds is null or empty")
        void shouldReturnEmptyStatsIfLotIdsEmpty() {
            Map<String, Object> stats = analyticsService.getAggregateStats(List.of());
            assertThat(stats.get("totalBookings")).isEqualTo(0);
        }

        @Test
        @DisplayName("Should return aggregate stats for given lotIds")
        void shouldReturnAggregateStats() {
            List<Long> lotIds = List.of(1L, 2L);
            when(eventRepository.countByLotIdInAndEventTypeAndCreatedAtBetween(eq(lotIds), eq("BOOKING_CREATED"), any(LocalDateTime.class), any(LocalDateTime.class)))
                    .thenReturn(300L, 20L, 100L);
            when(eventRepository.countByLotIdInAndEventTypeAndCreatedAtBetween(eq(lotIds), eq("BOOKING_CANCELLED"), any(LocalDateTime.class), any(LocalDateTime.class)))
                    .thenReturn(30L);
            when(eventRepository.sumRevenueByLotIdsBetween(eq(lotIds), any(LocalDateTime.class), any(LocalDateTime.class)))
                    .thenReturn(new BigDecimal("10000.00"), new BigDecimal("3000.00"));

            Map<String, Object> stats = analyticsService.getAggregateStats(lotIds);

            assertThat(stats.get("totalBookings")).isEqualTo(300L);
            assertThat(stats.get("bookingsToday")).isEqualTo(20L);
            assertThat(stats.get("revenueThisMonth")).isEqualTo(new BigDecimal("10000.00"));
        }
    }
}
