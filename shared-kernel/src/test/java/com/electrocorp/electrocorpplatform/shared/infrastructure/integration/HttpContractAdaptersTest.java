package com.electrocorp.electrocorpplatform.shared.infrastructure.integration;

import com.electrocorp.electrocorpplatform.shared.contracts.devicecontrol.DeviceSnapshot;
import com.electrocorp.electrocorpplatform.shared.contracts.iam.AccessPermission;
import com.electrocorp.electrocorpplatform.shared.contracts.iam.UserAccessSnapshot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HttpContractAdaptersTest {

    private StubServiceServer server;

    @AfterEach
    void stop() {
        if (server != null) {
            server.close();
        }
    }

    @Test
    void iamAccessIsReadOnceAndThenServedFromTheShortLivedCache() throws IOException {
        // Arrange
        server = new StubServiceServer().on("GET /internal/v1/iam/users/7/access", 200,
                "{\"userId\":7,\"active\":true,\"accessProfile\":\"OWNER\",\"permissions\":[\"" + AccessPermission.values()[0] + "\"]}");
        HttpIamContextFacade facade = new HttpIamContextFacade(server.client(), Duration.ofSeconds(10));

        // Act
        Optional<UserAccessSnapshot> first = facade.findUserAccess(7L);
        Optional<UserAccessSnapshot> second = facade.findUserAccess(7L);

        // Assert
        assertThat(first).isPresent();
        assertThat(first.get().hasPermission(AccessPermission.values()[0])).isTrue();
        assertThat(second).isEqualTo(first);
        assertThat(server.requests).hasSize(1);
    }

    @Test
    void unknownUserHasNoAccess() throws IOException {
        // Arrange
        server = new StubServiceServer().on("GET /internal/v1/iam/users/9/access", 404, "{\"message\":\"User with id 9 was not found.\"}");
        HttpIamContextFacade facade = new HttpIamContextFacade(server.client(), Duration.ofSeconds(10));

        // Act and Assert
        assertThat(facade.findUserAccess(9L)).isEmpty();
    }

    @Test
    void deviceOfAnotherUserIsRejectedLikeInTheMonolith() throws IOException {
        // Arrange
        server = new StubServiceServer();
        HttpDeviceControlContextFacade facade = new HttpDeviceControlContextFacade(server.client());

        // Act and Assert
        assertThatThrownBy(() -> facade.ensureDeviceBelongsToUser(3L, 7L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Device not found.");
        assertThat(server.requests).containsExactly("GET /internal/v1/device-control/users/7/devices/3");
    }

    @Test
    void energyReadingsAreRequestedWithIsoDateRange() throws IOException {
        // Arrange
        server = new StubServiceServer().on("GET /internal/v1/energy-monitoring/users/7/readings", 200, "[]");
        HttpEnergyMonitoringContextFacade facade = new HttpEnergyMonitoringContextFacade(server.client());

        // Act
        facade.findReadings(7L, LocalDateTime.of(2026, 11, 1, 0, 0), LocalDateTime.of(2026, 11, 30, 23, 59));

        // Assert
        assertThat(server.requests).containsExactly(
                "GET /internal/v1/energy-monitoring/users/7/readings?from=2026-11-01T00%3A00&to=2026-11-30T23%3A59");
    }

    @Test
    void statusTransitionSendsTheDeviceSnapshot() throws IOException {
        // Arrange
        server = new StubServiceServer().on("POST /internal/v1/energy-monitoring/status-transitions", 204, "");
        HttpEnergyMonitoringContextFacade facade = new HttpEnergyMonitoringContextFacade(server.client());
        DeviceSnapshot device = new DeviceSnapshot(3L, 7L, "Terma", "Bano", "WATER_HEATER", new BigDecimal("2200"), true);

        // Act
        facade.recordStatusTransition(device, false);

        // Assert
        assertThat(server.bodies.get(0)).contains("\"wasActive\":false").contains("\"name\":\"Terma\"");
    }

    @Test
    void consumptionLimitIsEmptyWhenNoRuleExists() throws IOException {
        // Arrange
        server = new StubServiceServer();
        HttpNotificationsContextFacade facade = new HttpNotificationsContextFacade(server.client());

        // Act and Assert
        assertThat(facade.findConsumptionLimitWatts(7L, 3L)).isEmpty();
    }

    @Test
    void dashboardAlertsDegradeToEmptyWhenNotificationsIsDown() {
        // Arrange
        HttpNotificationsContextFacade facade = new HttpNotificationsContextFacade(new InternalServiceClient(
                org.springframework.web.client.RestClient.builder(), "notifications-service", "http://127.0.0.1:1", Duration.ofMillis(300)));

        // Act and Assert
        assertThat(facade.getActiveAlertsOverview(7L).activeAlerts()).isZero();
        assertThat(facade.findConsumptionLimitWatts(7L, 3L)).isEmpty();
    }

    @Test
    void alertSourceOfAnotherUserIsRejected() throws IOException {
        // Arrange
        server = new StubServiceServer().on("GET /internal/v1/core/ownership/users/7/sources/ROUTINE/4", 400,
                "{\"message\":\"Alert source routine was not found.\"}");
        HttpCoreOwnershipFacade facade = new HttpCoreOwnershipFacade(server.client());

        // Act and Assert
        assertThatThrownBy(() -> facade.ensureSourceBelongsToUser(7L, "routine", 4L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Alert source routine was not found.");
    }
}
