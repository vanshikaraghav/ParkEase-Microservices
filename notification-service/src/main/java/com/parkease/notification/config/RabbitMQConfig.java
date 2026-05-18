package com.parkease.notification.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE           = "parkease.exchange";
    public static final String NOTIFICATION_QUEUE = "notification.queue";
    public static final String BOOKING_CREATED_Q  = "booking.created.queue";
    public static final String BOOKING_CANCELLED_Q= "booking.cancelled.queue";

    @Bean public TopicExchange exchange() { return new TopicExchange(EXCHANGE, true, false); }
    @Bean public Queue notificationQueue() { return QueueBuilder.durable(NOTIFICATION_QUEUE).build(); }
    @Bean public Queue bookingCreatedQueue() { return QueueBuilder.durable(BOOKING_CREATED_Q).build(); }
    @Bean public Queue bookingCancelledQueue() { return QueueBuilder.durable(BOOKING_CANCELLED_Q).build(); }

    @Bean public Binding notifBinding() { return BindingBuilder.bind(notificationQueue()).to(exchange()).with("notification.#"); }
    @Bean public Binding bcBinding()    { return BindingBuilder.bind(bookingCreatedQueue()).to(exchange()).with("booking.created"); }
    @Bean public Binding bxBinding()    { return BindingBuilder.bind(bookingCancelledQueue()).to(exchange()).with("booking.cancelled"); }

    @Bean public Jackson2JsonMessageConverter converter() { return new Jackson2JsonMessageConverter(); }
    @Bean public RabbitTemplate rabbitTemplate(ConnectionFactory cf) {
        RabbitTemplate t = new RabbitTemplate(cf); t.setMessageConverter(converter()); return t;
    }

    @Bean
    public org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(ConnectionFactory connectionFactory) {
        org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory factory = new org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(converter());
        return factory;
    }
}
