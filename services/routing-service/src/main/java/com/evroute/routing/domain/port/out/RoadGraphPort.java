package com.evroute.routing.domain.port.out;

import com.evroute.routing.common.model.BoundingBox;
import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.model.projection.ComputedPath;
import com.evroute.routing.domain.model.valueobject.SnappedPoint;

import java.util.Optional;

public interface RoadGraphPort {

    Optional<SnappedPoint> snapToMainComponent(
            GeoPoint point,
            short vehicleProfileId,
            double maxSnapDistanceMeters
    );

    Optional<ComputedPath> findShortestPath(
            short vehicleProfileId,
            long startNodeId,
            long endNodeId,
            RouteObjective objective,
            BoundingBox searchBounds,
            boolean includeGeometry,
            boolean includeSteps
    );
}
