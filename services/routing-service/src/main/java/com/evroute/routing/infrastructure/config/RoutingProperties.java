package com.evroute.routing.infrastructure.config;

import com.evroute.routing.common.constants.RoutingDefaults;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.List;

@ConfigurationProperties(prefix = "evroute.routing")
public record RoutingProperties(
        Duration availabilityFreshnessTtl,
        double snapMaxDistanceMeters,
        double bboxInitialBufferDegrees,
        double bboxFallbackBufferDegrees,
        int defaultMaxCandidates,
        CorsProperties cors,
        KafkaTopicsProperties kafka
) {

    public RoutingProperties {
        if (availabilityFreshnessTtl == null || availabilityFreshnessTtl.isNegative()
                || availabilityFreshnessTtl.isZero()) {
            availabilityFreshnessTtl = Duration.ofMinutes(15);
        }
        if (!Double.isFinite(snapMaxDistanceMeters) || snapMaxDistanceMeters <= 0) {
            snapMaxDistanceMeters = RoutingDefaults.DEFAULT_SNAP_MAX_DISTANCE_METERS;
        }
        if (!Double.isFinite(bboxInitialBufferDegrees) || bboxInitialBufferDegrees <= 0) {
            bboxInitialBufferDegrees = RoutingDefaults.DEFAULT_BBOX_INITIAL_BUFFER_DEGREES;
        }
        if (!Double.isFinite(bboxFallbackBufferDegrees) || bboxFallbackBufferDegrees <= bboxInitialBufferDegrees) {
            bboxFallbackBufferDegrees = RoutingDefaults.DEFAULT_BBOX_FALLBACK_BUFFER_DEGREES;
        }
        if (defaultMaxCandidates <= 0) {
            defaultMaxCandidates = RoutingDefaults.DEFAULT_MAX_CANDIDATES;
        }
        cors = cors == null ? new CorsProperties(List.of()) : cors;
        kafka = kafka == null
                ? new KafkaTopicsProperties(
                        "evroute.charging.station-profile.v1",
                        "evroute.charging.station-availability.v1"
                )
                : kafka;
    }

    public record CorsProperties(List<String> allowedOrigins) {

        public CorsProperties {
            allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
        }
    }

    public record KafkaTopicsProperties(String stationProfileTopic, String stationAvailabilityTopic) {

        public KafkaTopicsProperties {
            stationProfileTopic = (stationProfileTopic == null || stationProfileTopic.isBlank())
                    ? "evroute.charging.station-profile.v1"
                    : stationProfileTopic.trim();
            stationAvailabilityTopic = (stationAvailabilityTopic == null || stationAvailabilityTopic.isBlank())
                    ? "evroute.charging.station-availability.v1"
                    : stationAvailabilityTopic.trim();
        }
    }
}
