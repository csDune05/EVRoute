package com.evroute.charging.presentation.rest.dto.response;

import com.evroute.charging.domain.enums.AvailabilityFreshness;
import com.evroute.charging.domain.enums.AvailabilityState;

import java.time.Instant;
import java.util.UUID;

public record SwapAvailabilityItemResponse(
        UUID capabilityId,
        String compatibleBatteryType,
        Integer operationalSlotCount,
        Integer readyBatteryCount,
        AvailabilityState state,
        AvailabilityFreshness freshness,
        Instant observedAt
) {
}
