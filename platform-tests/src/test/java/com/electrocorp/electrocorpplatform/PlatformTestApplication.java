package com.electrocorp.electrocorpplatform;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurationExcludeFilter;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.context.TypeExcludeFilter;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Aplicacion de prueba que reune los contextos de todos los servicios en un mismo proceso.
 * Excluye las clases de arranque de cada servicio (paquetes *service) para que cada contrato
 * se resuelva con su implementacion local y los flujos entre servicios se prueben de punta a punta.
 */
@EnableScheduling
@SpringBootConfiguration
@EnableAutoConfiguration
@ComponentScan(
        basePackages = "com.electrocorp.electrocorpplatform",
        excludeFilters = {
                @ComponentScan.Filter(type = FilterType.CUSTOM, classes = TypeExcludeFilter.class),
                @ComponentScan.Filter(type = FilterType.CUSTOM, classes = AutoConfigurationExcludeFilter.class),
                @ComponentScan.Filter(
                        type = FilterType.REGEX,
                        pattern = "com\\.electrocorp\\.electrocorpplatform\\.[a-z]+service\\..*"
                )
        }
)
public class PlatformTestApplication {
}
