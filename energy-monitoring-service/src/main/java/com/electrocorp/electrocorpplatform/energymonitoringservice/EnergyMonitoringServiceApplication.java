package com.electrocorp.electrocorpplatform.energymonitoringservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.TimeZone;

/**
 * energy-monitoring-service: lecturas de consumo, resumen del panel (cache Redis, QA-02 y QA-03)
 * y deteccion de consumo elevado (US-20).
 */
@EnableScheduling
@SpringBootApplication(scanBasePackages = "com.electrocorp.electrocorpplatform")
@EntityScan("com.electrocorp.electrocorpplatform")
@EnableJpaRepositories("com.electrocorp.electrocorpplatform")
public class EnergyMonitoringServiceApplication {

    public static void main(String[] args) {
        TimeZone.setDefault(TimeZone.getTimeZone("America/Lima"));
        SpringApplication.run(EnergyMonitoringServiceApplication.class, args);
    }
}
