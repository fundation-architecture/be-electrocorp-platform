package com.electrocorp.electrocorpplatform.shared.contracts.events;

import com.electrocorp.electrocorpplatform.shared.application.events.IntegrationEvent;

import java.time.LocalDateTime;

public record OperationModeActivatedIntegrationEvent(
        Long userId,
        Long modeId,
        String modeName,
        String evidence,
        String explanation,
        String recommendedAction,
        LocalDateTime occurredOn
) implements IntegrationEvent {
}
