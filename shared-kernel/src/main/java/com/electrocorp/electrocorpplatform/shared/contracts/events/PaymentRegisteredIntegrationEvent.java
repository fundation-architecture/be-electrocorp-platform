package com.electrocorp.electrocorpplatform.shared.contracts.events;

import com.electrocorp.electrocorpplatform.shared.application.events.IntegrationEvent;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentRegisteredIntegrationEvent(
        Long userId,
        Long paymentId,
        BigDecimal amount,
        LocalDateTime occurredOn
) implements IntegrationEvent {
}
