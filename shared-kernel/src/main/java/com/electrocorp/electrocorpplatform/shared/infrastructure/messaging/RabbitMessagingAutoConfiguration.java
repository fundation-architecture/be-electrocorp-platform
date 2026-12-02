package com.electrocorp.electrocorpplatform.shared.infrastructure.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarable;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.listener.SimpleMessageListenerContainer;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Comunicacion asincrona entre servicios por RabbitMQ (T-07). Se activa con
 * electrocorp.messaging.rabbitmq.enabled=true; sin esa propiedad (pruebas y ejecucion local de un solo
 * proceso) los eventos de integracion siguen siendo eventos de Spring en memoria.
 *
 * Topologia: un topic exchange compartido, una cola durable por servicio consumidor enlazada a los eventos
 * que le interesan (electrocorp.messaging.rabbitmq.subscriptions) y una cola de mensajes muertos por servicio.
 */
@AutoConfiguration(afterName = "org.springframework.boot.amqp.autoconfigure.RabbitAutoConfiguration")
@ConditionalOnProperty(name = "electrocorp.messaging.rabbitmq.enabled", havingValue = "true")
public class RabbitMessagingAutoConfiguration {

    @Bean
    public RabbitIntegrationEventForwarder rabbitIntegrationEventForwarder(
            RabbitTemplate rabbitTemplate,
            ObjectProvider<JsonMapper> jsonMapper,
            @Value("${spring.application.name}") String serviceName
    ) {
        return new RabbitIntegrationEventForwarder(rabbitTemplate, mapper(jsonMapper), serviceName);
    }

    @Bean
    public Declarables integrationEventsTopology(
            @Value("${spring.application.name}") String serviceName,
            @Value("${electrocorp.messaging.rabbitmq.subscriptions:}") String subscriptions
    ) {
        TopicExchange exchange = new TopicExchange(IntegrationEventEnvelope.EXCHANGE, true, false);
        List<Declarable> declarables = new ArrayList<>(List.of(exchange));
        List<String> eventTypes = eventTypes(subscriptions);
        if (eventTypes.isEmpty()) {
            return new Declarables(declarables);
        }
        DirectExchange deadLetterExchange = new DirectExchange(IntegrationEventEnvelope.DEAD_LETTER_EXCHANGE, true, false);
        String queueName = IntegrationEventEnvelope.queueName(serviceName);
        String deadLetterQueueName = IntegrationEventEnvelope.deadLetterQueueName(serviceName);
        Queue queue = QueueBuilder.durable(queueName)
                .deadLetterExchange(IntegrationEventEnvelope.DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(deadLetterQueueName)
                .build();
        Queue deadLetterQueue = QueueBuilder.durable(deadLetterQueueName).build();
        declarables.addAll(List.of(deadLetterExchange, queue, deadLetterQueue,
                BindingBuilder.bind(deadLetterQueue).to(deadLetterExchange).with(deadLetterQueueName)));
        for (String eventType : eventTypes) {
            Binding binding = BindingBuilder.bind(queue).to(exchange).with(eventType);
            declarables.add(binding);
        }
        return new Declarables(declarables);
    }

    @Bean
    @ConditionalOnProperty(name = "electrocorp.messaging.rabbitmq.subscriptions")
    public SimpleMessageListenerContainer integrationEventsListenerContainer(
            ConnectionFactory connectionFactory,
            ApplicationEventPublisher applicationEventPublisher,
            ObjectProvider<JsonMapper> jsonMapper,
            @Value("${spring.application.name}") String serviceName,
            @Value("${electrocorp.messaging.rabbitmq.max-attempts:3}") int maxAttempts,
            @Value("${electrocorp.messaging.rabbitmq.retry-delay-ms:1000}") long retryDelayMillis
    ) {
        SimpleMessageListenerContainer container = new SimpleMessageListenerContainer(connectionFactory);
        container.setQueueNames(IntegrationEventEnvelope.queueName(serviceName));
        container.setMessageListener(new RabbitIntegrationEventConsumer(
                applicationEventPublisher, mapper(jsonMapper), serviceName, maxAttempts, retryDelayMillis));
        container.setDefaultRequeueRejected(false);
        container.setMissingQueuesFatal(false);
        return container;
    }

    private static JsonMapper mapper(ObjectProvider<JsonMapper> jsonMapper) {
        return jsonMapper.getIfAvailable(() -> JsonMapper.builder().build());
    }

    private static List<String> eventTypes(String subscriptions) {
        return Arrays.stream(subscriptions.split(","))
                .map(String::trim)
                .filter(type -> !type.isEmpty())
                .toList();
    }
}
