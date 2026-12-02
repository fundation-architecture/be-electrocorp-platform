package com.electrocorp.electrocorpplatform.energymonitoring.interfaces.rest.internal;

import com.electrocorp.electrocorpplatform.shared.contracts.devicecontrol.DeviceSnapshot;
import com.electrocorp.electrocorpplatform.shared.contracts.energymonitoring.DeviceStatusTransition;
import com.electrocorp.electrocorpplatform.shared.contracts.energymonitoring.EnergyMonitoringContextFacade;
import com.electrocorp.electrocorpplatform.shared.contracts.energymonitoring.EnergyReadingSnapshot;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

/**
 * API interna de Energy Monitoring para Device Control y Reporting. El API Gateway no enruta /internal/**.
 */
@Hidden
@RestController
@RequestMapping("/internal/v1/energy-monitoring")
@RequiredArgsConstructor
public class EnergyMonitoringInternalController {

    private final EnergyMonitoringContextFacade energyMonitoringContextFacade;

    @PostMapping("/status-transitions")
    public ResponseEntity<Void> recordStatusTransition(@RequestBody DeviceStatusTransition transition) {
        energyMonitoringContextFacade.recordStatusTransition(transition.device(), transition.wasActive());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/usage-closures")
    public ResponseEntity<Void> closeUsage(@RequestBody DeviceSnapshot device) {
        energyMonitoringContextFacade.closeUsage(device);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/users/{userId}/readings")
    public List<EnergyReadingSnapshot> readings(
            @PathVariable Long userId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to
    ) {
        return energyMonitoringContextFacade.findReadings(userId, from, to);
    }

    @GetMapping("/users/{userId}/readings/latest")
    public List<EnergyReadingSnapshot> latestReadings(@PathVariable Long userId) {
        return energyMonitoringContextFacade.findLatestReadings(userId);
    }
}
