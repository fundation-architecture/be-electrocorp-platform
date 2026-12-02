package com.electrocorp.electrocorpplatform.notifications.application.internal.facades;

import com.electrocorp.electrocorpplatform.notifications.application.commandservices.NotificationCommandService;
import com.electrocorp.electrocorpplatform.notifications.domain.model.aggregates.Alert;
import com.electrocorp.electrocorpplatform.notifications.domain.model.aggregates.NotificationPreference;
import com.electrocorp.electrocorpplatform.notifications.domain.model.commands.CreateAlertCommand;
import com.electrocorp.electrocorpplatform.notifications.domain.repositories.AlertRepository;
import com.electrocorp.electrocorpplatform.notifications.domain.repositories.AlertRuleProfileRepository;
import com.electrocorp.electrocorpplatform.notifications.domain.repositories.AlertRuleRepository;
import com.electrocorp.electrocorpplatform.notifications.domain.repositories.NotificationPreferenceRepository;
import com.electrocorp.electrocorpplatform.shared.contracts.notifications.AlertNotificationRequest;
import com.electrocorp.electrocorpplatform.shared.contracts.notifications.NotificationsOverview;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Sprint 4 (T-01): operaciones del contrato de Notifications que antes otros contextos resolvian
 * leyendo directamente los repositorios de Notifications.
 */
class NotificationsContextFacadeImplTest {

    private final AlertRepository alertRepository = mock(AlertRepository.class);
    private final AlertRuleRepository alertRuleRepository = mock(AlertRuleRepository.class);
    private final AlertRuleProfileRepository alertRuleProfileRepository = mock(AlertRuleProfileRepository.class);
    private final NotificationPreferenceRepository preferenceRepository = mock(NotificationPreferenceRepository.class);
    private final NotificationCommandService notificationCommandService = mock(NotificationCommandService.class);
    private final NotificationsContextFacadeImpl facade = new NotificationsContextFacadeImpl(
            alertRepository,
            alertRuleRepository,
            alertRuleProfileRepository,
            preferenceRepository,
            notificationCommandService
    );

    @Test
    void monthlyReportIsSentWhenTheUserHasNoPreferences() {
        when(preferenceRepository.findByUserId(5L)).thenReturn(Optional.empty());

        assertThat(facade.monthlyReportEmailEnabled(5L)).isTrue();
    }

    @Test
    void monthlyReportIsSkippedWhenTheUserDisabledIt() {
        NotificationPreference preference = new NotificationPreference();
        preference.setUserId(7L);
        preference.setMonthlyReportEnabled(false);
        when(preferenceRepository.findByUserId(7L)).thenReturn(Optional.of(preference));

        assertThat(facade.monthlyReportEmailEnabled(7L)).isFalse();
    }

    @Test
    void preferenceOfAnotherUserDoesNotBelongToTheCaller() {
        NotificationPreference preference = new NotificationPreference();
        preference.setUserId(8L);
        when(preferenceRepository.findById(3L)).thenReturn(Optional.of(preference));

        assertThat(facade.preferenceBelongsToUser(3L, 8L)).isTrue();
        assertThat(facade.preferenceBelongsToUser(3L, 9L)).isFalse();
    }

    @Test
    void overviewCountsUnreadAndCriticalAlertsAndRules() {
        Alert unreadCritical = new Alert();
        unreadCritical.setLevel("CRITICAL");
        unreadCritical.setReadStatus(false);
        Alert readInfo = new Alert();
        readInfo.setLevel("INFO");
        readInfo.setReadStatus(true);
        when(alertRepository.findByUserId(4L)).thenReturn(List.of(unreadCritical, readInfo));
        when(alertRuleRepository.findByUserId(4L)).thenReturn(List.of());

        NotificationsOverview overview = facade.getNotificationsOverview(4L);

        assertThat(overview).isEqualTo(new NotificationsOverview(2, 1, 1, 0));
    }

    @Test
    void createAlertTranslatesTheRequestIntoTheCommand() {
        facade.createAlert(new AlertNotificationRequest(
                42L, "Reporte mensual listo", "Mensaje", "INFO", "REPORT", "9", "Reporte mensual",
                "REPORT_SUMMARY", "REPORT:42", "evidencia", "explicacion", "accion", 45, null
        ));

        verify(notificationCommandService).handle(argThat((CreateAlertCommand command) ->
                command.userId().equals(42L)
                        && command.sourceType().equals("REPORT")
                        && command.threadKey().equals("REPORT:42")
        ));
    }
}
