package com.evroute.routing.domain.service.scoring;

import com.evroute.routing.domain.enums.RankingCriterion;
import com.evroute.routing.domain.model.projection.EvaluatedStationCandidate;

public class TravelTimeScoringCriterion implements StationScoringCriterion {

    @Override
    public RankingCriterion criterion() {
        return RankingCriterion.TRAVEL_TIME;
    }

    @Override
    public Double extractRawValue(EvaluatedStationCandidate candidate) {
        return candidate.route().durationSeconds();
    }

    @Override
    public boolean isHigherBetter() {
        return false;
    }
}
