package com.evroute.routing.domain.service.scoring;

import com.evroute.routing.domain.enums.RankingCriterion;
import com.evroute.routing.domain.model.projection.EvaluatedStationCandidate;

public class PriceScoringCriterion implements StationScoringCriterion {

    @Override
    public RankingCriterion criterion() {
        return RankingCriterion.PRICE;
    }

    @Override
    public Double extractRawValue(EvaluatedStationCandidate candidate) {
        if (candidate.effectivePrice() == null) {
            return null;
        }

        return candidate.effectivePrice().amount().doubleValue();
    }

    @Override
    public boolean isHigherBetter() {
        return false;
    }
}
