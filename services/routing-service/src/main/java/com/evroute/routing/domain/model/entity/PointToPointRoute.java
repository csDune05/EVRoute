package com.evroute.routing.domain.model.entity;

import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.enums.VehicleProfileCode;
import com.evroute.routing.domain.model.valueobject.GeoLineString;
import com.evroute.routing.domain.model.valueobject.RouteStep;
import com.evroute.routing.domain.model.valueobject.RouteSummary;
import com.evroute.routing.domain.model.valueobject.SnappedPoint;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

public record PointToPointRoute(
        VehicleProfileCode vehicleProfile,
        RouteObjective objective,
        SnappedPoint originSnap,
        SnappedPoint destinationSnap,
        RouteSummary summary,
        GeoLineString geometry,
        List<RouteStep> steps,
        Instant generatedAt
) {

    public PointToPointRoute {
        Objects.requireNonNull(vehicleProfile, "vehicleProfile must not be null");
        Objects.requireNonNull(objective, "objective must not be null");
        Objects.requireNonNull(originSnap, "originSnap must not be null");
        Objects.requireNonNull(destinationSnap, "destinationSnap must not be null");
        Objects.requireNonNull(summary, "summary must not be null");
        Objects.requireNonNull(generatedAt, "generatedAt must not be null");
        steps = steps == null ? List.of() : List.copyOf(steps);
    }
}
