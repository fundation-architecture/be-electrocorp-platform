package com.electrocorp.electrocorpplatform.shared.infrastructure.integration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Supplier;

/**
 * Degradacion controlada (QA-03): cuando el servicio dueno de un dato complementario no responde
 * (sin conexion, timeout o 5xx, que InternalServiceClient reporta como IllegalStateException), la operacion
 * principal continua con un valor por defecto en lugar de fallar. Los errores de negocio (4xx) no se ocultan.
 */
final class ServiceFallback {

    private static final Logger LOGGER = LoggerFactory.getLogger(ServiceFallback.class);

    private ServiceFallback() {
    }

    static <T> T orDefault(String operation, Supplier<T> call, T fallback) {
        try {
            return call.get();
        } catch (IllegalStateException unavailable) {
            LOGGER.warn("{} degraded, using default value: {}", operation, unavailable.getMessage());
            return fallback;
        }
    }

    static void orSkip(String operation, Runnable call) {
        try {
            call.run();
        } catch (IllegalStateException unavailable) {
            LOGGER.warn("{} skipped because the service is unavailable: {}", operation, unavailable.getMessage());
        }
    }
}
