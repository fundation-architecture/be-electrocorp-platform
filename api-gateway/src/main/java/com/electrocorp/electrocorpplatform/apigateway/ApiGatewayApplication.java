package com.electrocorp.electrocorpplatform.apigateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * api-gateway: unico contenedor publicado (puerto 8080). Enruta /api/v1/** al servicio dueno de cada
 * recurso, valida el JWT antes de reenviar y no expone la API interna (/internal/**) de los servicios.
 */
@SpringBootApplication
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
