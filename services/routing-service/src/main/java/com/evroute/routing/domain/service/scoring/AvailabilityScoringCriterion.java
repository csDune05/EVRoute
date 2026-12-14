package com.evroute.routing.domain.service.scoring;

import com.evroute.routing.domain.enums.RankingCriterion;
import com.evroute.routing.domain.model.projection.EvaluatedStationCandidate;

public class AvailabilityScoringCriterion implements StationScoringCriterion {

    @Override
    public RankingCriterion criterion() {
        return RankingCriterion.AVAILABILITY;
    }

    @Override
    public Double extractRawValue(EvaluatedStationCandidate candidate) {
        Integer capacity = candidate.effectiveAvailableCapacity();

        return capacity == null ? null : capacity.doubleValue();
    }

    @Override
    public boolean isHigherBetter() {
        return true;
    }
}
