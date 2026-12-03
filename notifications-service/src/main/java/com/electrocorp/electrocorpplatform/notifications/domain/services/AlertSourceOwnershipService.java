package com.electrocorp.electrocorpplatform.notifications.domain.services;

import com.electrocorp.electrocorpplatform.notifications.domain.model.valueobjects.AlertSourceType;
import com.electrocorp.electrocorpplatform.shared.contracts.core.CoreOwnershipFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Valida que el origen de una alerta pertenezca al usuario. Los recursos de origen (dispositivos, grupos,
 * rutinas, locales, ambientes y metas) estan en core-service y se consultan con {@link CoreOwnershipFacade}.
 */
@Service
@RequiredArgsConstructor
public class AlertSourceOwnershipService {

    private final CoreOwnershipFacade coreOwnershipFacade;

    public void validateSourceOwnership(Long userId, AlertSourceType sourceType, String sourceId) {
        if (sourceType == null || sourceType == AlertSourceType.SYSTEM || sourceType == AlertSourceType.RULE
                || sourceType == AlertSourceType.REPORT || sourceType == AlertSourceType.MODE) {
            return;
        }

        if (sourceId == null || sourceId.isBlank()) {
            return;
        }

        coreOwnershipFacade.ensureSourceBelongsToUser(userId, sourceType.name(), parseId(sourceId));
    }

    private Long parseId(String sourceId) {
        try {
            return Long.parseLong(sourceId.trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Alert source id must be numeric for this source type.");
        }
    }
}
