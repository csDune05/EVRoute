package com.evroute.routing.infrastructure.config;

import com.evroute.routing.domain.model.valueobject.RoutingGraphConfig;
import com.evroute.routing.domain.service.EnergyConsumptionEstimator;
import com.evroute.routing.domain.service.EvTripPlanner;
import com.evroute.routing.domain.service.MultiCriteriaStationScorer;
import com.evroute.routing.domain.service.RoutingBoundingBoxCalculator;
import com.evroute.routing.domain.service.StationReadModelEvaluator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DomainServiceConfig {

    @Bean
    public RoutingBoundingBoxCalculator routingBoundingBoxCalculator() {
        return new RoutingBoundingBoxCalculator();
    }

    @Bean
    public StationReadModelEvaluator stationReadModelEvaluator() {
        return new StationReadModelEvaluator();
    }

    @Bean
    public MultiCriteriaStationScorer multiCriteriaStationScorer() {
        return new MultiCriteriaStationScorer();
    }

    @Bean
    public EnergyConsumptionEstimator energyConsumptionEstimator() {
        return new EnergyConsumptionEstimator();
    }

    @Bean
    public EvTripPlanner evTripPlanner(
            EnergyConsumptionEstimator energyConsumptionEstimator,
            MultiCriteriaStationScorer multiCriteriaStationScorer
    ) {
        return new EvTripPlanner(energyConsumptionEstimator, multiCriteriaStationScorer);
    }

    @Bean
    public RoutingGraphConfig routingGraphConfig(RoutingProperties properties) {
        return new RoutingGraphConfig(
                properties.snapMaxDistanceMeters(),
                properties.bboxInitialBufferDegrees(),
                properties.bboxFallbackBufferDegrees(),
                properties.availabilityFreshnessTtl()
        );
    }
}
