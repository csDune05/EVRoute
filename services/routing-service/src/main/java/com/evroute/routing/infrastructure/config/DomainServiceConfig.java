package com.evroute.routing.infrastructure.config;

import com.evroute.routing.domain.model.valueobject.RoutingGraphConfig;
import com.evroute.routing.domain.service.RoutingBoundingBoxCalculator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DomainServiceConfig {

    @Bean
    public RoutingBoundingBoxCalculator routingBoundingBoxCalculator() {
        return new RoutingBoundingBoxCalculator();
    }

    @Bean
    public RoutingGraphConfig routingGraphConfig(RoutingProperties properties) {
        return new RoutingGraphConfig(
                properties.snapMaxDistanceMeters(),
                properties.bboxInitialBufferDegrees(),
                properties.bboxFallbackBufferDegrees()
        );
    }
}
