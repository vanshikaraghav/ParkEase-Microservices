package com.parkease.notification.consumer;

import com.parkease.notification.entity.NotificationType;
import com.parkease.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationConsumer {

    private final NotificationService notificationService;

    @RabbitListener(queues = "notification.queue")
    public void handleNotificationEvent(Map<String, Object> event) {
        try {
            log.info("Received notification event: {}", event);

            Long userId   = getLong(event, "userId");
            Long refId    = getLong(event, "bookingId");
            String email  = getString(event, "email", "user@parkease.com");
            String type   = getString(event, "eventType", "GENERAL");
            String subject = buildSubject(type);
            String message = buildMessage(type, event);

            notificationService.sendNotification(
                    userId, email,
                    parseType(type),
                    subject, message,
                    refId, "BOOKING"
            );
        } catch (Exception e) {
            log.error("Failed to process notification event: {}", e.getMessage());
        }
    }

    @RabbitListener(queues = "booking.created.queue")
    public void handleBookingCreated(Map<String, Object> event) {
        Long userId = getLong(event, "userId");
        Long bookingId = getLong(event, "bookingId");
        String plate = getString(event, "vehiclePlate", "N/A");

        notificationService.sendNotification(
                userId, getString(event, "email", "user@parkease.com"),
                NotificationType.BOOKING_CREATED,
                "Booking Confirmed!",
                "Your booking #" + bookingId + " has been confirmed for vehicle " + plate +
                ".\nStart: " + event.get("startTime") + "\nEnd: " + event.get("endTime") +
                "\n\nThank you for using ParkEase!",
                bookingId, "BOOKING"
        );
    }

    @RabbitListener(queues = "booking.cancelled.queue")
    public void handleBookingCancelled(Map<String, Object> event) {
        Long userId = getLong(event, "userId");
        Long bookingId = getLong(event, "bookingId");
        String reason = getString(event, "reason", "N/A");

        notificationService.sendNotification(
                userId, getString(event, "email", "user@parkease.com"),
                NotificationType.BOOKING_CANCELLED,
                "Booking Cancelled",
                "Your booking #" + bookingId + " has been cancelled.\nReason: " + reason +
                "\n\nWe hope to see you again on ParkEase!",
                bookingId, "BOOKING"
        );
    }

    private Long getLong(Map<String, Object> map, String key) {
        Object val = map.get(key);
        if (val == null) return null;
        if (val instanceof Number) return ((Number) val).longValue();
        return Long.parseLong(val.toString());
    }

    private String getString(Map<String, Object> map, String key, String defaultVal) {
        Object val = map.get(key);
        return val != null ? val.toString() : defaultVal;
    }

    private String buildSubject(String type) {
        return switch (type) {
            case "BOOKING_CREATED" -> "Booking Confirmed!";
            case "BOOKING_CANCELLED" -> "Booking Cancelled";
            case "CHECK_IN" -> "Check-In Successful";
            case "CHECK_OUT" -> "Check-Out Complete";
            default -> "ParkEase Notification";
        };
    }

    private String buildMessage(String type, Map<String, Object> event) {
        return "Dear ParkEase user,\n\nEvent: " + type + "\nDetails: " + event + "\n\nThank you for using ParkEase!";
    }

    private NotificationType parseType(String type) {
        try { return NotificationType.valueOf(type); }
        catch (Exception e) { return NotificationType.GENERAL; }
    }
}
