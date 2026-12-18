package com.evroute.charging.presentation.rest.dto.response;

import com.evroute.charging.domain.enums.OpeningStatus;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.domain.enums.StationStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record StationMapPinItemResponse(
        UUID id,
        String name,
        GeoPointResponse location,
        StationStatus status,
        boolean bookable,
        List<StationServiceType> serviceTypes,
        BigDecimal maximumPowerKw,
        OpeningStatus openingStatus
) {
}
