package com.electrocorp.electrocorpplatform.shared.contracts.events;

import com.electrocorp.electrocorpplatform.shared.application.events.IntegrationEvent;

import java.time.LocalDateTime;

public record MaintenanceTicketCreatedIntegrationEvent(
        Long userId,
        Long ticketId,
        Long deviceId,
        LocalDateTime occurredOn
) implements IntegrationEvent {
}
