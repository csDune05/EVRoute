package com.evroute.routing.application.dto;

import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.enums.VehicleProfileCode;

import java.util.Objects;

public record ComputePointToPointRouteCommand(
        GeoPoint origin,
        GeoPoint destination,
        VehicleProfileCode vehicleProfile,
        RouteObjective objective,
        boolean includeGeometry,
        boolean includeSteps
) {

    public ComputePointToPointRouteCommand {
        Objects.requireNonNull(origin, "origin must not be null");
        Objects.requireNonNull(destination, "destination must not be null");
        Objects.requireNonNull(vehicleProfile, "vehicleProfile must not be null");
        objective = objective == null ? RouteObjective.FASTEST : objective;
    }
}
