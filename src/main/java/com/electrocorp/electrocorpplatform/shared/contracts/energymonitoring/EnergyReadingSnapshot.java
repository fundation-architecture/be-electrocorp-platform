package com.electrocorp.electrocorpplatform.shared.contracts.energymonitoring;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Lectura de energia que Energy Monitoring publica a otros servicios (por ejemplo, Reporting).
 */
public record EnergyReadingSnapshot(
        Long id,
        Long userId,
        Long deviceId,
        String deviceName,
        LocalDateTime recordedAt,
        BigDecimal watts,
        BigDecimal kilowattHours,
        BigDecimal estimatedCost,
        String status
) {
}
