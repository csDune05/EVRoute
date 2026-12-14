package com.evroute.routing.domain.model.projection;

import com.evroute.routing.domain.model.valueobject.CriterionScore;
import com.evroute.routing.domain.model.valueobject.GeoLineString;
import com.evroute.routing.domain.model.valueobject.RouteSummary;

import java.util.List;
import java.util.Objects;

public record RankedStationRoute(
        int rank,
        double totalScore,
        List<CriterionScore> scoreBreakdown,
        EvaluatedStationCandidate evaluatedCandidate,
        RouteSummary route,
        GeoLineString geometry
) {

    public RankedStationRoute {
        Objects.requireNonNull(evaluatedCandidate, "evaluatedCandidate must not be null");
        Objects.requireNonNull(route, "route must not be null");
        scoreBreakdown = scoreBreakdown == null ? List.of() : List.copyOf(scoreBreakdown);
    }

    public RankedStationRoute withGeometry(GeoLineString resolvedGeometry) {
        return new RankedStationRoute(rank, totalScore, scoreBreakdown, evaluatedCandidate, route, resolvedGeometry);
    }
}
