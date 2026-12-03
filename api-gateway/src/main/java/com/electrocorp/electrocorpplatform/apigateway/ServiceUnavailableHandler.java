package com.electrocorp.electrocorpplatform.apigateway;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebExceptionHandler;
import reactor.core.publisher.Mono;

import java.net.ConnectException;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeoutException;

/**
 * Si el servicio de destino esta caido o no responde, el gateway contesta 503 (o 504 por tiempo de espera)
 * con un mensaje claro, en lugar de un 500 generico. Solo falla la funcion de ese servicio (QA-03).
 */
@Component
@Order(-2)
public class ServiceUnavailableHandler implements WebExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(ServiceUnavailableHandler.class);

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable error) {
        HttpStatus status = statusFor(error);
        if (status == null || exchange.getResponse().isCommitted()) {
            return Mono.error(error);
        }
        LOGGER.warn("{} {} -> {}: {}", exchange.getRequest().getMethod(), exchange.getRequest().getPath(), status.value(), error.getMessage());
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String message = status == HttpStatus.GATEWAY_TIMEOUT
                ? "The service did not answer in time. Try again in a moment."
                : "The service is temporarily unavailable. Other features keep working.";
        byte[] body = ("{\"code\":\"" + status.name() + "\",\"message\":\"" + message + "\"}").getBytes(StandardCharsets.UTF_8);
        return response.writeWith(Mono.just(response.bufferFactory().wrap(body)));
    }

    static HttpStatus statusFor(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof TimeoutException || cause.getClass().getSimpleName().contains("Timeout")) {
                return HttpStatus.GATEWAY_TIMEOUT;
            }
            if (cause instanceof ConnectException || cause instanceof UnknownHostException
                    || cause.getClass().getSimpleName().contains("ConnectException")) {
                return HttpStatus.SERVICE_UNAVAILABLE;
            }
        }
        return null;
    }
}
