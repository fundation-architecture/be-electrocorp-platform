package com.electrocorp.electrocorpplatform.shared.contracts.events;

import com.electrocorp.electrocorpplatform.shared.application.events.IntegrationEvent;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EnergyThresholdExceededIntegrationEvent(
        Long userId,
        Long deviceId,
        String deviceName,
        BigDecimal watts,
        BigDecimal thresholdWatts,
        LocalDateTime occurredOn
) implements IntegrationEvent {
}
