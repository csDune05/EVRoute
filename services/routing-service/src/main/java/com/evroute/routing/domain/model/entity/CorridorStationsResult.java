package com.evroute.routing.domain.model.entity;

import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.enums.VehicleProfileCode;
import com.evroute.routing.domain.model.projection.CorridorStationOption;
import com.evroute.routing.domain.model.valueobject.GeoLineString;
import com.evroute.routing.domain.model.valueobject.RouteSummary;
import com.evroute.routing.domain.model.valueobject.SnappedPoint;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

public record CorridorStationsResult(
        VehicleProfileCode vehicleProfile,
        RouteObjective routeObjective,
        SnappedPoint originSnap,
        SnappedPoint destinationSnap,
        RouteSummary baseRouteSummary,
        GeoLineString baseRouteGeometry,
        int corridorBufferMeters,
        int evaluatedCandidateCount,
        List<CorridorStationOption> stations,
        Instant generatedAt
) {

    public CorridorStationsResult {
        Objects.requireNonNull(vehicleProfile, "vehicleProfile must not be null");
        Objects.requireNonNull(routeObjective, "routeObjective must not be null");
        Objects.requireNonNull(originSnap, "originSnap must not be null");
        Objects.requireNonNull(destinationSnap, "destinationSnap must not be null");
        Objects.requireNonNull(baseRouteSummary, "baseRouteSummary must not be null");
        Objects.requireNonNull(generatedAt, "generatedAt must not be null");
        stations = stations == null ? List.of() : List.copyOf(stations);
    }
}
