package com.electrocorp.electrocorpplatform.coreservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.TimeZone;

/**
 * core-service: Device Control, Workplace, Reporting, Billing, Service Management y Marketing.
 * Escanea el paquete raiz para registrar sus contextos y los componentes del shared kernel.
 */
@EnableScheduling
@SpringBootApplication(scanBasePackages = "com.electrocorp.electrocorpplatform")
@EntityScan("com.electrocorp.electrocorpplatform")
@EnableJpaRepositories("com.electrocorp.electrocorpplatform")
public class CoreServiceApplication {

    public static void main(String[] args) {
        TimeZone.setDefault(TimeZone.getTimeZone("America/Lima"));
        SpringApplication.run(CoreServiceApplication.class, args);
    }
}
