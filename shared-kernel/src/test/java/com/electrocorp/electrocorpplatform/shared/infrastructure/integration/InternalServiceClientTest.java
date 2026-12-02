package com.electrocorp.electrocorpplatform.shared.infrastructure.integration;

import com.electrocorp.electrocorpplatform.shared.domain.exceptions.BusinessRuleException;
import com.electrocorp.electrocorpplatform.shared.domain.exceptions.ConflictException;
import com.electrocorp.electrocorpplatform.shared.domain.exceptions.ResourceNotFoundException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.time.Duration;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Un error de otro servicio debe llegar al caso de uso como la misma excepcion que lanzaba el monolito,
 * para que GlobalExceptionHandler responda al cliente con el mismo codigo HTTP.
 */
class InternalServiceClientTest {

    private StubServiceServer server;

    @AfterEach
    void stop() {
        if (server != null) {
            server.close();
        }
    }

    static Stream<Arguments> errorMapping() {
        return Stream.of(
                Arguments.of(400, IllegalArgumentException.class),
                Arguments.of(422, BusinessRuleException.class),
                Arguments.of(403, AccessDeniedException.class),
                Arguments.of(404, ResourceNotFoundException.class),
                Arguments.of(409, ConflictException.class),
                Arguments.of(500, IllegalStateException.class)
        );
    }

    @ParameterizedTest(name = "HTTP {0} -> {1}")
    @MethodSource("errorMapping")
    void translatesRemoteErrorsToMonolithExceptions(int status, Class<? extends Throwable> expected) throws IOException {
        // Arrange
        server = new StubServiceServer().on("GET /internal/v1/thing", status, "{\"message\":\"Device not found.\"}");

        // Act and Assert
        assertThatThrownBy(() -> server.client().get("/internal/v1/thing", String.class))
                .isInstanceOf(expected)
                .hasMessageContaining("Device not found.");
    }

    @Test
    void findReturnsEmptyWhenResourceDoesNotExist() throws IOException {
        // Arrange
        server = new StubServiceServer().on("GET /internal/v1/thing", 404, "{\"message\":\"missing\"}");

        // Act and Assert
        assertThat(server.client().find("/internal/v1/thing", String.class)).isEmpty();
    }

    @Test
    void unreachableServiceIsReportedAsIllegalState() {
        // Arrange
        InternalServiceClient client = new InternalServiceClient(RestClient.builder(), "iam-service",
                "http://127.0.0.1:1", Duration.ofMillis(300));

        // Act and Assert
        assertThatThrownBy(() -> client.get("/internal/v1/iam/users/1/access", String.class))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("iam-service is not reachable");
    }
}
