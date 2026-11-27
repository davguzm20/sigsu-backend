package com.sigsu.backend.common.configs;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;
import java.time.ZoneOffset;

@Configuration
public class TimeConfig {

    private static final Logger LOGGER = LoggerFactory.getLogger(TimeConfig.class);

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public ApplicationRunner verificarZonaHoraria() {
        return args -> {
            ZoneId zona = ZoneId.systemDefault();
            if (!ZoneOffset.UTC.equals(zona)) {
                LOGGER.warn("La JVM está en la zona {} y los instantes se guardan en UTC con el reloj del sistema", zona);
            }
        };
    }
}
