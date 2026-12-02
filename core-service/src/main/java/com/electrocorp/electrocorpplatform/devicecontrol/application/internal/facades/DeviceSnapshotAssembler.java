package com.electrocorp.electrocorpplatform.devicecontrol.application.internal.facades;

import com.electrocorp.electrocorpplatform.devicecontrol.domain.model.DeviceStatus;
import com.electrocorp.electrocorpplatform.devicecontrol.domain.model.aggregates.Device;
import com.electrocorp.electrocorpplatform.shared.contracts.devicecontrol.DeviceSnapshot;

/**
 * Convierte el agregado Device en el contrato DeviceSnapshot que Device Control publica a otros servicios.
 */
public final class DeviceSnapshotAssembler {

    private DeviceSnapshotAssembler() {
    }

    public static DeviceSnapshot from(Device device) {
        return new DeviceSnapshot(
                device.getId(),
                device.getUserId(),
                device.getName(),
                device.getRoom(),
                device.getType(),
                device.getPowerWatts(),
                device.getStatus() == DeviceStatus.ON
        );
    }
}
