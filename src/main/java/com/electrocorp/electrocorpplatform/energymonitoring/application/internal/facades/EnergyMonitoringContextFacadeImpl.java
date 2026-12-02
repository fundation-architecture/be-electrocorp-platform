package com.electrocorp.electrocorpplatform.energymonitoring.application.internal.facades;

import com.electrocorp.electrocorpplatform.energymonitoring.application.services.EnergyReadingRecorderService;
import com.electrocorp.electrocorpplatform.energymonitoring.domain.model.aggregates.EnergyReading;
import com.electrocorp.electrocorpplatform.energymonitoring.domain.repositories.EnergyReadingRepository;
import com.electrocorp.electrocorpplatform.shared.contracts.devicecontrol.DeviceSnapshot;
import com.electrocorp.electrocorpplatform.shared.contracts.energymonitoring.EnergyMonitoringContextFacade;
import com.electrocorp.electrocorpplatform.shared.contracts.energymonitoring.EnergyReadingSnapshot;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Implementacion local del contrato de Energy Monitoring sobre energy_monitoring_db.
 */
@Service
@RequiredArgsConstructor
public class EnergyMonitoringContextFacadeImpl implements EnergyMonitoringContextFacade {

    private final EnergyReadingRecorderService energyReadingRecorderService;
    private final EnergyReadingRepository energyReadingRepository;

    @Override
    public void recordStatusTransition(DeviceSnapshot device, boolean wasActive) {
        energyReadingRecorderService.recordStatusTransition(device, wasActive);
    }

    @Override
    public void closeUsage(DeviceSnapshot device) {
        energyReadingRecorderService.closeUsage(device);
    }

    @Override
    @Transactional(readOnly = true)
    public List<EnergyReadingSnapshot> findReadings(Long userId, LocalDateTime from, LocalDateTime to) {
        return energyReadingRepository.findByUserIdAndRecordedAtBetween(userId, from, to).stream()
                .map(EnergyMonitoringContextFacadeImpl::toSnapshot)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<EnergyReadingSnapshot> findLatestReadings(Long userId) {
        return energyReadingRepository.findByUserIdOrderByRecordedAtDesc(userId).stream()
                .map(EnergyMonitoringContextFacadeImpl::toSnapshot)
                .toList();
    }

    private static EnergyReadingSnapshot toSnapshot(EnergyReading reading) {
        return new EnergyReadingSnapshot(
                reading.getId(),
                reading.getUserId(),
                reading.getDeviceId(),
                reading.getDeviceName(),
                reading.getRecordedAt(),
                reading.getWatts(),
                reading.getKilowattHours(),
                reading.getEstimatedCost(),
                reading.getStatus() != null ? reading.getStatus().name() : null
        );
    }
}
