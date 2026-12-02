package com.electrocorp.electrocorpplatform.shared.contracts.energymonitoring;

import com.electrocorp.electrocorpplatform.shared.contracts.devicecontrol.DeviceSnapshot;

/**
 * Cambio de estado de un dispositivo que Device Control envia a Energy Monitoring para abrir o cerrar
 * su lectura de uso.
 */
public record DeviceStatusTransition(DeviceSnapshot device, boolean wasActive) {
}
