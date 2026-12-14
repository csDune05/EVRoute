package com.evroute.routing.domain.service.scoring;

import com.evroute.routing.domain.enums.RankingCriterion;
import com.evroute.routing.domain.model.projection.EvaluatedStationCandidate;

public class DistanceScoringCriterion implements StationScoringCriterion {

    @Override
    public RankingCriterion criterion() {
        return RankingCriterion.DISTANCE;
    }

    @Override
    public Double extractRawValue(EvaluatedStationCandidate candidate) {
        return candidate.route().distanceMeters();
    }

    @Override
    public boolean isHigherBetter() {
        return false;
    }
}
