package com.electrocorp.electrocorpplatform.shared.infrastructure.messaging;

import com.electrocorp.electrocorpplatform.shared.contracts.events.EnergyThresholdExceededIntegrationEvent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.ApplicationEventPublisher;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class RabbitIntegrationEventBridgeTest {

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final EnergyThresholdExceededIntegrationEvent event = new EnergyThresholdExceededIntegrationEvent(
            7L, 3L, "Terma", new BigDecimal("2100.00"), new BigDecimal("1800"), LocalDateTime.of(2026, 11, 20, 18, 30));

    @Test
    void forwarderSendsVersionedEnvelopeWithEventNameAsRoutingKey() {
        // Arrange
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        RabbitIntegrationEventForwarder forwarder = new RabbitIntegrationEventForwarder(rabbitTemplate, jsonMapper, "energy-monitoring-service");
        ArgumentCaptor<Message> message = ArgumentCaptor.forClass(Message.class);

        // Act
        forwarder.on(event);

        // Assert
        verify(rabbitTemplate).send(eq(IntegrationEventEnvelope.EXCHANGE), eq("EnergyThresholdExceededIntegrationEvent"), message.capture());
        assertThat(message.getValue().getMessageProperties().<String>getHeader(IntegrationEventEnvelope.HEADER_EVENT_VERSION)).isEqualTo("1");
        assertThat(message.getValue().getMessageProperties().<String>getHeader(IntegrationEventEnvelope.HEADER_SOURCE_SERVICE))
                .isEqualTo("energy-monitoring-service");
    }

    @Test
    void consumerRepublishesEventFromAnotherServiceWithoutForwardingItAgain() {
        // Arrange
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        RabbitIntegrationEventForwarder forwarder = new RabbitIntegrationEventForwarder(rabbitTemplate, jsonMapper, "notifications-service");
        ApplicationEventPublisher publisher = published -> forwarder.on((EnergyThresholdExceededIntegrationEvent) published);
        RabbitIntegrationEventConsumer consumer = new RabbitIntegrationEventConsumer(publisher, jsonMapper, "notifications-service", 3, 0);

        // Act
        consumer.onMessage(message("energy-monitoring-service", "1"));

        // Assert
        verify(rabbitTemplate, never()).send(anyString(), anyString(), any(Message.class));
        assertThat(consumer.read(message("energy-monitoring-service", "1"))).isEqualTo(event);
    }

    @Test
    void consumerIgnoresEventsPublishedByItself() {
        // Arrange
        ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
        RabbitIntegrationEventConsumer consumer = new RabbitIntegrationEventConsumer(publisher, jsonMapper, "core-service", 3, 0);

        // Act
        consumer.onMessage(message("core-service", "1"));

        // Assert
        verify(publisher, never()).publishEvent(any(Object.class));
    }

    @Test
    void consumerSendsMessageToDeadLetterQueueAfterExhaustingRetries() {
        // Arrange
        ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
        doThrow(new IllegalStateException("database down")).when(publisher).publishEvent(any(Object.class));
        RabbitIntegrationEventConsumer consumer = new RabbitIntegrationEventConsumer(publisher, jsonMapper, "notifications-service", 3, 0);

        // Act and Assert
        assertThatThrownBy(() -> consumer.onMessage(message("energy-monitoring-service", "1")))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class);
        verify(publisher, times(3)).publishEvent(any(Object.class));
    }

    @Test
    void consumerRejectsUnknownVersion() {
        // Arrange
        ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
        RabbitIntegrationEventConsumer consumer = new RabbitIntegrationEventConsumer(publisher, jsonMapper, "notifications-service", 3, 0);

        // Act and Assert
        assertThatThrownBy(() -> consumer.onMessage(message("energy-monitoring-service", "2")))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class);
        verify(publisher, never()).publishEvent(any(Object.class));
    }

    private Message message(String source, String version) {
        return MessageBuilder.withBody(jsonMapper.writeValueAsBytes(event))
                .setHeader(IntegrationEventEnvelope.HEADER_EVENT_TYPE, "EnergyThresholdExceededIntegrationEvent")
                .setHeader(IntegrationEventEnvelope.HEADER_EVENT_VERSION, version)
                .setHeader(IntegrationEventEnvelope.HEADER_SOURCE_SERVICE, source)
                .build();
    }
}
