package com.electrocorp.electrocorpplatform.shared.contracts.events;

import com.electrocorp.electrocorpplatform.shared.application.events.IntegrationEvent;

import java.time.LocalDateTime;

public record DeviceAssignedToRoomIntegrationEvent(
        Long userId,
        Long deviceId,
        Long roomId,
        LocalDateTime occurredOn
) implements IntegrationEvent {
}
