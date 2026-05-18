package com.parkease.parkinglot.config;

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

    @Value("${parkease.rabbitmq.queues.analytics}")
    private String analyticsQueue;

    @Value("${parkease.rabbitmq.queues.notification}")
    private String notificationQueue;

    // ─── Exchange ─────────────────────────────────────────────────────────

    @Bean
    public TopicExchange parkEaseExchange() {
        return new TopicExchange(exchange, true, false);
    }

    // ─── Queues ───────────────────────────────────────────────────────────

    @Bean
    public Queue analyticsQueue() {
        return QueueBuilder.durable(analyticsQueue).build();
    }

    @Bean
    public Queue notificationQueue() {
        return QueueBuilder.durable(notificationQueue).build();
    }

    // ─── Bindings ─────────────────────────────────────────────────────────

    @Bean
    public Binding analyticsBinding() {
        return BindingBuilder.bind(analyticsQueue()).to(parkEaseExchange()).with("lot.#");
    }

    @Bean
    public Binding notificationBinding() {
        return BindingBuilder.bind(notificationQueue()).to(parkEaseExchange()).with("lot.created");
    }

    // ─── Serialization ────────────────────────────────────────────────────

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

