package com.parkease.booking.events;

import com.parkease.booking.config.RabbitMQConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class BookingEventProducer {

    private final RabbitTemplate rabbitTemplate;

    public void publishBookingCreated(BookingCreatedEvent event) {
        log.info("Publishing BookingCreatedEvent for bookingId: {}", event.getBookingId());
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, "booking.created", event);
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, "notification.booking.created", event);
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, "analytics.booking.created", event);
    }

    public void publishBookingCancelled(BookingCancelledEvent event) {
        log.info("Publishing BookingCancelledEvent for bookingId: {}", event.getBookingId());
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, "booking.cancelled", event);
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, "notification.booking.cancelled", event);
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, "analytics.booking.cancelled", event);
    }

    public void publishCheckoutCompleted(CheckoutCompletedEvent event) {
        log.info("Publishing CheckoutCompletedEvent for bookingId: {}", event.getBookingId());
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, "notification.checkout.completed", event);
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, "analytics.checkout.completed", event);
    }
}
