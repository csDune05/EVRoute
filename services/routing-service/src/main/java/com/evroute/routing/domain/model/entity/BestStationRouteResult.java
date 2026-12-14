package com.evroute.routing.domain.model.entity;

import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.enums.VehicleProfileCode;
import com.evroute.routing.domain.model.projection.RankedStationRoute;
import com.evroute.routing.domain.model.valueobject.RankingWeights;
import com.evroute.routing.domain.model.valueobject.SnappedPoint;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

public record BestStationRouteResult(
        VehicleProfileCode vehicleProfile,
        RouteObjective routeObjective,
        SnappedPoint originSnap,
        RankingWeights effectiveWeights,
        int evaluatedCandidateCount,
        List<RankedStationRoute> recommendations,
        Instant generatedAt
) {

    public BestStationRouteResult {
        Objects.requireNonNull(vehicleProfile, "vehicleProfile must not be null");
        Objects.requireNonNull(routeObjective, "routeObjective must not be null");
        Objects.requireNonNull(originSnap, "originSnap must not be null");
        Objects.requireNonNull(effectiveWeights, "effectiveWeights must not be null");
        Objects.requireNonNull(generatedAt, "generatedAt must not be null");
        recommendations = recommendations == null ? List.of() : List.copyOf(recommendations);
    }
}
