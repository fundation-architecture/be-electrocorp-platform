package com.electrocorp.electrocorpplatform.shared.infrastructure.integration;

import com.electrocorp.electrocorpplatform.shared.contracts.devicecontrol.DeviceSnapshot;
import com.electrocorp.electrocorpplatform.shared.contracts.energymonitoring.DeviceStatusTransition;
import com.electrocorp.electrocorpplatform.shared.contracts.energymonitoring.EnergyMonitoringContextFacade;
import com.electrocorp.electrocorpplatform.shared.contracts.energymonitoring.EnergyReadingSnapshot;
import org.springframework.core.ParameterizedTypeReference;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Contrato de Energy Monitoring resuelto por HTTP contra energy-monitoring-service
 * (/internal/v1/energy-monitoring).
 */
public class HttpEnergyMonitoringContextFacade implements EnergyMonitoringContextFacade {

    private static final ParameterizedTypeReference<List<EnergyReadingSnapshot>> READING_LIST =
            new ParameterizedTypeReference<>() {
            };

    private final InternalServiceClient client;

    public HttpEnergyMonitoringContextFacade(InternalServiceClient client) {
        this.client = client;
    }

    @Override
    public void recordStatusTransition(DeviceSnapshot device, boolean wasActive) {
        // El comando sobre el dispositivo no debe fallar si Energy Monitoring no responde (QA-01, QA-03).
        ServiceFallback.orSkip("Energy usage transition",
                () -> client.post("/internal/v1/energy-monitoring/status-transitions", new DeviceStatusTransition(device, wasActive)));
    }

    @Override
    public void closeUsage(DeviceSnapshot device) {
        ServiceFallback.orSkip("Energy usage closure",
                () -> client.post("/internal/v1/energy-monitoring/usage-closures", device));
    }

    @Override
    public List<EnergyReadingSnapshot> findReadings(Long userId, LocalDateTime from, LocalDateTime to) {
        return orEmpty(client.get("/internal/v1/energy-monitoring/users/{userId}/readings?from={from}&to={to}",
                READING_LIST, userId, from, to));
    }

    @Override
    public List<EnergyReadingSnapshot> findLatestReadings(Long userId) {
        return orEmpty(client.get("/internal/v1/energy-monitoring/users/{userId}/readings/latest", READING_LIST, userId));
    }

    private static List<EnergyReadingSnapshot> orEmpty(List<EnergyReadingSnapshot> readings) {
        return readings == null ? List.of() : readings;
    }
}
