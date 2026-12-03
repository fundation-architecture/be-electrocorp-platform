package com.electrocorp.electrocorpplatform.shared.messaging;

import com.electrocorp.electrocorpplatform.shared.contracts.events.DeviceCreatedIntegrationEvent;
import com.electrocorp.electrocorpplatform.shared.contracts.events.EnergyThresholdExceededIntegrationEvent;
import com.electrocorp.electrocorpplatform.shared.infrastructure.messaging.IntegrationEventEnvelope;
import com.electrocorp.electrocorpplatform.shared.infrastructure.messaging.RabbitIntegrationEventConsumer;
import com.electrocorp.electrocorpplatform.shared.infrastructure.messaging.RabbitIntegrationEventForwarder;
import com.electrocorp.electrocorpplatform.shared.infrastructure.messaging.RabbitMessagingAutoConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Exchange;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.listener.SimpleMessageListenerContainer;
import org.springframework.context.ApplicationEventPublisher;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Flujo de eventos entre servicios con un RabbitMQ real (T-11): misma topologia que en Docker Compose
 * (exchange topic, una cola por servicio consumidor y su DLQ), sin levantar los servicios completos.
 */
@Testcontainers(disabledWithoutDocker = true)
class RabbitMqEventFlowIntegrationTest {

    private static final String ALL_EVENTS_FOR_NOTIFICATIONS =
            "UserRegisteredIntegrationEvent,DeviceCreatedIntegrationEvent,EnergyThresholdExceededIntegrationEvent";
    private static final String EVENTS_FOR_CORE = "UserRegisteredIntegrationEvent,EnergyThresholdExceededIntegrationEvent";

    @Container
    static final GenericContainer<?> RABBITMQ = new GenericContainer<>("rabbitmq:3.13-alpine")
            .withExposedPorts(5672)
            .waitingFor(Wait.forLogMessage(".*Server startup complete.*", 1));

    private static CachingConnectionFactory connectionFactory;
    private static RabbitAdmin admin;

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final List<SimpleMessageListenerContainer> containers = new ArrayList<>();

    @BeforeAll
    static void declareTopology() {
        connectionFactory = new CachingConnectionFactory(RABBITMQ.getHost(), RABBITMQ.getMappedPort(5672));
        admin = new RabbitAdmin(connectionFactory);
        RabbitMessagingAutoConfiguration configuration = new RabbitMessagingAutoConfiguration();
        declare(configuration.integrationEventsTopology("notifications-service", ALL_EVENTS_FOR_NOTIFICATIONS).getDeclarables());
        declare(configuration.integrationEventsTopology("core-service", EVENTS_FOR_CORE).getDeclarables());
    }

    @AfterEach
    void stopListeners() {
        containers.forEach(SimpleMessageListenerContainer::stop);
        admin.purgeQueue(IntegrationEventEnvelope.queueName("notifications-service"), false);
        admin.purgeQueue(IntegrationEventEnvelope.queueName("core-service"), false);
        admin.purgeQueue(IntegrationEventEnvelope.deadLetterQueueName("notifications-service"), false);
    }

    @Test
    void thresholdEventFromEnergyMonitoringReachesNotificationsAndCore() throws InterruptedException {
        // Arrange
        BlockingQueue<Object> notificationsReceived = listen("notifications-service", published -> { });
        BlockingQueue<Object> coreReceived = listen("core-service", published -> { });
        EnergyThresholdExceededIntegrationEvent event = new EnergyThresholdExceededIntegrationEvent(
                7L, 3L, "Terma", new BigDecimal("2500.00"), new BigDecimal("1800"), LocalDateTime.of(2026, 11, 20, 18, 30));

        // Act
        forwarderOf("energy-monitoring-service").on(event);

        // Assert
        assertThat(notificationsReceived.poll(10, TimeUnit.SECONDS)).isEqualTo(event);
        assertThat(coreReceived.poll(10, TimeUnit.SECONDS)).isEqualTo(event);
    }

    @Test
    void eventIsDeliveredOnlyToServicesSubscribedToIt() throws InterruptedException {
        // Arrange
        BlockingQueue<Object> notificationsReceived = listen("notifications-service", published -> { });
        BlockingQueue<Object> coreReceived = listen("core-service", published -> { });
        DeviceCreatedIntegrationEvent event = new DeviceCreatedIntegrationEvent(
                7L, 3L, "Terma", LocalDateTime.of(2026, 11, 20, 18, 30));

        // Act
        forwarderOf("core-service").on(event);

        // Assert
        assertThat(notificationsReceived.poll(10, TimeUnit.SECONDS)).isEqualTo(event);
        assertThat(coreReceived.poll(2, TimeUnit.SECONDS)).isNull();
    }

    @Test
    void eventThatKeepsFailingEndsInTheDeadLetterQueue() {
        // Arrange
        listen("notifications-service", published -> {
            throw new IllegalStateException("notifications_db is down");
        });
        EnergyThresholdExceededIntegrationEvent event = new EnergyThresholdExceededIntegrationEvent(
                7L, 3L, "Terma", new BigDecimal("2500.00"), new BigDecimal("1800"), LocalDateTime.of(2026, 11, 20, 18, 30));

        // Act
        forwarderOf("energy-monitoring-service").on(event);

        // Assert
        Message deadLetter = new RabbitTemplate(connectionFactory)
                .receive(IntegrationEventEnvelope.deadLetterQueueName("notifications-service"), 15_000);
        assertThat(deadLetter).isNotNull();
        assertThat(deadLetter.getMessageProperties().<String>getHeader(IntegrationEventEnvelope.HEADER_EVENT_TYPE))
                .isEqualTo("EnergyThresholdExceededIntegrationEvent");
    }

    private RabbitIntegrationEventForwarder forwarderOf(String serviceName) {
        return new RabbitIntegrationEventForwarder(new RabbitTemplate(connectionFactory), jsonMapper, serviceName);
    }

    private BlockingQueue<Object> listen(String serviceName, ApplicationEventPublisher handler) {
        BlockingQueue<Object> received = new LinkedBlockingQueue<>();
        ApplicationEventPublisher publisher = event -> {
            handler.publishEvent(event);
            received.add(event);
        };
        SimpleMessageListenerContainer container = new SimpleMessageListenerContainer(connectionFactory);
        container.setQueueNames(IntegrationEventEnvelope.queueName(serviceName));
        container.setMessageListener(new RabbitIntegrationEventConsumer(publisher, jsonMapper, serviceName, 3, 10));
        container.setDefaultRequeueRejected(false);
        container.start();
        containers.add(container);
        return received;
    }

    private static void declare(java.util.Collection<org.springframework.amqp.core.Declarable> declarables) {
        declarables.stream().filter(Exchange.class::isInstance).map(Exchange.class::cast).forEach(admin::declareExchange);
        declarables.stream().filter(Queue.class::isInstance).map(Queue.class::cast).forEach(admin::declareQueue);
        declarables.stream().filter(Binding.class::isInstance).map(Binding.class::cast).forEach(admin::declareBinding);
    }
}
