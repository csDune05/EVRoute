package com.evroute.routing.application.dto;

import com.evroute.routing.common.error.DomainException;
import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.enums.VehicleProfileCode;
import com.evroute.routing.domain.model.valueobject.RankingWeights;
import com.evroute.routing.domain.model.valueobject.StationCandidateFilter;

import java.util.Objects;

public record FindBestStationRouteCommand(
        GeoPoint origin,
        VehicleProfileCode vehicleProfile,
        RouteObjective routeObjective,
        int searchRadiusMeters,
        int maxCandidates,
        int limit,
        boolean includeGeometry,
        StationCandidateFilter filter,
        RankingWeights effectiveWeights
) {

    public static final int MIN_RADIUS_METERS = 500;
    public static final int MAX_RADIUS_METERS = 50000;
    public static final int DEFAULT_RADIUS_METERS = 10000;
    public static final int MAX_CANDIDATES_LIMIT = 60;
    public static final int DEFAULT_MAX_CANDIDATES = 30;
    public static final int MAX_RECOMMENDATIONS_LIMIT = 10;
    public static final int DEFAULT_RECOMMENDATIONS_LIMIT = 5;

    public FindBestStationRouteCommand {
        Objects.requireNonNull(origin, "origin must not be null");
        Objects.requireNonNull(vehicleProfile, "vehicleProfile must not be null");
        routeObjective = routeObjective == null ? RouteObjective.FASTEST : routeObjective;
        filter = filter == null ? StationCandidateFilter.defaults() : filter;
        effectiveWeights = effectiveWeights == null
                ? RankingWeights.resolve(null, null)
                : effectiveWeights.normalize();

        if (searchRadiusMeters < MIN_RADIUS_METERS || searchRadiusMeters > MAX_RADIUS_METERS) {
            throw DomainException.invalidField(
                    "searchRadiusMeters",
                    "phải nằm trong khoảng [" + MIN_RADIUS_METERS + ", " + MAX_RADIUS_METERS + "]"
            );
        }
        if (maxCandidates < 1 || maxCandidates > MAX_CANDIDATES_LIMIT) {
            throw DomainException.invalidField(
                    "maxCandidates",
                    "phải nằm trong khoảng [1, " + MAX_CANDIDATES_LIMIT + "]"
            );
        }
        if (limit < 1 || limit > MAX_RECOMMENDATIONS_LIMIT) {
            throw DomainException.invalidField(
                    "limit",
                    "phải nằm trong khoảng [1, " + MAX_RECOMMENDATIONS_LIMIT + "]"
            );
        }
    }
}
