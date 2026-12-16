package com.evroute.routing.application.dto;

import com.evroute.routing.common.error.DomainException;
import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.enums.VehicleProfileCode;
import com.evroute.routing.domain.model.valueobject.StationCandidateFilter;

import java.util.Objects;

public record FindCorridorStationsCommand(
        GeoPoint origin,
        GeoPoint destination,
        VehicleProfileCode vehicleProfile,
        RouteObjective routeObjective,
        int corridorBufferMeters,
        Integer maxDetourMeters,
        int limit,
        boolean includeBaseRouteGeometry,
        StationCandidateFilter filters
) {

    public static final int MIN_CORRIDOR_BUFFER_METERS = 300;
    public static final int MAX_CORRIDOR_BUFFER_METERS = 15000;
    public static final int DEFAULT_CORRIDOR_BUFFER_METERS = 2000;
    public static final int MIN_MAX_DETOUR_METERS = 100;
    public static final int MAX_MAX_DETOUR_METERS = 30000;
    public static final int MIN_LIMIT = 1;
    public static final int MAX_LIMIT = 20;
    public static final int DEFAULT_LIMIT = 8;

    public FindCorridorStationsCommand {
        Objects.requireNonNull(origin, "origin must not be null");
        Objects.requireNonNull(destination, "destination must not be null");
        Objects.requireNonNull(vehicleProfile, "vehicleProfile must not be null");

        routeObjective = routeObjective == null ? RouteObjective.FASTEST : routeObjective;
        filters = filters == null ? StationCandidateFilter.defaults() : filters;

        if (corridorBufferMeters < MIN_CORRIDOR_BUFFER_METERS || corridorBufferMeters > MAX_CORRIDOR_BUFFER_METERS) {
            throw DomainException.invalidField(
                    "corridorBufferMeters",
                    "phải nằm trong khoảng [" + MIN_CORRIDOR_BUFFER_METERS + ", " + MAX_CORRIDOR_BUFFER_METERS + "]"
            );
        }

        if (maxDetourMeters != null
                && (maxDetourMeters < MIN_MAX_DETOUR_METERS || maxDetourMeters > MAX_MAX_DETOUR_METERS)) {
            throw DomainException.invalidField(
                    "maxDetourMeters",
                    "phải nằm trong khoảng [" + MIN_MAX_DETOUR_METERS + ", " + MAX_MAX_DETOUR_METERS + "]"
            );
        }

        if (limit < MIN_LIMIT || limit > MAX_LIMIT) {
            throw DomainException.invalidField(
                    "limit",
                    "phải nằm trong khoảng [" + MIN_LIMIT + ", " + MAX_LIMIT + "]"
            );
        }
    }
}
