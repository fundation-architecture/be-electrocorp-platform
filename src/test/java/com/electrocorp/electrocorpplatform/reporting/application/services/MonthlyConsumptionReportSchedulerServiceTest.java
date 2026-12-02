package com.electrocorp.electrocorpplatform.reporting.application.services;

import com.electrocorp.electrocorpplatform.reporting.application.commandservices.ReportingCommandService;
import com.electrocorp.electrocorpplatform.reporting.domain.model.aggregates.ConsumptionReport;
import com.electrocorp.electrocorpplatform.reporting.domain.model.commands.GenerateConsumptionReportCommand;
import com.electrocorp.electrocorpplatform.shared.contracts.iam.IamContextFacade;
import com.electrocorp.electrocorpplatform.shared.contracts.notifications.AlertNotificationRequest;
import com.electrocorp.electrocorpplatform.shared.contracts.notifications.NotificationsContextFacade;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MonthlyConsumptionReportSchedulerServiceTest {

    private final IamContextFacade iamContextFacade = mock(IamContextFacade.class);
    private final NotificationsContextFacade notificationsContextFacade = mock(NotificationsContextFacade.class);
    private final ReportingCommandService reportingCommandService = mock(ReportingCommandService.class);
    private final MonthlyConsumptionReportSchedulerService scheduler = new MonthlyConsumptionReportSchedulerService(
            iamContextFacade,
            notificationsContextFacade,
            reportingCommandService
    );

    @Test
    void generatesMonthlyReportAndNotificationForActiveUser() {
        LocalDate start = LocalDate.of(2026, 6, 1);
        LocalDate end = LocalDate.of(2026, 6, 30);
        ConsumptionReport report = new ConsumptionReport(
                42L,
                BigDecimal.valueOf(1200),
                BigDecimal.valueOf(120),
                BigDecimal.valueOf(320),
                start,
                end
        );

        when(iamContextFacade.findActiveUserIds()).thenReturn(List.of(42L));
        when(notificationsContextFacade.monthlyReportEmailEnabled(42L)).thenReturn(true);
        when(reportingCommandService.handle(argThat((GenerateConsumptionReportCommand command) ->
                command.userId().equals(42L)
                        && command.startDate().equals(start)
                        && command.endDate().equals(end)
        ))).thenReturn(report);

        scheduler.generateReportsForPeriod(start, end);

        verify(notificationsContextFacade).createAlert(argThat((AlertNotificationRequest request) ->
                request.userId().equals(42L)
                        && request.sourceType().equals("REPORT")
                        && request.eventType().equals("REPORT_SUMMARY")
                        && request.threadKey().equals("REPORT:42:2026-06-01:2026-06-30")
        ));
    }

    @Test
    void skipsUserWhenMonthlyReportPreferenceIsDisabled() {
        when(iamContextFacade.findActiveUserIds()).thenReturn(List.of(7L));
        when(notificationsContextFacade.monthlyReportEmailEnabled(7L)).thenReturn(false);

        scheduler.generateReportsForPeriod(LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30));

        verifyNoInteractions(reportingCommandService);
        verify(notificationsContextFacade, never()).createAlert(any());
    }
}
