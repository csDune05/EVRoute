package com.evroute.routing.domain.model.valueobject;

import com.evroute.routing.domain.enums.CriterionDataStatus;
import com.evroute.routing.domain.enums.RankingCriterion;

import java.util.Objects;

public record CriterionScore(
        RankingCriterion criterion,
        double weight,
        Double rawValue,
        double normalizedScore,
        double weightedScore,
        CriterionDataStatus dataStatus
) {

    public CriterionScore {
        Objects.requireNonNull(criterion, "criterion must not be null");
        Objects.requireNonNull(dataStatus, "dataStatus must not be null");
    }
}
