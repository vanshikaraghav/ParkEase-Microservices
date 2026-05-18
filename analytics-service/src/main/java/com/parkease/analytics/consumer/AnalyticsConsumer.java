package com.parkease.analytics.consumer;

import com.parkease.analytics.entity.BookingEvent;
import com.parkease.analytics.repository.BookingEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class AnalyticsConsumer {

    private final BookingEventRepository eventRepository;

    /**
     * Single listener on analytics.queue which receives all analytics.# routed events:
     *   - analytics.booking.created   → eventType = "BOOKING_CREATED"
     *   - analytics.booking.cancelled → eventType = "BOOKING_CANCELLED"
     *   - analytics.checkout.completed → eventType = "CHECKOUT_COMPLETED"
     *
     * NOTE: We intentionally do NOT listen on booking.created.queue or
     * booking.cancelled.queue here because notification-service also listens
     * on those same queues — AMQP would load-balance messages between the two
     * services, causing each service to miss roughly half the events.
     */
    @RabbitListener(queues = "analytics.queue")
    public void handleAnalyticsEvent(Map<String, Object> event) {
        try {
            log.info("Received analytics event: {}", event);

            // eventType is now always present because all event classes carry it as a field
            String eventType = getString(event, "eventType", "GENERAL");

            Long durationMinutes = null;
            if ("CHECKOUT_COMPLETED".equals(eventType)) {
                // Calculate duration from checkInTime → checkOutTime if both present
                String checkIn  = getString(event, "checkInTime",  null);
                String checkOut = getString(event, "checkOutTime", null);
                if (checkIn != null && checkOut != null) {
                    try {
                        LocalDateTime ci = LocalDateTime.parse(checkIn);
                        LocalDateTime co = LocalDateTime.parse(checkOut);
                        durationMinutes = ChronoUnit.MINUTES.between(ci, co);
                    } catch (Exception ignored) {}
                }
            }

            BookingEvent bookingEvent = BookingEvent.builder()
                    .bookingId(getLong(event, "bookingId"))
                    .userId(getLong(event, "userId"))
                    .lotId(getLong(event, "lotId"))
                    .spotId(getLong(event, "spotId"))
                    .eventType(eventType)
                    .vehiclePlate(getString(event, "vehiclePlate", null))
                    .bookingType(getString(event, "bookingType", null))
                    .amount(getBigDecimal(event, "totalAmount"))
                    .durationMinutes(durationMinutes)
                    .build();

            eventRepository.save(bookingEvent);
            log.info("Analytics event saved: type={}, bookingId={}", eventType, event.get("bookingId"));

        } catch (Exception e) {
            log.error("Failed to process analytics event: {}", e.getMessage(), e);
        }
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private Long getLong(Map<String, Object> map, String key) {
        Object val = map.get(key);
        if (val == null) return null;
        if (val instanceof Number) return ((Number) val).longValue();
        try { return Long.parseLong(val.toString()); } catch (Exception e) { return null; }
    }

    private String getString(Map<String, Object> map, String key, String def) {
        Object val = map.get(key);
        return val != null ? val.toString() : def;
    }

    private BigDecimal getBigDecimal(Map<String, Object> map, String key) {
        Object val = map.get(key);
        if (val == null) return null;
        try { return new BigDecimal(val.toString()); } catch (Exception e) { return null; }
    }
}
