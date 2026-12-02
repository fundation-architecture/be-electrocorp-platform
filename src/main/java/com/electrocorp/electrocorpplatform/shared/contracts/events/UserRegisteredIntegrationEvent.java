package com.electrocorp.electrocorpplatform.shared.contracts.events;

import com.electrocorp.electrocorpplatform.shared.application.events.IntegrationEvent;

import java.time.LocalDateTime;

public record UserRegisteredIntegrationEvent(
        Long userId,
        String email,
        LocalDateTime occurredOn
) implements IntegrationEvent {
}
