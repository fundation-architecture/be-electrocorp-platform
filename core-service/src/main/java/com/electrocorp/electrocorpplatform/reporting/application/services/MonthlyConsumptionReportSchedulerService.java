package com.electrocorp.electrocorpplatform.reporting.application.services;

import com.electrocorp.electrocorpplatform.reporting.application.commandservices.ReportingCommandService;
import com.electrocorp.electrocorpplatform.reporting.domain.model.aggregates.ConsumptionReport;
import com.electrocorp.electrocorpplatform.reporting.domain.model.commands.GenerateConsumptionReportCommand;
import com.electrocorp.electrocorpplatform.shared.contracts.iam.IamContextFacade;
import com.electrocorp.electrocorpplatform.shared.contracts.notifications.AlertNotificationRequest;
import com.electrocorp.electrocorpplatform.shared.contracts.notifications.NotificationsContextFacade;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class MonthlyConsumptionReportSchedulerService {

    private static final Logger LOGGER = LoggerFactory.getLogger(MonthlyConsumptionReportSchedulerService.class);

    private final IamContextFacade iamContextFacade;
    private final NotificationsContextFacade notificationsContextFacade;
    private final ReportingCommandService reportingCommandService;

    @Scheduled(cron = "${electrocorp.reporting.monthly-cron:0 15 8 1 * *}", zone = "America/Lima")
    public void generatePreviousMonthReports() {
        LocalDate currentMonthStart = LocalDate.now().withDayOfMonth(1);
        generateReportsForPeriod(currentMonthStart.minusMonths(1), currentMonthStart.minusDays(1));
    }

    void generateReportsForPeriod(LocalDate startDate, LocalDate endDate) {
        iamContextFacade.findActiveUserIds()
                .stream()
                .filter(notificationsContextFacade::monthlyReportEmailEnabled)
                .forEach(userId -> generateReportForUser(userId, startDate, endDate));
    }

    private void generateReportForUser(Long userId, LocalDate startDate, LocalDate endDate) {
        try {
            ConsumptionReport report = reportingCommandService.handle(
                    new GenerateConsumptionReportCommand(userId, startDate, endDate)
            );
            notifyMonthlyReportReady(userId, report, startDate, endDate);
        } catch (RuntimeException exception) {
            LOGGER.warn(
                    "Could not generate monthly consumption report for user {} between {} and {}.",
                    userId,
                    startDate,
                    endDate,
                    exception
            );
        }
    }

    private void notifyMonthlyReportReady(
            Long userId,
            ConsumptionReport report,
            LocalDate startDate,
            LocalDate endDate
    ) {
        String reportId = report.getId() == null
                ? "%s_%s".formatted(startDate, endDate)
                : report.getId().toString();

        notificationsContextFacade.createAlert(new AlertNotificationRequest(
                userId,
                "Reporte mensual listo",
                "Tu reporte mensual de consumo del %s al %s ya esta disponible.".formatted(startDate, endDate),
                "INFO",
                "REPORT",
                reportId,
                "Reporte mensual",
                "REPORT_SUMMARY",
                "REPORT:%s:%s:%s".formatted(userId, startDate, endDate),
                "Total W: %s. Promedio W: %s. Pico W: %s.".formatted(
                        report.getTotalWatts(),
                        report.getAverageWatts(),
                        report.getHighestWatts()
                ),
                "Generado automaticamente para el periodo mensual cerrado.",
                "Revisa el reporte desde la seccion de reportes y exportalo si tu plan lo permite.",
                45,
                LocalDateTime.now().plusDays(14).toString()
        ));
    }
}
