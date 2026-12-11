package com.evroute.charging.presentation.rest.dto.response;

import com.evroute.charging.domain.enums.AvailabilityFreshness;
import com.evroute.charging.domain.enums.AvailabilityState;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record SwapCapabilityResponse(
        UUID id,
        String compatibleBatteryType,
        BigDecimal batteryCapacityKwh,
        Integer totalCabinetCount,
        Integer operationalCabinetCount,
        Integer totalSlotCount,
        Integer operationalSlotCount,
        Integer readyBatteryCount,
        AvailabilityState availabilityState,
        AvailabilityFreshness availabilityFreshness,
        Instant availabilityObservedAt,
        Instant createdAt,
        Instant updatedAt
) {
}
