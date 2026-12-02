package com.electrocorp.electrocorpplatform.shared.infrastructure.messaging;

import com.electrocorp.electrocorpplatform.shared.application.events.IntegrationEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;

/**
 * Reenvia a RabbitMQ cada evento de integracion publicado en este servicio, despues del commit de la
 * transaccion que lo origino. Los eventos que llegaron desde RabbitMQ no se reenvian (evita bucles).
 */
public class RabbitIntegrationEventForwarder {

    private static final Logger LOGGER = LoggerFactory.getLogger(RabbitIntegrationEventForwarder.class);

    private final RabbitTemplate rabbitTemplate;
    private final JsonMapper jsonMapper;
    private final String serviceName;

    public RabbitIntegrationEventForwarder(RabbitTemplate rabbitTemplate, JsonMapper jsonMapper, String serviceName) {
        this.rabbitTemplate = rabbitTemplate;
        this.jsonMapper = jsonMapper;
        this.serviceName = serviceName;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void on(IntegrationEvent event) {
        if (RemoteIntegrationEventContext.isReplaying()) {
            return;
        }
        Message message = MessageBuilder.withBody(jsonMapper.writeValueAsBytes(event))
                .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                .setContentEncoding("UTF-8")
                .setMessageId(UUID.randomUUID().toString())
                .setHeader(IntegrationEventEnvelope.HEADER_EVENT_TYPE, event.getClass().getSimpleName())
                .setHeader(IntegrationEventEnvelope.HEADER_EVENT_VERSION, IntegrationEventEnvelope.CURRENT_VERSION)
                .setHeader(IntegrationEventEnvelope.HEADER_SOURCE_SERVICE, serviceName)
                .build();
        try {
            rabbitTemplate.send(IntegrationEventEnvelope.EXCHANGE, IntegrationEventEnvelope.routingKey(event.getClass()), message);
        } catch (AmqpException exception) {
            // El caso de uso ya hizo commit: el fallo del broker se registra y no revierte la operacion del usuario.
            LOGGER.error("Integration event {} could not be sent to RabbitMQ: {}",
                    event.getClass().getSimpleName(), exception.getMessage());
        }
    }
}
