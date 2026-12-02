package com.electrocorp.electrocorpplatform.apigateway;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class JwtValidationFilterTest {

    private static final String SECRET = "test-secret-for-gateway";

    private final JwtValidationFilter filter = new JwtValidationFilter(SECRET);
    private final AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
    private final GatewayFilterChain chain = exchange -> {
        forwarded.set(exchange);
        return Mono.empty();
    };

    @Test
    void forwardsRequestWithValidTokenAndAddsUserId() throws Exception {
        // Arrange
        MockServerWebExchange exchange = exchange("/api/v1/devices", token(42L, Instant.now().plusSeconds(300)));

        // Act
        filter.filter(exchange, chain).block();

        // Assert
        assertThat(forwarded.get()).isNotNull();
        assertThat(forwarded.get().getRequest().getHeaders().getFirst(JwtValidationFilter.USER_ID_HEADER)).isEqualTo("42");
    }

    @Test
    void rejectsExpiredToken() throws Exception {
        // Arrange
        MockServerWebExchange exchange = exchange("/api/v1/devices", token(42L, Instant.now().minusSeconds(5)));

        // Act
        filter.filter(exchange, chain).block();

        // Assert
        assertThat(forwarded.get()).isNull();
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void rejectsTokenSignedWithAnotherKey() throws Exception {
        // Arrange
        String forged = new JwtTokenVerifier("other-key").sign("x.y");
        MockServerWebExchange exchange = exchange("/api/v1/devices", "x.y." + forged);

        // Act
        filter.filter(exchange, chain).block();

        // Assert
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void letsPublicRoutesThroughWithoutToken() {
        // Arrange
        MockServerWebExchange exchange = exchange("/api/v1/auth/sign-in", null);

        // Act
        filter.filter(exchange, chain).block();

        // Assert
        assertThat(forwarded.get()).isNotNull();
    }

    @Test
    void neverExposesInternalApi() throws Exception {
        // Arrange
        MockServerWebExchange exchange = exchange("/internal/v1/iam/users/1/access", token(1L, Instant.now().plusSeconds(300)));

        // Act
        filter.filter(exchange, chain).block();

        // Assert
        assertThat(forwarded.get()).isNull();
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    private static MockServerWebExchange exchange(String path, String token) {
        MockServerHttpRequest.BaseBuilder<?> request = MockServerHttpRequest.get(path);
        if (token != null) {
            request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        return MockServerWebExchange.from(request);
    }

    private static String token(Long userId, Instant expiresAt) throws Exception {
        Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
        String header = encoder.encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
        String payload = encoder.encodeToString(("{\"sub\":\"" + userId + "\",\"exp\":" + expiresAt.getEpochSecond() + "}")
                .getBytes(StandardCharsets.UTF_8));
        return header + "." + payload + "." + new JwtTokenVerifier(SECRET).sign(header + "." + payload);
    }
}
