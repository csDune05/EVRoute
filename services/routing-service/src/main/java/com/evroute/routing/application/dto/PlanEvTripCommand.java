package com.evroute.routing.application.dto;

import com.evroute.routing.common.error.DomainException;
import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.enums.VehicleProfileCode;
import com.evroute.routing.domain.model.valueobject.RankingWeights;
import com.evroute.routing.domain.model.valueobject.StationCandidateFilter;
import com.evroute.routing.domain.model.valueobject.VehicleEnergyProfile;

import java.util.Objects;

public record PlanEvTripCommand(
        GeoPoint origin,
        GeoPoint destination,
        VehicleProfileCode vehicleProfile,
        RouteObjective routeObjective,
        VehicleEnergyProfile vehicleEnergy,
        int corridorBufferMeters,
        int maxStops,
        boolean includeGeometry,
        StationCandidateFilter stationFilters,
        RankingWeights effectiveWeights
) {

    public static final int MIN_CORRIDOR_BUFFER_METERS = 500;
    public static final int MAX_CORRIDOR_BUFFER_METERS = 15000;
    public static final int DEFAULT_CORRIDOR_BUFFER_METERS = 3000;
    public static final int MIN_STOPS = 1;
    public static final int MAX_STOPS = 5;
    public static final int DEFAULT_MAX_STOPS = 3;

    public PlanEvTripCommand {
        Objects.requireNonNull(origin, "origin must not be null");
        Objects.requireNonNull(destination, "destination must not be null");
        Objects.requireNonNull(vehicleProfile, "vehicleProfile must not be null");
        Objects.requireNonNull(vehicleEnergy, "vehicleEnergy must not be null");
        routeObjective = routeObjective == null ? RouteObjective.FASTEST : routeObjective;
        stationFilters = stationFilters == null ? StationCandidateFilter.defaults() : stationFilters;
        effectiveWeights = effectiveWeights == null
                ? RankingWeights.resolve(null, null)
                : effectiveWeights.normalize();

        if (corridorBufferMeters < MIN_CORRIDOR_BUFFER_METERS || corridorBufferMeters > MAX_CORRIDOR_BUFFER_METERS) {
            throw DomainException.invalidField(
                    "corridorBufferMeters",
                    "phải nằm trong khoảng [" + MIN_CORRIDOR_BUFFER_METERS + ", " + MAX_CORRIDOR_BUFFER_METERS + "]"
            );
        }
        if (maxStops < MIN_STOPS || maxStops > MAX_STOPS) {
            throw DomainException.invalidField(
                    "maxStops",
                    "phải nằm trong khoảng [" + MIN_STOPS + ", " + MAX_STOPS + "]"
            );
        }
    }
}
