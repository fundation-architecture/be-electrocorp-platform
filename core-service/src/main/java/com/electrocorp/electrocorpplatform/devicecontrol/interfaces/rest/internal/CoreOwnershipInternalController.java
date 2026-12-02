package com.electrocorp.electrocorpplatform.devicecontrol.interfaces.rest.internal;

import com.electrocorp.electrocorpplatform.shared.contracts.core.CoreOwnershipFacade;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * API interna para que Notifications valide que el origen de una regla de alerta pertenece al usuario.
 * Responde 204 si pertenece y 400 si no. El API Gateway no enruta /internal/**.
 */
@Hidden
@RestController
@RequestMapping("/internal/v1/core/ownership")
@RequiredArgsConstructor
public class CoreOwnershipInternalController {

    private final CoreOwnershipFacade coreOwnershipFacade;

    @GetMapping("/users/{userId}/sources/{sourceType}/{sourceId}")
    public ResponseEntity<Void> ensureSourceBelongsToUser(
            @PathVariable Long userId,
            @PathVariable String sourceType,
            @PathVariable Long sourceId
    ) {
        coreOwnershipFacade.ensureSourceBelongsToUser(userId, sourceType, sourceId);
        return ResponseEntity.noContent().build();
    }
}
