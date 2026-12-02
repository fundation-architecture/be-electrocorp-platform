package com.electrocorp.electrocorpplatform.shared.infrastructure.integration;

import com.electrocorp.electrocorpplatform.shared.contracts.devicecontrol.DeviceControlContextFacade;
import com.electrocorp.electrocorpplatform.shared.contracts.devicecontrol.DeviceSnapshot;
import org.springframework.core.ParameterizedTypeReference;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Contrato de Device Control resuelto por HTTP contra core-service (/internal/v1/device-control).
 */
public class HttpDeviceControlContextFacade implements DeviceControlContextFacade {

    private static final ParameterizedTypeReference<List<DeviceSnapshot>> DEVICE_LIST = new ParameterizedTypeReference<>() {
    };

    private final InternalServiceClient client;

    public HttpDeviceControlContextFacade(InternalServiceClient client) {
        this.client = client;
    }

    @Override
    public void ensureDeviceBelongsToUser(Long deviceId, Long userId) {
        if (findDeviceOfUser(deviceId, userId).isEmpty()) {
            throw new IllegalArgumentException("Device not found.");
        }
    }

    @Override
    public void updateDeviceRoom(Long deviceId, Long userId, String roomName) {
        client.put("/internal/v1/device-control/users/{userId}/devices/{deviceId}/room",
                Map.of("roomName", roomName == null ? "" : roomName), userId, deviceId);
    }

    @Override
    public List<DeviceSnapshot> findDevicesByUserId(Long userId) {
        return orEmpty(client.get("/internal/v1/device-control/users/{userId}/devices", DEVICE_LIST, userId));
    }

    @Override
    public Optional<DeviceSnapshot> findDeviceOfUser(Long deviceId, Long userId) {
        if (deviceId == null || userId == null) {
            return Optional.empty();
        }
        return client.find("/internal/v1/device-control/users/{userId}/devices/{deviceId}",
                DeviceSnapshot.class, userId, deviceId);
    }

    @Override
    public List<DeviceSnapshot> findActiveDevices() {
        return orEmpty(client.get("/internal/v1/device-control/devices/active", DEVICE_LIST));
    }

    private static List<DeviceSnapshot> orEmpty(List<DeviceSnapshot> devices) {
        return devices == null ? List.of() : devices;
    }
}
