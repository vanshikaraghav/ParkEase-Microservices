package com.parkease.spot.messaging;

import com.parkease.spot.dto.SpotStateChangeEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class SpotEventProducer {

    private final RabbitTemplate rabbitTemplate;

    @Value("${parkease.rabbitmq.exchange}")
    private String exchange;

    public void publishStateChange(SpotStateChangeEvent event) {
        String routingKey = "spot.state." + event.getNewStatus().name().toLowerCase();
        log.info("Publishing spot state event: spotId={} → {} (routingKey={})",
                event.getSpotId(), event.getNewStatus(), routingKey);
        rabbitTemplate.convertAndSend(exchange, routingKey, event);
    }
}