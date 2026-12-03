package com.electrocorp.electrocorpplatform.devicecontrol.interfaces.rest.internal;

import com.electrocorp.electrocorpplatform.shared.contracts.devicecontrol.DeviceControlContextFacade;
import com.electrocorp.electrocorpplatform.shared.contracts.devicecontrol.DeviceSnapshot;
import com.electrocorp.electrocorpplatform.shared.domain.exceptions.ResourceNotFoundException;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API interna de Device Control para Energy Monitoring y Notifications. El API Gateway no enruta /internal/**.
 */
@Hidden
@RestController
@RequestMapping("/internal/v1/device-control")
@RequiredArgsConstructor
public class DeviceControlInternalController {

    private final DeviceControlContextFacade deviceControlContextFacade;

    @GetMapping("/users/{userId}/devices")
    public List<DeviceSnapshot> devicesOfUser(@PathVariable Long userId) {
        return deviceControlContextFacade.findDevicesByUserId(userId);
    }

    @GetMapping("/users/{userId}/devices/{deviceId}")
    public DeviceSnapshot deviceOfUser(@PathVariable Long userId, @PathVariable Long deviceId) {
        return deviceControlContextFacade.findDeviceOfUser(deviceId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Device", deviceId));
    }

    @PutMapping("/users/{userId}/devices/{deviceId}/room")
    public ResponseEntity<Void> updateRoom(
            @PathVariable Long userId,
            @PathVariable Long deviceId,
            @RequestBody RoomChange change
    ) {
        deviceControlContextFacade.updateDeviceRoom(deviceId, userId, change.roomName());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/devices/active")
    public List<DeviceSnapshot> activeDevices() {
        return deviceControlContextFacade.findActiveDevices();
    }

    public record RoomChange(String roomName) {
    }
}
