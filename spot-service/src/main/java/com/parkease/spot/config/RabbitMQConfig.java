package com.parkease.spot.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    @Value("${parkease.rabbitmq.exchange}")
    private String exchange;

    @Value("${parkease.rabbitmq.queues.booking-created}")
    private String bookingCreatedQueue;

    @Value("${parkease.rabbitmq.queues.booking-cancelled}")
    private String bookingCancelledQueue;

    @Value("${parkease.rabbitmq.queues.analytics}")
    private String analyticsQueue;

    @Value("${parkease.rabbitmq.queues.notification}")
    private String notificationQueue;

    @Bean
    public TopicExchange parkEaseExchange() {
        return new TopicExchange(exchange, true, false);
    }

    @Bean public Queue bookingCreatedQueue()   { return QueueBuilder.durable(bookingCreatedQueue).build(); }
    @Bean public Queue bookingCancelledQueue() { return QueueBuilder.durable(bookingCancelledQueue).build(); }
    @Bean public Queue analyticsQueue()        { return QueueBuilder.durable(analyticsQueue).build(); }
    @Bean public Queue notificationQueue()     { return QueueBuilder.durable(notificationQueue).build(); }

    @Bean
    public Binding bookingCreatedBinding() {
        return BindingBuilder.bind(bookingCreatedQueue()).to(parkEaseExchange()).with("booking.created");
    }

    @Bean
    public Binding bookingCancelledBinding() {
        return BindingBuilder.bind(bookingCancelledQueue()).to(parkEaseExchange()).with("booking.cancelled");
    }

    @Bean
    public Binding analyticsSpotBinding() {
        return BindingBuilder.bind(analyticsQueue()).to(parkEaseExchange()).with("spot.#");
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory factory) {
        RabbitTemplate template = new RabbitTemplate(factory);
        template.setMessageConverter(jsonMessageConverter());
        return template;
    }
}