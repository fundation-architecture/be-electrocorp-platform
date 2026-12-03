package com.electrocorp.electrocorpplatform.shared.contracts.notifications;

/**
 * Totales de alertas y reglas de un usuario, usados por el resumen de plataforma de Reporting.
 */
public record NotificationsOverview(
        int totalAlerts,
        int unreadAlerts,
        int criticalAlerts,
        int alertRules
) {
    public static NotificationsOverview empty() {
        return new NotificationsOverview(0, 0, 0, 0);
    }
}
