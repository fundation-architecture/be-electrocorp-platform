package com.electrocorp.electrocorpplatform.apigateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

/**
 * Filtro global del gateway:
 * 1. Rechaza con 404 cualquier ruta /internal/** (API entre servicios, solo dentro de la red de Docker).
 * 2. Exige un JWT valido (firma HS256 y vigencia) en /api/v1/**, salvo las rutas publicas.
 *    Cada servicio vuelve a validar el token y los permisos; el gateway corta antes las peticiones invalidas.
 * 3. Agrega X-User-Id con el usuario del token para trazabilidad en los logs de los servicios.
 */
@Component
public class JwtValidationFilter implements GlobalFilter, Ordered {

    static final String USER_ID_HEADER = "X-User-Id";

    private static final AntPathMatcher MATCHER = new AntPathMatcher();
    private static final List<String> PUBLIC_PATHS = List.of(
            "/api/v1/auth/sign-in",
            "/api/v1/auth/sign-up",
            "/api/v1/auth/recover-password",
            "/api/v1/auth/reset-password",
            "/api/v1/health",
            "/api/v1/marketing/**",
            "/api/v1/newsletter/**",
            "/api/v1/translations"
    );

    private final JwtTokenVerifier verifier;

    public JwtValidationFilter(@Value("${electrocorp.security.jwt.secret}") String secret) {
        this.verifier = new JwtTokenVerifier(secret);
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        if (path.startsWith("/internal")) {
            return reject(exchange.getResponse(), HttpStatus.NOT_FOUND, "NOT_FOUND", "Resource not found.");
        }
        if (!path.startsWith("/api/") || isPublic(path) || HttpMethod.OPTIONS.equals(exchange.getRequest().getMethod())) {
            return chain.filter(exchange.mutate()
                    .request(request -> request.headers(headers -> headers.remove(USER_ID_HEADER)))
                    .build());
        }
        Optional<Long> userId = bearerToken(exchange).flatMap(verifier::validateAndGetUserId);
        if (userId.isEmpty()) {
            return reject(exchange.getResponse(), HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "A valid access token is required.");
        }
        return chain.filter(exchange.mutate()
                .request(request -> request.headers(headers -> headers.set(USER_ID_HEADER, String.valueOf(userId.get()))))
                .build());
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    static boolean isPublic(String path) {
        return PUBLIC_PATHS.stream().anyMatch(pattern -> MATCHER.match(pattern, path));
    }

    private static Optional<String> bearerToken(ServerWebExchange exchange) {
        String header = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith("Bearer ")) {
            return Optional.empty();
        }
        return Optional.of(header.substring(7).trim());
    }

    private static Mono<Void> reject(ServerHttpResponse response, HttpStatus status, String code, String message) {
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        byte[] body = ("{\"code\":\"" + code + "\",\"message\":\"" + message + "\"}").getBytes(StandardCharsets.UTF_8);
        DataBuffer buffer = response.bufferFactory().wrap(body);
        return response.writeWith(Mono.just(buffer));
    }
}
