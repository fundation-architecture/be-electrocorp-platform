package com.electrocorp.electrocorpplatform.reporting.application.services;

import com.electrocorp.electrocorpplatform.billing.domain.model.aggregates.Subscription;
import com.electrocorp.electrocorpplatform.billing.domain.model.SubscriptionStatus;
import com.electrocorp.electrocorpplatform.billing.domain.repositories.SubscriptionRepository;
import com.electrocorp.electrocorpplatform.devicecontrol.domain.model.aggregates.Device;
import com.electrocorp.electrocorpplatform.devicecontrol.domain.model.DeviceStatus;
import com.electrocorp.electrocorpplatform.devicecontrol.domain.model.aggregates.DeviceGroup;
import com.electrocorp.electrocorpplatform.devicecontrol.domain.model.aggregates.Routine;
import com.electrocorp.electrocorpplatform.devicecontrol.domain.repositories.DeviceGroupRepository;
import com.electrocorp.electrocorpplatform.devicecontrol.domain.repositories.DeviceRepository;
import com.electrocorp.electrocorpplatform.devicecontrol.domain.repositories.RoutineRepository;
import com.electrocorp.electrocorpplatform.shared.domain.valueobjects.UserPlatformSummary;
import com.electrocorp.electrocorpplatform.servicemanagement.domain.model.aggregates.MaintenanceTicket;
import com.electrocorp.electrocorpplatform.servicemanagement.domain.model.aggregates.SupportTicket;
import com.electrocorp.electrocorpplatform.servicemanagement.domain.repositories.MaintenanceTicketRepository;
import com.electrocorp.electrocorpplatform.servicemanagement.domain.repositories.SupportTicketRepository;
import com.electrocorp.electrocorpplatform.shared.contracts.energymonitoring.EnergyMonitoringContextFacade;
import com.electrocorp.electrocorpplatform.shared.contracts.energymonitoring.EnergyReadingSnapshot;
import com.electrocorp.electrocorpplatform.shared.contracts.notifications.NotificationsContextFacade;
import com.electrocorp.electrocorpplatform.shared.contracts.notifications.NotificationsOverview;
import com.electrocorp.electrocorpplatform.shared.domain.valueobjects.EnergyUsage;
import com.electrocorp.electrocorpplatform.shared.domain.valueobjects.UserId;
import com.electrocorp.electrocorpplatform.workplace.domain.model.aggregates.DeviceAssignment;
import com.electrocorp.electrocorpplatform.workplace.domain.model.aggregates.Location;
import com.electrocorp.electrocorpplatform.workplace.domain.model.aggregates.Room;
import com.electrocorp.electrocorpplatform.workplace.domain.repositories.DeviceAssignmentRepository;
import com.electrocorp.electrocorpplatform.workplace.domain.repositories.LocationRepository;
import com.electrocorp.electrocorpplatform.workplace.domain.repositories.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PlatformInsightApplicationService {

    private final SubscriptionRepository subscriptionRepository;

    private final DeviceRepository deviceRepository;
    private final RoutineRepository routineRepository;
    private final DeviceGroupRepository deviceGroupRepository;

    private final EnergyMonitoringContextFacade energyMonitoringContextFacade;

    private final LocationRepository locationRepository;
    private final RoomRepository roomRepository;
    private final DeviceAssignmentRepository deviceAssignmentRepository;

    private final NotificationsContextFacade notificationsContextFacade;

    private final SupportTicketRepository supportTicketRepository;
    private final MaintenanceTicketRepository maintenanceTicketRepository;

    @Transactional(readOnly = true)
    public UserPlatformSummary getPlatformSummary(Long userId) {
        UserId validUserId = UserId.of(userId);

        List<Device> devices = deviceRepository.findByUserId(userId);
        List<Routine> routines = routineRepository.findByUserId(userId);
        List<DeviceGroup> groups = deviceGroupRepository.findByUserId(userId);

        List<EnergyReadingSnapshot> readings = energyMonitoringContextFacade.findLatestReadings(userId);

        List<Location> locations = locationRepository.findByUserId(userId);
        List<Room> rooms = findRoomsFromLocations(locations);
        List<DeviceAssignment> assignments = findAssignmentsFromLocations(locations);

        NotificationsOverview notifications = notificationsContextFacade.getNotificationsOverview(userId);

        List<SupportTicket> supportTickets = supportTicketRepository.findByUserId(userId);
        List<MaintenanceTicket> maintenanceTickets = maintenanceTicketRepository.findByUserId(userId);

        return UserPlatformSummary.assemble(
                validUserId,
                buildBillingSnapshot(userId),
                buildDeviceSnapshot(devices, routines, groups),
                buildWorkplaceSnapshot(devices, locations, rooms, assignments),
                buildEnergySnapshot(readings),
                buildNotificationSnapshot(notifications),
                buildServiceSnapshot(supportTickets, maintenanceTickets)
        );
    }

    private UserPlatformSummary.BillingSnapshot buildBillingSnapshot(Long userId) {
        Optional<Subscription> activeSubscription = subscriptionRepository
                .findFirstByUserIdAndStatus(userId, SubscriptionStatus.ACTIVE);

        if (activeSubscription.isEmpty()) {
            return new UserPlatformSummary.BillingSnapshot(
                    false,
                    null,
                    "No active plan",
                    0,
                    0,
                    0,
                    false
            );
        }

        Subscription subscription = activeSubscription.get();

        return new UserPlatformSummary.BillingSnapshot(
                subscription.isActive(),
                subscription.getPlan().getCode(),
                subscription.getPlan().getName(),
                subscription.getPlan().getMaxDevices(),
                subscription.getPlan().getMaxRoutines(),
                subscription.getPlan().getMaxAlerts(),
                subscription.getPlan().getReportExportEnabled()
        );
    }

    private UserPlatformSummary.DeviceSnapshot buildDeviceSnapshot(
            List<Device> devices,
            List<Routine> routines,
            List<DeviceGroup> groups
    ) {
        int onlineDevices = (int) devices.stream()
                .filter(device -> device.getStatus() == DeviceStatus.ON)
                .count();

        int offlineDevices = Math.max(devices.size() - onlineDevices, 0);

        return new UserPlatformSummary.DeviceSnapshot(
                devices.size(),
                onlineDevices,
                offlineDevices,
                routines.size(),
                groups.size()
        );
    }

    private UserPlatformSummary.WorkplaceSnapshot buildWorkplaceSnapshot(
            List<Device> devices,
            List<Location> locations,
            List<Room> rooms,
            List<DeviceAssignment> assignments
    ) {
        Set<Long> assignedDeviceIds = assignments.stream()
                .map(DeviceAssignment::getDeviceId)
                .collect(Collectors.toSet());

        int unassignedDevices = (int) devices.stream()
                .filter(device -> !assignedDeviceIds.contains(device.getId()))
                .count();

        return new UserPlatformSummary.WorkplaceSnapshot(
                locations.size(),
                rooms.size(),
                assignments.size(),
                unassignedDevices
        );
    }

    private UserPlatformSummary.EnergySnapshot buildEnergySnapshot(List<EnergyReadingSnapshot> readings) {
        if (readings.isEmpty()) {
            return new UserPlatformSummary.EnergySnapshot(
                    EnergyUsage.zero(),
                    EnergyUsage.zero(),
                    EnergyUsage.zero(),
                    "LOW",
                    null,
                    null
            );
        }

        BigDecimal totalWatts = readings.stream()
                .map(EnergyReadingSnapshot::watts)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal averageWatts = totalWatts.divide(
                BigDecimal.valueOf(readings.size()),
                2,
                RoundingMode.HALF_UP
        );

        EnergyReadingSnapshot highestReading = readings.stream()
                .max(Comparator.comparing(EnergyReadingSnapshot::watts))
                .orElse(null);

        BigDecimal highestWatts = highestReading == null
                ? BigDecimal.ZERO
                : highestReading.watts();

        EnergyUsage totalUsage = EnergyUsage.of(totalWatts);

        return new UserPlatformSummary.EnergySnapshot(
                totalUsage,
                EnergyUsage.of(averageWatts),
                EnergyUsage.of(highestWatts),
                totalUsage.classify(),
                highestReading == null ? null : highestReading.deviceId(),
                highestReading == null ? null : highestReading.deviceName()
        );
    }

    private UserPlatformSummary.NotificationSnapshot buildNotificationSnapshot(NotificationsOverview notifications) {
        return new UserPlatformSummary.NotificationSnapshot(
                notifications.totalAlerts(),
                notifications.unreadAlerts(),
                notifications.criticalAlerts(),
                notifications.alertRules()
        );
    }

    private UserPlatformSummary.ServiceSnapshot buildServiceSnapshot(
            List<SupportTicket> supportTickets,
            List<MaintenanceTicket> maintenanceTickets
    ) {
        int openSupportTickets = (int) supportTickets.stream()
                .filter(ticket -> !"CLOSED".equalsIgnoreCase(ticket.getStatus())
                        && !"COMPLETED".equalsIgnoreCase(ticket.getStatus())
                        && !"CANCELED".equalsIgnoreCase(ticket.getStatus()))
                .count();

        int openMaintenanceTickets = (int) maintenanceTickets.stream()
                .filter(ticket -> !"COMPLETED".equalsIgnoreCase(ticket.getStatus())
                        && !"CANCELED".equalsIgnoreCase(ticket.getStatus()))
                .count();

        int scheduledMaintenances = (int) maintenanceTickets.stream()
                .filter(ticket -> "SCHEDULED".equalsIgnoreCase(ticket.getStatus()))
                .count();

        return new UserPlatformSummary.ServiceSnapshot(
                supportTickets.size(),
                maintenanceTickets.size(),
                openSupportTickets + openMaintenanceTickets,
                scheduledMaintenances
        );
    }

    private List<Room> findRoomsFromLocations(List<Location> locations) {
        return locations.stream()
                .flatMap(location -> roomRepository.findByLocationId(location.getId()).stream())
                .toList();
    }

    private List<DeviceAssignment> findAssignmentsFromLocations(List<Location> locations) {
        return locations.stream()
                .flatMap(location -> deviceAssignmentRepository.findByLocationId(location.getId()).stream())
                .toList();
    }
}