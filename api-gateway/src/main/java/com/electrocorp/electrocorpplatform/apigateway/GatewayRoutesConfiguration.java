package com.electrocorp.electrocorpplatform.apigateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Tabla de enrutamiento. Cada servicio es dueno de un conjunto de recursos; core-service atiende el resto
 * de /api/v1/** (Device Control, Workplace, Reporting, Billing, Service Management y Marketing).
 * La documentacion OpenAPI de cada servicio se publica en /api-docs/{servicio} y se reune en
 * /swagger-ui.html (springdoc en el gateway).
 */
@Configuration
public class GatewayRoutesConfiguration {

    @Bean
    public RouteLocator electrocorpRoutes(
            RouteLocatorBuilder builder,
            @Value("${electrocorp.services.iam.url}") String iamUrl,
            @Value("${electrocorp.services.energy-monitoring.url}") String energyMonitoringUrl,
            @Value("${electrocorp.services.notifications.url}") String notificationsUrl,
            @Value("${electrocorp.services.core.url}") String coreUrl
    ) {
        return builder.routes()
                .route("iam-service", route -> route.order(0)
                        .path("/api/v1/auth/**", "/api/v1/users", "/api/v1/users/**", "/api/v1/access-profiles", "/api/v1/access-profiles/**")
                        .uri(iamUrl))
                .route("energy-monitoring-service", route -> route.order(0)
                        .path("/api/v1/energy-readings", "/api/v1/energy-readings/**")
                        .uri(energyMonitoringUrl))
                .route("notifications-service", route -> route.order(0)
                        .path("/api/v1/alerts", "/api/v1/alerts/**", "/api/v1/notifications/**")
                        .uri(notificationsUrl))
                .route("core-service", route -> route.order(10)
                        .path("/api/v1/**")
                        .uri(coreUrl))
                .route("iam-service-docs", route -> route.path("/api-docs/iam-service")
                        .filters(filter -> filter.setPath("/v3/api-docs"))
                        .uri(iamUrl))
                .route("energy-monitoring-service-docs", route -> route.path("/api-docs/energy-monitoring-service")
                        .filters(filter -> filter.setPath("/v3/api-docs"))
                        .uri(energyMonitoringUrl))
                .route("notifications-service-docs", route -> route.path("/api-docs/notifications-service")
                        .filters(filter -> filter.setPath("/v3/api-docs"))
                        .uri(notificationsUrl))
                .route("core-service-docs", route -> route.path("/api-docs/core-service")
                        .filters(filter -> filter.setPath("/v3/api-docs"))
                        .uri(coreUrl))
                .build();
    }
}
