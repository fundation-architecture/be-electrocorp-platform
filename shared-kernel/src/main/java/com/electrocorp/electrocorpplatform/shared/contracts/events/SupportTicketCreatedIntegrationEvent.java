package com.electrocorp.electrocorpplatform.shared.contracts.events;

import com.electrocorp.electrocorpplatform.shared.application.events.IntegrationEvent;

import java.time.LocalDateTime;

public record SupportTicketCreatedIntegrationEvent(
        Long userId,
        Long ticketId,
        String priority,
        LocalDateTime occurredOn
) implements IntegrationEvent {
}
