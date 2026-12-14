package com.evroute.routing.domain.model.valueobject;

import com.evroute.routing.common.error.DomainException;

import java.time.Duration;

public record RoutingGraphConfig(
        double snapMaxDistanceMeters,
        double bboxInitialBufferDegrees,
        double bboxFallbackBufferDegrees,
        Duration availabilityFreshnessTtl
) {

    private static final Duration DEFAULT_FRESHNESS_TTL = Duration.ofMinutes(15);

    public RoutingGraphConfig(
            double snapMaxDistanceMeters,
            double bboxInitialBufferDegrees,
            double bboxFallbackBufferDegrees
    ) {
        this(snapMaxDistanceMeters, bboxInitialBufferDegrees, bboxFallbackBufferDegrees, DEFAULT_FRESHNESS_TTL);
    }

    public RoutingGraphConfig {
        if (!Double.isFinite(snapMaxDistanceMeters) || snapMaxDistanceMeters <= 0) {
            throw DomainException.invalidField("snapMaxDistanceMeters", "phải lớn hơn 0");
        }
        if (!Double.isFinite(bboxInitialBufferDegrees) || bboxInitialBufferDegrees <= 0) {
            throw DomainException.invalidField("bboxInitialBufferDegrees", "phải lớn hơn 0");
        }
        if (!Double.isFinite(bboxFallbackBufferDegrees) || bboxFallbackBufferDegrees <= bboxInitialBufferDegrees) {
            throw DomainException.invalidField(
                    "bboxFallbackBufferDegrees",
                    "phải lớn hơn bboxInitialBufferDegrees"
            );
        }
        if (availabilityFreshnessTtl == null || availabilityFreshnessTtl.isNegative()
                || availabilityFreshnessTtl.isZero()) {
            availabilityFreshnessTtl = DEFAULT_FRESHNESS_TTL;
        }
    }
}
