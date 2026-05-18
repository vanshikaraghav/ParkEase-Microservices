package com.parkease.parkinglot.messaging;

import com.parkease.parkinglot.dto.SpotCountUpdateEvent;
import com.parkease.parkinglot.service.ParkingLotService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ParkingLotEventConsumer {

    private final ParkingLotService lotService;

    /**
     * Listens for spot-count updates published by booking-service.
     * When a spot is RESERVED  → delta = -1 (available count decreases)
     * When a spot is RELEASED  → delta = +1 (available count increases)
     */
    @RabbitListener(queues = "#{@analyticsQueue}")
    public void handleSpotCountUpdate(SpotCountUpdateEvent event) {
        if (event == null || event.getLotId() == null) {
            log.warn("Received null/invalid SpotCountUpdateEvent, skipping");
            return;
        }
        log.info("Received SpotCountUpdateEvent: lotId={} delta={} type={}",
                event.getLotId(), event.getDelta(), event.getEventType());
        try {
            lotService.updateAvailableSpots(event.getLotId(), event.getDelta());
        } catch (Exception ex) {
            log.error("Failed to update spot count for lotId={}: {}", event.getLotId(), ex.getMessage());
        }
    }
}
