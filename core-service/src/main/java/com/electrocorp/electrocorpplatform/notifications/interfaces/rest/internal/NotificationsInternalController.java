package com.electrocorp.electrocorpplatform.notifications.interfaces.rest.internal;

import com.electrocorp.electrocorpplatform.shared.contracts.notifications.ActiveAlertsOverview;
import com.electrocorp.electrocorpplatform.shared.contracts.notifications.AlertNotificationRequest;
import com.electrocorp.electrocorpplatform.shared.contracts.notifications.NotificationsContextFacade;
import com.electrocorp.electrocorpplatform.shared.contracts.notifications.NotificationsOverview;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

/**
 * API interna de Notifications para Energy Monitoring, Device Control y Reporting.
 * El API Gateway no enruta /internal/**.
 */
@Hidden
@RestController
@RequestMapping("/internal/v1/notifications")
@RequiredArgsConstructor
public class NotificationsInternalController {

    private final NotificationsContextFacade notificationsContextFacade;

    @GetMapping("/users/{userId}/active-alerts-overview")
    public ActiveAlertsOverview activeAlertsOverview(@PathVariable Long userId) {
        return notificationsContextFacade.getActiveAlertsOverview(userId);
    }

    @GetMapping("/users/{userId}/devices/{deviceId}/consumption-limit")
    public ResponseEntity<BigDecimal> consumptionLimit(@PathVariable Long userId, @PathVariable Long deviceId) {
        return notificationsContextFacade.findConsumptionLimitWatts(userId, deviceId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/users/{userId}/overview")
    public NotificationsOverview overview(@PathVariable Long userId) {
        return notificationsContextFacade.getNotificationsOverview(userId);
    }

    @GetMapping("/users/{userId}/rule-profiles/{ruleProfileId}/ownership")
    public boolean ruleProfileBelongsToUser(@PathVariable Long userId, @PathVariable Long ruleProfileId) {
        return notificationsContextFacade.ruleProfileBelongsToUser(ruleProfileId, userId);
    }

    @GetMapping("/users/{userId}/preferences/{preferenceId}/ownership")
    public boolean preferenceBelongsToUser(@PathVariable Long userId, @PathVariable Long preferenceId) {
        return notificationsContextFacade.preferenceBelongsToUser(preferenceId, userId);
    }

    @GetMapping("/users/{userId}/monthly-report-email")
    public boolean monthlyReportEmailEnabled(@PathVariable Long userId) {
        return notificationsContextFacade.monthlyReportEmailEnabled(userId);
    }

    @PostMapping("/alerts")
    public ResponseEntity<Void> createAlert(@RequestBody AlertNotificationRequest request) {
        notificationsContextFacade.createAlert(request);
        return ResponseEntity.noContent().build();
    }
}
