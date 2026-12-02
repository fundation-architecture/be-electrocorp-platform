package com.electrocorp.electrocorpplatform.shared.infrastructure.integration;

import com.electrocorp.electrocorpplatform.shared.contracts.core.CoreOwnershipFacade;
import com.electrocorp.electrocorpplatform.shared.contracts.devicecontrol.DeviceControlContextFacade;
import com.electrocorp.electrocorpplatform.shared.contracts.energymonitoring.EnergyMonitoringContextFacade;
import com.electrocorp.electrocorpplatform.shared.contracts.iam.IamContextFacade;
import com.electrocorp.electrocorpplatform.shared.contracts.notifications.NotificationsContextFacade;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/**
 * Registra los adaptadores HTTP de los contratos que el servicio no implementa localmente.
 * Si el contexto dueno del contrato esta en el mismo proceso (por ejemplo, IAM dentro de iam-service o
 * todos los contextos en platform-tests), su implementacion local tiene prioridad y el adaptador no se crea.
 * La URL de cada servicio se configura con electrocorp.services.&lt;servicio&gt;.url.
 */
@AutoConfiguration
public class RemoteContractsAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(IamContextFacade.class)
    @ConditionalOnProperty(name = "electrocorp.services.iam.url")
    public IamContextFacade httpIamContextFacade(
            RestClient.Builder builder,
            @Value("${electrocorp.services.iam.url}") String url,
            @Value("${electrocorp.services.timeout:3s}") Duration timeout,
            @Value("${electrocorp.services.iam.access-cache:10s}") Duration accessCacheTtl
    ) {
        return new HttpIamContextFacade(new InternalServiceClient(builder, "iam-service", url, timeout), accessCacheTtl);
    }

    @Bean
    @ConditionalOnMissingBean(DeviceControlContextFacade.class)
    @ConditionalOnProperty(name = "electrocorp.services.core.url")
    public DeviceControlContextFacade httpDeviceControlContextFacade(
            RestClient.Builder builder,
            @Value("${electrocorp.services.core.url}") String url,
            @Value("${electrocorp.services.timeout:3s}") Duration timeout
    ) {
        return new HttpDeviceControlContextFacade(new InternalServiceClient(builder, "core-service", url, timeout));
    }

    @Bean
    @ConditionalOnMissingBean(CoreOwnershipFacade.class)
    @ConditionalOnProperty(name = "electrocorp.services.core.url")
    public CoreOwnershipFacade httpCoreOwnershipFacade(
            RestClient.Builder builder,
            @Value("${electrocorp.services.core.url}") String url,
            @Value("${electrocorp.services.timeout:3s}") Duration timeout
    ) {
        return new HttpCoreOwnershipFacade(new InternalServiceClient(builder, "core-service", url, timeout));
    }

    @Bean
    @ConditionalOnMissingBean(EnergyMonitoringContextFacade.class)
    @ConditionalOnProperty(name = "electrocorp.services.energy-monitoring.url")
    public EnergyMonitoringContextFacade httpEnergyMonitoringContextFacade(
            RestClient.Builder builder,
            @Value("${electrocorp.services.energy-monitoring.url}") String url,
            @Value("${electrocorp.services.timeout:3s}") Duration timeout
    ) {
        return new HttpEnergyMonitoringContextFacade(
                new InternalServiceClient(builder, "energy-monitoring-service", url, timeout));
    }

    @Bean
    @ConditionalOnMissingBean(NotificationsContextFacade.class)
    @ConditionalOnProperty(name = "electrocorp.services.notifications.url")
    public NotificationsContextFacade httpNotificationsContextFacade(
            RestClient.Builder builder,
            @Value("${electrocorp.services.notifications.url}") String url,
            @Value("${electrocorp.services.timeout:3s}") Duration timeout
    ) {
        return new HttpNotificationsContextFacade(
                new InternalServiceClient(builder, "notifications-service", url, timeout));
    }
}
