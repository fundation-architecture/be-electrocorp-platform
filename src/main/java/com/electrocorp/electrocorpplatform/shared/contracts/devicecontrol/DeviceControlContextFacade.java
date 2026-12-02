package com.electrocorp.electrocorpplatform.shared.contracts.devicecontrol;


import java.util.List;
import java.util.Optional;

public interface DeviceControlContextFacade {
    void ensureDeviceBelongsToUser(Long deviceId, Long userId);

    void updateDeviceRoom(Long deviceId, Long userId, String roomName);

    List<DeviceSnapshot> findDevicesByUserId(Long userId);

    Optional<DeviceSnapshot> findDeviceOfUser(Long deviceId, Long userId);

    List<DeviceSnapshot> findActiveDevices();
}
