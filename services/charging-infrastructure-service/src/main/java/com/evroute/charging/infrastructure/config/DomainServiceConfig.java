package com.evroute.charging.infrastructure.config;

import com.evroute.charging.domain.service.AvailabilityEvaluator;
import com.evroute.charging.domain.service.EffectivePriceResolver;
import com.evroute.charging.domain.service.OpeningHoursEvaluator;
import com.evroute.charging.domain.service.StationEventFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(ChargingProperties.class)
public class DomainServiceConfig {

    @Bean
    public OpeningHoursEvaluator openingHoursEvaluator() {
        return new OpeningHoursEvaluator();
    }

    @Bean
    public EffectivePriceResolver effectivePriceResolver() {
        return new EffectivePriceResolver();
    }

    @Bean
    public AvailabilityEvaluator availabilityEvaluator(ChargingProperties properties) {
        return new AvailabilityEvaluator(properties.availabilityFreshnessTtl());
    }

    @Bean
    public StationEventFactory stationEventFactory() {
        return new StationEventFactory();
    }
}
