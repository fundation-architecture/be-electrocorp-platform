package com.electrocorp.electrocorpplatform.shared.infrastructure.messaging;

/**
 * Cabeceras del mensaje que viaja por RabbitMQ. El cuerpo es el evento de integracion en JSON
 * (lenguaje publicado de shared.contracts.events); las cabeceras permiten enrutar y versionar sin leerlo.
 */
public final class IntegrationEventEnvelope {

    public static final String EXCHANGE = "electrocorp.integration-events";
    public static final String DEAD_LETTER_EXCHANGE = "electrocorp.integration-events.dlx";
    public static final String EVENTS_PACKAGE = "com.electrocorp.electrocorpplatform.shared.contracts.events.";

    public static final String HEADER_EVENT_TYPE = "event-type";
    public static final String HEADER_EVENT_VERSION = "event-version";
    public static final String HEADER_SOURCE_SERVICE = "source-service";
    public static final String CURRENT_VERSION = "1";

    private IntegrationEventEnvelope() {
    }

    /** La clave de enrutamiento es el nombre simple del evento, por ejemplo UserRegisteredIntegrationEvent. */
    public static String routingKey(Class<?> eventType) {
        return eventType.getSimpleName();
    }

    public static String queueName(String serviceName) {
        return serviceName + ".integration-events";
    }

    public static String deadLetterQueueName(String serviceName) {
        return queueName(serviceName) + ".dlq";
    }
}
