package com.evroute.charging.infrastructure.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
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
        @Valid CorsProperties cors,
        @Valid KafkaProperties kafka,
        @Valid OutboxProperties outbox
) {

    private static final String DEFAULT_PROFILE_TOPIC = "evroute.charging.station-profile.v1";
    private static final String DEFAULT_AVAILABILITY_TOPIC = "evroute.charging.station-availability.v1";
    private static final int DEFAULT_TOPIC_PARTITIONS = 6;
    private static final short DEFAULT_TOPIC_REPLICAS = 1;
    private static final long DEFAULT_AVAILABILITY_RETENTION_MS = 259_200_000L;

    public ChargingProperties {
        cors = cors == null ? new CorsProperties(List.of()) : cors;

        kafka = kafka == null
                ? new KafkaProperties(
                        DEFAULT_PROFILE_TOPIC,
                        DEFAULT_AVAILABILITY_TOPIC,
                        DEFAULT_TOPIC_PARTITIONS,
                        DEFAULT_TOPIC_REPLICAS,
                        DEFAULT_AVAILABILITY_RETENTION_MS
                )
                : kafka;

        outbox = outbox == null
                ? new OutboxProperties(true, 1000L, 100, 10, 2000L, 5000L)
                : outbox;
    }

    public record CorsProperties(List<String> allowedOrigins) {

        public CorsProperties {
            allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
        }
    }

    public record KafkaProperties(
            @NotBlank String stationProfileTopic,
            @NotBlank String stationAvailabilityTopic,
            @Min(1) int topicPartitions,
            @Min(1) short topicReplicas,
            @Min(60_000L) long availabilityRetentionMs
    ) {
    }

    public record OutboxProperties(
            boolean relayEnabled,
            @Min(100L) long pollIntervalMs,
            @Min(1) int batchSize,
            @Min(1) int maxRetries,
            @Min(100L) long initialBackoffMs,
            @Min(500L) long sendTimeoutMs
    ) {
    }
}
