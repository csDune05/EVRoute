package com.evroute.charging.presentation.rest.dto.response;

import com.evroute.charging.domain.enums.AvailabilityFreshness;
import com.evroute.charging.domain.enums.AvailabilityState;
import com.evroute.charging.domain.enums.ChargingCurrentType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ChargingCapabilityResponse(
        UUID id,
        ConnectorTypeSummaryResponse connectorType,
        ChargingCurrentType currentType,
        BigDecimal maxPowerKw,
        Integer totalChargerCount,
        Integer operationalChargerCount,
        Integer totalPortCount,
        Integer operationalPortCount,
        Integer availablePortCount,
        AvailabilityState availabilityState,
        AvailabilityFreshness availabilityFreshness,
        Instant availabilityObservedAt,
        Instant createdAt,
        Instant updatedAt
) {
}
