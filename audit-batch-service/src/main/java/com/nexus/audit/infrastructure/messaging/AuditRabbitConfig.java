package com.nexus.audit.infrastructure.messaging;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AuditRabbitConfig {

    public static final String EXCHANGE_NAME = "nexus.events.exchange";
    public static final String AUDIT_QUEUE = "audit.events.queue";

    @Bean
    public TopicExchange nexusExchange() {
        return new TopicExchange(EXCHANGE_NAME);
    }

    @Bean
    public Queue auditQueue() {
        return QueueBuilder.durable(AUDIT_QUEUE).build();
    }

    // El comodín "#" captura absolutamente todos los eventos publicados en el Exchange
    @Bean
    public Binding auditBinding(Queue auditQueue, TopicExchange nexusExchange) {
        return BindingBuilder.bind(auditQueue).to(nexusExchange).with("#");
    }

}
