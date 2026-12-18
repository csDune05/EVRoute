package com.evroute.charging.domain.model.projection;

import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.domain.enums.OpeningStatus;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.domain.enums.StationStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record StationMapPin(
        UUID id,
        String name,
        GeoPoint location,
        StationStatus status,
        boolean bookable,
        List<StationServiceType> serviceTypes,
        BigDecimal maximumPowerKw,
        OpeningStatus openingStatus
) {

    public StationMapPin {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(location, "location must not be null");
        Objects.requireNonNull(status, "status must not be null");
        Objects.requireNonNull(openingStatus, "openingStatus must not be null");
        serviceTypes = serviceTypes == null ? List.of() : List.copyOf(serviceTypes);
    }
}
