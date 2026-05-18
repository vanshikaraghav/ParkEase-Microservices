package com.parkease.analytics.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE             = "parkease.exchange";
    public static final String ANALYTICS_QUEUE      = "analytics.queue";
    public static final String BOOKING_CREATED_Q    = "booking.created.queue";
    public static final String BOOKING_CANCELLED_Q  = "booking.cancelled.queue";

    @Bean public TopicExchange exchange() { return new TopicExchange(EXCHANGE, true, false); }
    @Bean public Queue analyticsQueue()   { return QueueBuilder.durable(ANALYTICS_QUEUE).build(); }
    @Bean public Queue bookingCreatedQ()  { return QueueBuilder.durable(BOOKING_CREATED_Q).build(); }
    @Bean public Queue bookingCancelledQ(){ return QueueBuilder.durable(BOOKING_CANCELLED_Q).build(); }

    @Bean public Binding analyticsBinding() { return BindingBuilder.bind(analyticsQueue()).to(exchange()).with("analytics.#"); }
    @Bean public Binding createdBinding()   { return BindingBuilder.bind(bookingCreatedQ()).to(exchange()).with("booking.created"); }
    @Bean public Binding cancelledBinding() { return BindingBuilder.bind(bookingCancelledQ()).to(exchange()).with("booking.cancelled"); }

    @Bean public Jackson2JsonMessageConverter converter() { return new Jackson2JsonMessageConverter(); }
    @Bean public RabbitTemplate rabbitTemplate(ConnectionFactory cf) {
        RabbitTemplate t = new RabbitTemplate(cf); t.setMessageConverter(converter()); return t;
    }
}
