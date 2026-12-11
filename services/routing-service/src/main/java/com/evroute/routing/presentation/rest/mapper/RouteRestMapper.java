package com.evroute.routing.presentation.rest.mapper;

import com.evroute.routing.application.dto.ComputePointToPointRouteCommand;
import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.model.entity.PointToPointRoute;
import com.evroute.routing.domain.model.valueobject.GeoLineString;
import com.evroute.routing.domain.model.valueobject.RouteStep;
import com.evroute.routing.domain.model.valueobject.RouteSummary;
import com.evroute.routing.domain.model.valueobject.SnappedPoint;
import com.evroute.routing.presentation.rest.dto.request.GeoPointRequest;
import com.evroute.routing.presentation.rest.dto.request.PointToPointRouteRequest;
import com.evroute.routing.presentation.rest.dto.response.GeoJsonLineStringResponse;
import com.evroute.routing.presentation.rest.dto.response.GeoPointResponse;
import com.evroute.routing.presentation.rest.dto.response.PointToPointRouteResponse;
import com.evroute.routing.presentation.rest.dto.response.RouteStepResponse;
import com.evroute.routing.presentation.rest.dto.response.RouteSummaryResponse;
import com.evroute.routing.presentation.rest.dto.response.SnappedPointResponse;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class RouteRestMapper {

    private static final String GEOJSON_LINE_STRING_TYPE = "LineString";

    public ComputePointToPointRouteCommand toCommand(PointToPointRouteRequest request) {
        RouteObjective objective = request.objective() != null ? request.objective() : RouteObjective.FASTEST;
        boolean includeGeometry = request.includeGeometry() == null || request.includeGeometry();
        boolean includeSteps = Boolean.TRUE.equals(request.includeSteps());

        return new ComputePointToPointRouteCommand(
                toGeoPoint(request.origin()),
                toGeoPoint(request.destination()),
                request.vehicleProfile(),
                objective,
                includeGeometry,
                includeSteps
        );
    }

    public PointToPointRouteResponse toPointToPointResponse(PointToPointRoute route) {
        return new PointToPointRouteResponse(
                route.vehicleProfile(),
                route.objective(),
                toSnappedPointResponse(route.originSnap()),
                toSnappedPointResponse(route.destinationSnap()),
                toRouteSummaryResponse(route.summary()),
                toGeoJsonLineStringResponse(route.geometry()),
                route.steps().stream().map(this::toRouteStepResponse).toList(),
                route.generatedAt()
        );
    }

    public GeoPoint toGeoPoint(GeoPointRequest request) {
        return new GeoPoint(request.latitude(), request.longitude());
    }

    public GeoPointResponse toGeoPointResponse(GeoPoint point) {
        return new GeoPointResponse(point.latitude(), point.longitude());
    }

    public SnappedPointResponse toSnappedPointResponse(SnappedPoint snappedPoint) {
        return new SnappedPointResponse(
                toGeoPointResponse(snappedPoint.requestedLocation()),
                toGeoPointResponse(snappedPoint.snappedLocation()),
                snappedPoint.nodeId(),
                roundOneDecimal(snappedPoint.snapDistanceMeters())
        );
    }

    public RouteSummaryResponse toRouteSummaryResponse(RouteSummary summary) {
        return new RouteSummaryResponse(
                roundOneDecimal(summary.distanceMeters()),
                roundOneDecimal(summary.durationSeconds()),
                summary.edgeCount()
        );
    }

    public RouteStepResponse toRouteStepResponse(RouteStep step) {
        return new RouteStepResponse(
                step.sequence(),
                step.edgeId(),
                step.roadName(),
                step.roadRef(),
                roundOneDecimal(step.distanceMeters()),
                roundOneDecimal(step.durationSeconds()),
                step.bridge(),
                step.tunnel()
        );
    }

    public GeoJsonLineStringResponse toGeoJsonLineStringResponse(GeoLineString geometry) {
        if (geometry == null) {
            return null;
        }

        List<List<Double>> coordinates = geometry.points().stream()
                .map(point -> List.of(point.longitude(), point.latitude()))
                .toList();

        return new GeoJsonLineStringResponse(GEOJSON_LINE_STRING_TYPE, coordinates);
    }

    private static double roundOneDecimal(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
