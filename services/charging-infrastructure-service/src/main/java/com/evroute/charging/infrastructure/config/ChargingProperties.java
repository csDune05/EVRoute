package com.evroute.charging.infrastructure.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.List;

@Validated
@ConfigurationProperties(prefix = "evroute.charging")
public record ChargingProperties(
        @NotNull Duration availabilityFreshnessTtl,
        @Min(1) int defaultPageSize,
        @Min(1) int maxPageSize,
        @Min(1) int maxMapPins,
        @Min(100) int defaultNearbyRadiusMeters,
        @Min(1) int minNearbyRadiusMeters,
        @Min(100) int maxNearbyRadiusMeters,
        @Min(100) int defaultCellSizeMeters,
        @Min(1) int minCellSizeMeters,
        @Min(100) int maxCellSizeMeters,
        @Valid CorsProperties cors
) {

    public ChargingProperties {
        cors = cors == null ? new CorsProperties(List.of()) : cors;
    }

    public record CorsProperties(List<String> allowedOrigins) {

        public CorsProperties {
            allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
        }
    }
}
