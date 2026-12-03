package com.electrocorp.electrocorpplatform.shared.infrastructure.integration;

import com.electrocorp.electrocorpplatform.shared.contracts.notifications.ActiveAlertsOverview;
import com.electrocorp.electrocorpplatform.shared.contracts.notifications.AlertNotificationRequest;
import com.electrocorp.electrocorpplatform.shared.contracts.notifications.NotificationsContextFacade;
import com.electrocorp.electrocorpplatform.shared.contracts.notifications.NotificationsOverview;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Contrato de Notifications resuelto por HTTP contra el servicio que aloja ese contexto
 * (/internal/v1/notifications).
 */
public class HttpNotificationsContextFacade implements NotificationsContextFacade {

    private final InternalServiceClient client;

    public HttpNotificationsContextFacade(InternalServiceClient client) {
        this.client = client;
    }

    @Override
    public ActiveAlertsOverview getActiveAlertsOverview(Long userId) {
        // Las alertas son un dato complementario del panel: si Notifications no responde, el resumen sigue (QA-03).
        ActiveAlertsOverview overview = ServiceFallback.orDefault("Active alerts overview",
                () -> client.get("/internal/v1/notifications/users/{userId}/active-alerts-overview",
                        ActiveAlertsOverview.class, userId),
                ActiveAlertsOverview.empty());
        return overview == null ? ActiveAlertsOverview.empty() : overview;
    }

    @Override
    public Optional<BigDecimal> findConsumptionLimitWatts(Long userId, Long deviceId) {
        // Sin respuesta de Notifications se usa el limite general de consumo elevado.
        return ServiceFallback.orDefault("Consumption limit",
                () -> client.find("/internal/v1/notifications/users/{userId}/devices/{deviceId}/consumption-limit",
                        BigDecimal.class, userId, deviceId),
                Optional.empty());
    }

    @Override
    public NotificationsOverview getNotificationsOverview(Long userId) {
        NotificationsOverview overview = ServiceFallback.orDefault("Notifications overview",
                () -> client.get("/internal/v1/notifications/users/{userId}/overview", NotificationsOverview.class, userId),
                NotificationsOverview.empty());
        return overview == null ? NotificationsOverview.empty() : overview;
    }

    @Override
    public boolean ruleProfileBelongsToUser(Long ruleProfileId, Long userId) {
        return Boolean.TRUE.equals(client.get("/internal/v1/notifications/users/{userId}/rule-profiles/{id}/ownership",
                Boolean.class, userId, ruleProfileId));
    }

    @Override
    public boolean preferenceBelongsToUser(Long preferenceId, Long userId) {
        return Boolean.TRUE.equals(client.get("/internal/v1/notifications/users/{userId}/preferences/{id}/ownership",
                Boolean.class, userId, preferenceId));
    }

    @Override
    public boolean monthlyReportEmailEnabled(Long userId) {
        return Boolean.TRUE.equals(client.get("/internal/v1/notifications/users/{userId}/monthly-report-email",
                Boolean.class, userId));
    }

    @Override
    public void createAlert(AlertNotificationRequest request) {
        client.post("/internal/v1/notifications/alerts", request);
    }
}
