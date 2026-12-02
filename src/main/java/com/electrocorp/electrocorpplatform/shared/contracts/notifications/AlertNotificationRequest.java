package com.electrocorp.electrocorpplatform.shared.contracts.notifications;

/**
 * Solicitud para que Notifications registre una alerta en nombre de otro servicio
 * (por ejemplo, el aviso de reporte mensual listo que genera Reporting).
 */
public record AlertNotificationRequest(
        Long userId,
        String title,
        String message,
        String level,
        String sourceType,
        String sourceId,
        String sourceLabel,
        String eventType,
        String threadKey,
        String evidence,
        String explanation,
        String recommendedAction,
        Integer severityScore,
        String expiresAt
) {
}
