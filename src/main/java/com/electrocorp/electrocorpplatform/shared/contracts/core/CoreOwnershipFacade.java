package com.electrocorp.electrocorpplatform.shared.contracts.core;

/**
 * Contrato de core-service para validar que un recurso (dispositivo, grupo, rutina, local, ambiente o
 * meta de energia) pertenece a un usuario. Notifications lo usa antes de asociar una alerta a su origen.
 */
public interface CoreOwnershipFacade {

    /**
     * Lanza IllegalArgumentException si el recurso no existe o no pertenece al usuario.
     *
     * @param sourceType DEVICE, GROUP, ROUTINE, WORKPLACE, ROOM o GOAL
     */
    void ensureSourceBelongsToUser(Long userId, String sourceType, Long sourceId);
}
