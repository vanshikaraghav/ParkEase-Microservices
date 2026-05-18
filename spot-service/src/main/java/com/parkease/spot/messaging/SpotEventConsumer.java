package com.parkease.spot.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.parkease.spot.service.SpotService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Consumes booking lifecycle events published by booking-service.
 * Each event carries { spotId, bookingId, eventType } as a JSON map.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SpotEventConsumer {

    private final SpotService spotService;
    private final ObjectMapper objectMapper;

   @RabbitListener(queues = "${parkease.rabbitmq.queues.booking-created}")
public void onBookingCreated(Map<String, Object> payload) {
    try {
        Long spotId = toLong(payload.get("spotId"));
        log.info("BookingCreated received: spotId={}", spotId);
        spotService.reserveSpot(spotId);   // bookingId hata do
    } catch (Exception e) {
        log.error("Failed to handle booking.created event: {}", e.getMessage());
    }
}

@RabbitListener(queues = "${parkease.rabbitmq.queues.booking-cancelled}")
public void onBookingCancelled(Map<String, Object> payload) {
    try {
        Long spotId = toLong(payload.get("spotId"));
        log.info("BookingCancelled received: spotId={}", spotId);
        spotService.releaseSpot(spotId);   // bookingId hata do
    } catch (Exception e) {
        log.error("Failed to handle booking.cancelled event: {}", e.getMessage());
    }
}

    private Long toLong(Object value) {
        if (value == null) return null;
        return Long.valueOf(value.toString());
    }
}