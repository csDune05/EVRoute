package com.evroute.routing.domain.model.projection;

import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.AvailabilityState;
import com.evroute.routing.domain.enums.ChargingCurrentType;
import com.evroute.routing.domain.enums.StationServiceType;
import com.evroute.routing.domain.enums.StationStatus;
import com.evroute.routing.domain.model.valueobject.OpeningPeriodRule;
import com.evroute.routing.domain.model.valueobject.PriceRule;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record StationReadCandidate(
        UUID stationId,
        String name,
        String address,
        GeoPoint location,
        StationStatus status,
        boolean bookable,
        String timezone,
        List<StationServiceType> serviceTypes,
        List<String> connectorTypeCodes,
        List<ChargingCurrentType> currentTypes,
        BigDecimal maximumPowerKw,
        boolean openingHoursKnown,
        List<OpeningPeriodRule> openingPeriods,
        List<PriceRule> priceRules,
        long targetNodeId,
        double snapDistanceMeters,
        AvailabilityState storedAvailabilityState,
        Integer totalOperationalPorts,
        Integer totalAvailablePorts,
        Integer totalOperationalSwapSlots,
        Integer totalReadyBatteries,
        Instant availabilityObservedAt
) {

    public StationReadCandidate {
        Objects.requireNonNull(stationId, "stationId must not be null");
        Objects.requireNonNull(location, "location must not be null");
        Objects.requireNonNull(status, "status must not be null");
        serviceTypes = serviceTypes == null ? List.of() : List.copyOf(serviceTypes);
        connectorTypeCodes = connectorTypeCodes == null ? List.of() : List.copyOf(connectorTypeCodes);
        currentTypes = currentTypes == null ? List.of() : List.copyOf(currentTypes);
        openingPeriods = openingPeriods == null ? List.of() : List.copyOf(openingPeriods);
        priceRules = priceRules == null ? List.of() : List.copyOf(priceRules);
        storedAvailabilityState = storedAvailabilityState == null ? AvailabilityState.UNKNOWN : storedAvailabilityState;
    }
}
