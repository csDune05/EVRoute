package com.evroute.routing.domain.model.entity;

import com.evroute.routing.domain.model.projection.EvaluatedStationCandidate;
import com.evroute.routing.domain.model.valueobject.CriterionScore;

import java.util.List;
import java.util.Objects;

public record PlannedChargingStop(
        int stopOrder,
        EvaluatedStationCandidate station,
        double arrivalSocPercent,
        double targetSocPercent,
        double energyAddedKwh,
        double estimatedChargePowerKw,
        double estimatedChargingSeconds,
        double detourDistanceMeters,
        List<CriterionScore> scoreBreakdown
) {

    public PlannedChargingStop {
        Objects.requireNonNull(station, "station must not be null");
        scoreBreakdown = scoreBreakdown == null ? List.of() : List.copyOf(scoreBreakdown);
    }
}
