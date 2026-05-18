package com.parkease.parkinglot.messaging;

import com.parkease.parkinglot.dto.ParkingLotResponse;
import com.parkease.parkinglot.dto.SpotCountUpdateEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
@Slf4j
public class ParkingLotEventProducer {

    private final RabbitTemplate rabbitTemplate;

    @Value("${parkease.rabbitmq.exchange}")
    private String exchange;

    public void publishLotCreatedEvent(ParkingLotResponse lotResponse) {
        log.info("Publishing lot.created event for lotId={}", lotResponse.getLotId());
        rabbitTemplate.convertAndSend(exchange, "lot.created", lotResponse);
    }

    public void publishSpotCountUpdate(Long lotId, int delta, String eventType) {
        SpotCountUpdateEvent event = SpotCountUpdateEvent.builder()
                .lotId(lotId)
                .delta(delta)
                .eventType(eventType)
                .timestamp(LocalDateTime.now())
                .build();
        log.info("Publishing spot count update: lotId={} delta={} type={}", lotId, delta, eventType);
        rabbitTemplate.convertAndSend(exchange, "lot.spot.update", event);
    }
}
