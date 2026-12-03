package com.electrocorp.electrocorpplatform.iamservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

import java.util.TimeZone;

/**
 * iam-service: registro, inicio de sesion, perfiles de acceso y emision del JWT.
 * Escanea el paquete raiz para registrar sus contextos y los componentes del shared kernel.
 */
@SpringBootApplication(scanBasePackages = "com.electrocorp.electrocorpplatform")
@EntityScan("com.electrocorp.electrocorpplatform")
@EnableJpaRepositories("com.electrocorp.electrocorpplatform")
public class IamServiceApplication {

    public static void main(String[] args) {
        TimeZone.setDefault(TimeZone.getTimeZone("America/Lima"));
        SpringApplication.run(IamServiceApplication.class, args);
    }
}
