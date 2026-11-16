package com.studyflow.AI.infra.observability;

import io.micrometer.observation.aop.ObservedAspect;
import io.micrometer.observation.ObservationRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ObservationConfig {

    @Bean
    public ObservedAspect observedAspect(
            ObservationRegistry observationRegistry
    ) {
        return new ObservedAspect(
                observationRegistry
        );
    }
}