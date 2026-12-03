package com.electrocorp.electrocorpplatform.shared.contracts.notifications;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Contrato de Notifications para otros servicios. Evita que, por ejemplo, Energy Monitoring o Reporting
 * dependan de Alert, AlertRule o de sus repositorios.
 */
public interface NotificationsContextFacade {

    ActiveAlertsOverview getActiveAlertsOverview(Long userId);

    /**
     * Limite de consumo en watts que el usuario configuro para el dispositivo (US-19): la menor
     * regla activa de metrica WATTS y condicion "mayor que" que aplica al dispositivo.
     */
    Optional<BigDecimal> findConsumptionLimitWatts(Long userId, Long deviceId);

    NotificationsOverview getNotificationsOverview(Long userId);

    boolean ruleProfileBelongsToUser(Long ruleProfileId, Long userId);

    boolean preferenceBelongsToUser(Long preferenceId, Long userId);

    /** Indica si el usuario recibe el reporte mensual por correo (true si no configuro preferencias). */
    boolean monthlyReportEmailEnabled(Long userId);

    void createAlert(AlertNotificationRequest request);
}
