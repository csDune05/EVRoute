package com.evroute.routing.domain.model.valueobject;

import com.evroute.routing.common.error.DomainException;

public record RoutingGraphConfig(
        double snapMaxDistanceMeters,
        double bboxInitialBufferDegrees,
        double bboxFallbackBufferDegrees
) {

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
    }
}
