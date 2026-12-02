package com.electrocorp.electrocorpplatform.shared.contracts.devicecontrol;

import java.math.BigDecimal;

/**
 * Vista de solo lectura de un dispositivo que Device Control expone a otros servicios
 * mediante {@link DeviceControlContextFacade}. Evita que otros contextos dependan del agregado Device.
 */
public record DeviceSnapshot(
        Long id,
        Long userId,
        String name,
        String room,
        String type,
        BigDecimal powerWatts,
        boolean active
) {
}
