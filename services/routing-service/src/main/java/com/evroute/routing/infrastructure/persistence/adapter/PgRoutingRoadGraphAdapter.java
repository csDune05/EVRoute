package com.evroute.routing.infrastructure.persistence.adapter;

import com.evroute.routing.common.model.BoundingBox;
import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.model.projection.ComputedPath;
import com.evroute.routing.domain.model.projection.NodeRouteCost;
import com.evroute.routing.domain.model.valueobject.GeoLineString;
import com.evroute.routing.domain.model.valueobject.SnappedPoint;
import com.evroute.routing.domain.port.out.RoadGraphPort;
import com.evroute.routing.infrastructure.persistence.query.PgRoutingRoadGraphQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class PgRoutingRoadGraphAdapter implements RoadGraphPort {

    private final PgRoutingRoadGraphQuery roadGraphQuery;

    @Override
    public Optional<SnappedPoint> snapToMainComponent(
            GeoPoint point,
            short vehicleProfileId,
            double maxSnapDistanceMeters
    ) {
        return roadGraphQuery.snapToMainComponent(point, vehicleProfileId, maxSnapDistanceMeters);
    }

    @Override
    public Optional<ComputedPath> findShortestPath(
            short vehicleProfileId,
            long startNodeId,
            long endNodeId,
            RouteObjective objective,
            BoundingBox searchBounds,
            boolean includeGeometry,
            boolean includeSteps
    ) {
        return roadGraphQuery.findShortestPath(
                vehicleProfileId,
                startNodeId,
                endNodeId,
                objective,
                searchBounds,
                includeGeometry,
                includeSteps
        );
    }

    @Override
    public Map<Long, NodeRouteCost> computeOneToManyCosts(
            short vehicleProfileId,
            long startNodeId,
            Set<Long> targetNodeIds,
            RouteObjective objective,
            BoundingBox searchBounds
    ) {
        return roadGraphQuery.computeOneToManyCosts(
                vehicleProfileId,
                startNodeId,
                targetNodeIds,
                objective,
                searchBounds
        );
    }

    @Override
    public Map<Long, NodeRouteCost> computeManyToOneCosts(
            short vehicleProfileId,
            Set<Long> sourceNodeIds,
            long endNodeId,
            RouteObjective objective,
            BoundingBox searchBounds
    ) {
        return roadGraphQuery.computeManyToOneCosts(
                vehicleProfileId,
                sourceNodeIds,
                endNodeId,
                objective,
                searchBounds
        );
    }

    @Override
    public Map<Long, GeoLineString> computeOneToManyGeometries(
            short vehicleProfileId,
            long startNodeId,
            Set<Long> targetNodeIds,
            RouteObjective objective,
            BoundingBox searchBounds
    ) {
        return roadGraphQuery.computeOneToManyGeometries(
                vehicleProfileId,
                startNodeId,
                targetNodeIds,
                objective,
                searchBounds
        );
    }
}
