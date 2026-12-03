package com.electrocorp.electrocorpplatform.shared.contracts.events;

import com.electrocorp.electrocorpplatform.shared.application.events.IntegrationEvent;

import java.time.LocalDateTime;

public record SubscriptionActivatedIntegrationEvent(
        Long userId,
        Long subscriptionId,
        String planCode,
        LocalDateTime occurredOn
) implements IntegrationEvent {
}
