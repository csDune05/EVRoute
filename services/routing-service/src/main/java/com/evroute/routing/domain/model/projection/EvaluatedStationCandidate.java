package com.evroute.routing.domain.model.projection;

import com.evroute.routing.domain.enums.AvailabilityFreshness;
import com.evroute.routing.domain.enums.AvailabilityState;
import com.evroute.routing.domain.enums.OpeningStatus;
import com.evroute.routing.domain.model.valueobject.ResolvedEffectivePrice;
import com.evroute.routing.domain.model.valueobject.RouteSummary;

import java.util.Objects;

public record EvaluatedStationCandidate(
        StationReadCandidate candidate,
        OpeningStatus openingStatus,
        ResolvedEffectivePrice effectivePrice,
        AvailabilityState availabilityState,
        AvailabilityFreshness availabilityFreshness,
        RouteSummary route
) {

    public EvaluatedStationCandidate {
        Objects.requireNonNull(candidate, "candidate must not be null");
        Objects.requireNonNull(openingStatus, "openingStatus must not be null");
        Objects.requireNonNull(availabilityState, "availabilityState must not be null");
        Objects.requireNonNull(availabilityFreshness, "availabilityFreshness must not be null");
        Objects.requireNonNull(route, "route must not be null");
    }

    public Integer effectiveAvailableCapacity() {
        if (availabilityFreshness != AvailabilityFreshness.FRESH) {
            return null;
        }

        Integer ports = candidate.totalAvailablePorts();
        Integer batteries = candidate.totalReadyBatteries();
        if (ports == null && batteries == null) {
            return null;
        }

        return (ports != null ? ports : 0) + (batteries != null ? batteries : 0);
    }
}
