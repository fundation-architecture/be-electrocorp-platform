package com.electrocorp.electrocorpplatform.shared.contracts.energymonitoring;

import com.electrocorp.electrocorpplatform.shared.contracts.devicecontrol.DeviceSnapshot;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Contrato de Energy Monitoring para otros servicios: registrar el uso cuando Device Control cambia el
 * estado de un dispositivo y consultar las lecturas de un usuario.
 */
public interface EnergyMonitoringContextFacade {

    /** Abre o cierra el intervalo de uso del dispositivo segun su estado anterior y el actual. */
    void recordStatusTransition(DeviceSnapshot device, boolean wasActive);

    /** Cierra el intervalo de uso abierto del dispositivo (por ejemplo, al eliminarlo). */
    void closeUsage(DeviceSnapshot device);

    List<EnergyReadingSnapshot> findReadings(Long userId, LocalDateTime from, LocalDateTime to);

    /** Lecturas del usuario ordenadas de la mas reciente a la mas antigua. */
    List<EnergyReadingSnapshot> findLatestReadings(Long userId);
}
