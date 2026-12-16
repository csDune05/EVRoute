package com.evroute.routing.domain.port.out;

import com.evroute.routing.common.model.BoundingBox;
import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.model.projection.ComputedPath;
import com.evroute.routing.domain.model.projection.NodeRouteCost;
import com.evroute.routing.domain.model.valueobject.GeoLineString;
import com.evroute.routing.domain.model.valueobject.SnappedPoint;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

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

    Map<Long, NodeRouteCost> computeOneToManyCosts(
            short vehicleProfileId,
            long startNodeId,
            Set<Long> targetNodeIds,
            RouteObjective objective,
            BoundingBox searchBounds
    );

    Map<Long, NodeRouteCost> computeManyToOneCosts(
            short vehicleProfileId,
            Set<Long> sourceNodeIds,
            long endNodeId,
            RouteObjective objective,
            BoundingBox searchBounds
    );

    Map<Long, GeoLineString> computeOneToManyGeometries(
            short vehicleProfileId,
            long startNodeId,
            Set<Long> targetNodeIds,
            RouteObjective objective,
            BoundingBox searchBounds
    );
}
