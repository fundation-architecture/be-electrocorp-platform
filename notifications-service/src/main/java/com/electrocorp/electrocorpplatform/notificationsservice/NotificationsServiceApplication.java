package com.electrocorp.electrocorpplatform.notificationsservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

import java.util.TimeZone;

/**
 * notifications-service: reglas de alerta, centro de notificaciones y envio por correo.
 * Escanea el paquete raiz para registrar sus contextos y los componentes del shared kernel.
 */
@SpringBootApplication(scanBasePackages = "com.electrocorp.electrocorpplatform")
@EntityScan("com.electrocorp.electrocorpplatform")
@EnableJpaRepositories("com.electrocorp.electrocorpplatform")
public class NotificationsServiceApplication {

    public static void main(String[] args) {
        TimeZone.setDefault(TimeZone.getTimeZone("America/Lima"));
        SpringApplication.run(NotificationsServiceApplication.class, args);
    }
}
