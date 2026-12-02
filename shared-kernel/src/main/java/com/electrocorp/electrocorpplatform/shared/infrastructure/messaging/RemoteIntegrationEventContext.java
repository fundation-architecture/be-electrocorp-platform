package com.electrocorp.electrocorpplatform.shared.infrastructure.messaging;

/**
 * Marca el hilo mientras un evento recibido de RabbitMQ se vuelve a publicar dentro del servicio,
 * para que RabbitIntegrationEventForwarder no lo envie de nuevo al broker.
 */
public final class RemoteIntegrationEventContext {

    private static final ThreadLocal<Boolean> REPLAYING = ThreadLocal.withInitial(() -> false);

    private RemoteIntegrationEventContext() {
    }

    public static boolean isReplaying() {
        return REPLAYING.get();
    }

    public static void replay(Runnable action) {
        REPLAYING.set(true);
        try {
            action.run();
        } finally {
            REPLAYING.remove();
        }
    }
}
