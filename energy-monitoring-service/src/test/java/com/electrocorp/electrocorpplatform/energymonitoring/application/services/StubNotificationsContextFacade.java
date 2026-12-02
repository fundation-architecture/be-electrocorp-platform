package com.electrocorp.electrocorpplatform.energymonitoring.application.services;

import com.electrocorp.electrocorpplatform.shared.contracts.notifications.ActiveAlertsOverview;
import com.electrocorp.electrocorpplatform.shared.contracts.notifications.AlertNotificationRequest;
import com.electrocorp.electrocorpplatform.shared.contracts.notifications.NotificationsContextFacade;
import com.electrocorp.electrocorpplatform.shared.contracts.notifications.NotificationsOverview;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Doble de prueba del contrato de Notifications para las pruebas de Energy Monitoring:
 * sin alertas activas y, opcionalmente, con un limite de consumo por dispositivo.
 */
class StubNotificationsContextFacade implements NotificationsContextFacade {

    private final BigDecimal consumptionLimitWatts;

    StubNotificationsContextFacade() {
        this(null);
    }

    private StubNotificationsContextFacade(BigDecimal consumptionLimitWatts) {
        this.consumptionLimitWatts = consumptionLimitWatts;
    }

    static StubNotificationsContextFacade withConsumptionLimit(String watts) {
        return new StubNotificationsContextFacade(new BigDecimal(watts));
    }

    @Override
    public ActiveAlertsOverview getActiveAlertsOverview(Long userId) {
        return ActiveAlertsOverview.empty();
    }

    @Override
    public Optional<BigDecimal> findConsumptionLimitWatts(Long userId, Long deviceId) {
        return Optional.ofNullable(consumptionLimitWatts);
    }

    @Override
    public NotificationsOverview getNotificationsOverview(Long userId) {
        return NotificationsOverview.empty();
    }

    @Override
    public boolean ruleProfileBelongsToUser(Long ruleProfileId, Long userId) {
        return false;
    }

    @Override
    public boolean preferenceBelongsToUser(Long preferenceId, Long userId) {
        return false;
    }

    @Override
    public boolean monthlyReportEmailEnabled(Long userId) {
        return true;
    }

    @Override
    public void createAlert(AlertNotificationRequest request) {
    }
}
