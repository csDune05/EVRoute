package com.evroute.routing.domain.service.scoring;

import com.evroute.routing.domain.enums.RankingCriterion;
import com.evroute.routing.domain.model.projection.EvaluatedStationCandidate;

import java.math.BigDecimal;

public class PowerScoringCriterion implements StationScoringCriterion {

    @Override
    public RankingCriterion criterion() {
        return RankingCriterion.POWER;
    }

    @Override
    public Double extractRawValue(EvaluatedStationCandidate candidate) {
        BigDecimal maxPowerKw = candidate.candidate().maximumPowerKw();

        return maxPowerKw == null ? null : maxPowerKw.doubleValue();
    }

    @Override
    public boolean isHigherBetter() {
        return true;
    }
}
