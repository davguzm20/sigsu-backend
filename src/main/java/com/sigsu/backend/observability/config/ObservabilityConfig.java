package com.sigsu.backend.observability.config;

import io.micrometer.observation.ObservationRegistry;
import io.micrometer.observation.aop.ObservedAspect;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Habilita los métodos anotados con {@link io.micrometer.observation.annotation.Observed}
 * como observaciones de Micrometer. Cada observación produce un span y, si corresponde,
 * un timer con el mismo nombre.
 */
@Configuration(proxyBeanMethods = false)
public class ObservabilityConfig {

    @Bean
    @ConditionalOnMissingBean
    public ObservedAspect observedAspect(ObservationRegistry observationRegistry) {
        return new ObservedAspect(observationRegistry);
    }
}
