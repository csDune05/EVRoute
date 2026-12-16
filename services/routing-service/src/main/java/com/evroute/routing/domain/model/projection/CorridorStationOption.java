package com.evroute.routing.domain.model.projection;

import java.util.Objects;

public record CorridorStationOption(
        int rank,
        EvaluatedStationCandidate evaluatedCandidate,
        double distanceFromOriginMeters,
        double durationFromOriginSeconds,
        double distanceToDestinationMeters,
        double durationToDestinationSeconds,
        double detourDistanceMeters,
        double detourDurationSeconds
) {

    public CorridorStationOption {
        if (rank < 1) {
            throw new IllegalArgumentException("rank must be >= 1");
        }
        Objects.requireNonNull(evaluatedCandidate, "evaluatedCandidate must not be null");
    }
}
