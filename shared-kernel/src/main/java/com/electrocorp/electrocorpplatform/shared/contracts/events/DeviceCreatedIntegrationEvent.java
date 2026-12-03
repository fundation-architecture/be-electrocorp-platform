package com.electrocorp.electrocorpplatform.shared.contracts.events;

import com.electrocorp.electrocorpplatform.shared.application.events.IntegrationEvent;

import java.time.LocalDateTime;

public record DeviceCreatedIntegrationEvent(
        Long userId,
        Long deviceId,
        String deviceName,
        LocalDateTime occurredOn
) implements IntegrationEvent {
}
