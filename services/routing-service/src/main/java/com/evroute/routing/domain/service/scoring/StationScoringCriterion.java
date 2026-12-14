package com.evroute.routing.domain.service.scoring;

import com.evroute.routing.domain.enums.RankingCriterion;
import com.evroute.routing.domain.model.projection.EvaluatedStationCandidate;

public interface StationScoringCriterion {

    RankingCriterion criterion();

    Double extractRawValue(EvaluatedStationCandidate candidate);

    boolean isHigherBetter();
}
