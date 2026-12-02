package com.electrocorp.electrocorpplatform.shared.infrastructure.integration;

import com.electrocorp.electrocorpplatform.shared.contracts.core.CoreOwnershipFacade;

/**
 * Contrato de pertenencia de recursos de core-service (dispositivos, grupos, rutinas, locales, ambientes y metas)
 * resuelto por HTTP (/internal/v1/core/ownership). Un 400 de core-service vuelve como IllegalArgumentException,
 * igual que la implementacion local.
 */
public class HttpCoreOwnershipFacade implements CoreOwnershipFacade {

    private final InternalServiceClient client;

    public HttpCoreOwnershipFacade(InternalServiceClient client) {
        this.client = client;
    }

    @Override
    public void ensureSourceBelongsToUser(Long userId, String sourceType, Long sourceId) {
        if (sourceType == null || sourceType.isBlank() || sourceId == null) {
            return;
        }
        client.get("/internal/v1/core/ownership/users/{userId}/sources/{sourceType}/{sourceId}",
                Void.class, userId, sourceType.trim().toUpperCase(), sourceId);
    }
}
