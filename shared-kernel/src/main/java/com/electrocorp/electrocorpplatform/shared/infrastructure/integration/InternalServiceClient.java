package com.electrocorp.electrocorpplatform.shared.infrastructure.integration;

import com.electrocorp.electrocorpplatform.shared.domain.exceptions.BusinessRuleException;
import com.electrocorp.electrocorpplatform.shared.domain.exceptions.ConflictException;
import com.electrocorp.electrocorpplatform.shared.domain.exceptions.ResourceNotFoundException;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Cliente HTTP para la API interna (/internal/v1/**) de otro servicio. Traduce las respuestas de error a
 * las mismas excepciones que lanzaba el monolito, de modo que el codigo que usa un contrato se comporta
 * igual si la implementacion es local o remota:
 * 400 -> IllegalArgumentException, 422 -> BusinessRuleException, 404 -> ResourceNotFoundException, 401/403 -> AccessDeniedException,
 * 409 -> ConflictException y 5xx o sin conexion -> IllegalStateException.
 */
public class InternalServiceClient {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final String serviceName;
    private final RestClient restClient;

    public InternalServiceClient(RestClient.Builder builder, String serviceName, String baseUrl, Duration timeout) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(timeout);
        requestFactory.setReadTimeout(timeout);
        this.serviceName = serviceName;
        this.restClient = builder.clone()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    public <T> T get(String uri, Class<T> type, Object... variables) {
        return call(() -> restClient.get().uri(uri, variables)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::raise)
                .body(type));
    }

    public <T> T get(String uri, ParameterizedTypeReference<T> type, Object... variables) {
        return call(() -> restClient.get().uri(uri, variables)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::raise)
                .body(type));
    }

    /** GET que devuelve vacio cuando el recurso no existe (404). */
    public <T> Optional<T> find(String uri, Class<T> type, Object... variables) {
        try {
            return Optional.ofNullable(get(uri, type, variables));
        } catch (ResourceNotFoundException exception) {
            return Optional.empty();
        }
    }

    public void post(String uri, Object body, Object... variables) {
        call(() -> restClient.post().uri(uri, variables)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::raise)
                .toBodilessEntity());
    }

    public void put(String uri, Object body, Object... variables) {
        call(() -> restClient.put().uri(uri, variables)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::raise)
                .toBodilessEntity());
    }

    private <T> T call(Supplier<T> request) {
        try {
            return request.get();
        } catch (ResourceAccessException exception) {
            throw new IllegalStateException(serviceName + " is not reachable: " + exception.getMessage(), exception);
        }
    }

    private void raise(org.springframework.http.HttpRequest request, ClientHttpResponse response) throws IOException {
        int status = response.getStatusCode().value();
        String message = errorMessage(response);
        switch (status) {
            case 400 -> throw new IllegalArgumentException(message);
            case 422 -> throw new BusinessRuleException(message);
            case 401, 403 -> throw new AccessDeniedException(message);
            case 404 -> throw new ResourceNotFoundException(message);
            case 409 -> throw new ConflictException(message);
            default -> throw new IllegalStateException(serviceName + " answered " + status + ": " + message);
        }
    }

    private String errorMessage(ClientHttpResponse response) throws IOException {
        String body = new String(response.getBody().readAllBytes(), StandardCharsets.UTF_8);
        try {
            JsonNode node = JSON.readTree(body);
            if (node != null && node.hasNonNull("message")) {
                return node.get("message").asString();
            }
        } catch (RuntimeException ignored) {
            // cuerpo que no es JSON: se devuelve tal cual
        }
        return body.isBlank() ? "Error from " + serviceName : body;
    }
}
