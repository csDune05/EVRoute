package com.evroute.charging.presentation.rest.dto.response;

import com.evroute.charging.domain.enums.AvailabilityFreshness;
import com.evroute.charging.domain.enums.AvailabilityState;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ChargingAvailabilityItemResponse(
        UUID capabilityId,
        String connectorTypeCode,
        BigDecimal maxPowerKw,
        Integer operationalPortCount,
        Integer availablePortCount,
        AvailabilityState state,
        AvailabilityFreshness freshness,
        Instant observedAt
) {
}
