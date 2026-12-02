package com.electrocorp.electrocorpplatform.shared.infrastructure.messaging;

import com.electrocorp.electrocorpplatform.shared.application.events.IntegrationEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageListener;
import org.springframework.context.ApplicationEventPublisher;
import tools.jackson.databind.json.JsonMapper;

/**
 * Recibe eventos de integracion de otros servicios y los vuelve a publicar como eventos de Spring, de modo
 * que los manejadores existentes (NotificationIntegrationEventHandler, ReportingIntegrationEventHandler)
 * funcionan igual que en el monolito. Si el manejador falla, el contenedor reintenta y, agotados los
 * reintentos, el mensaje pasa a la cola de mensajes muertos (DLQ) del servicio.
 */
public class RabbitIntegrationEventConsumer implements MessageListener {

    private static final Logger LOGGER = LoggerFactory.getLogger(RabbitIntegrationEventConsumer.class);

    private final ApplicationEventPublisher applicationEventPublisher;
    private final JsonMapper jsonMapper;
    private final String serviceName;
    private final int maxAttempts;
    private final long retryDelayMillis;

    public RabbitIntegrationEventConsumer(
            ApplicationEventPublisher applicationEventPublisher,
            JsonMapper jsonMapper,
            String serviceName,
            int maxAttempts,
            long retryDelayMillis
    ) {
        this.applicationEventPublisher = applicationEventPublisher;
        this.jsonMapper = jsonMapper;
        this.serviceName = serviceName;
        this.maxAttempts = Math.max(1, maxAttempts);
        this.retryDelayMillis = Math.max(0, retryDelayMillis);
    }

    @Override
    public void onMessage(Message message) {
        Object source = message.getMessageProperties().getHeader(IntegrationEventEnvelope.HEADER_SOURCE_SERVICE);
        if (serviceName.equals(source)) {
            return; // el servicio ya lo proceso en memoria al publicarlo
        }
        IntegrationEvent event = read(message);
        LOGGER.info("Integration event {} received from {}", event.getClass().getSimpleName(), source);
        for (int attempt = 1; ; attempt++) {
            try {
                RemoteIntegrationEventContext.replay(() -> applicationEventPublisher.publishEvent(event));
                return;
            } catch (RuntimeException exception) {
                if (attempt >= maxAttempts) {
                    LOGGER.error("Integration event {} failed after {} attempts; sent to the dead letter queue",
                            event.getClass().getSimpleName(), attempt, exception);
                    throw new AmqpRejectAndDontRequeueException("Handler failed for " + event.getClass().getSimpleName(), exception);
                }
                LOGGER.warn("Integration event {} failed (attempt {} of {}): {}",
                        event.getClass().getSimpleName(), attempt, maxAttempts, exception.getMessage());
                pause(retryDelayMillis * attempt);
            }
        }
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new AmqpRejectAndDontRequeueException("Interrupted while retrying an integration event", interrupted);
        }
    }

    IntegrationEvent read(Message message) {
        Object type = message.getMessageProperties().getHeader(IntegrationEventEnvelope.HEADER_EVENT_TYPE);
        Object version = message.getMessageProperties().getHeader(IntegrationEventEnvelope.HEADER_EVENT_VERSION);
        if (!IntegrationEventEnvelope.CURRENT_VERSION.equals(String.valueOf(version))) {
            throw new AmqpRejectAndDontRequeueException("Unsupported integration event version " + version + " for " + type);
        }
        try {
            Class<?> eventClass = Class.forName(IntegrationEventEnvelope.EVENTS_PACKAGE + type);
            if (!IntegrationEvent.class.isAssignableFrom(eventClass)) {
                throw new AmqpRejectAndDontRequeueException("Not an integration event: " + type);
            }
            return (IntegrationEvent) jsonMapper.readValue(message.getBody(), eventClass);
        } catch (ClassNotFoundException exception) {
            throw new AmqpRejectAndDontRequeueException("Unknown integration event type " + type, exception);
        }
    }
}
