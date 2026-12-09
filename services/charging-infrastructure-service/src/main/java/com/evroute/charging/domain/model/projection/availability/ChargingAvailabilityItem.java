package com.evroute.charging.domain.model.projection.availability;

import com.evroute.charging.domain.enums.AvailabilityFreshness;
import com.evroute.charging.domain.enums.AvailabilityState;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ChargingAvailabilityItem(
        UUID capabilityId,
        String connectorTypeCode,
        BigDecimal maxPowerKw,
        Integer operationalPortCount,
        Integer availablePortCount,
        AvailabilityState state,
        AvailabilityFreshness freshness,
        Instant observedAt
) {

    public ChargingAvailabilityItem {
        Objects.requireNonNull(capabilityId, "capabilityId must not be null");
        Objects.requireNonNull(state, "state must not be null");
        Objects.requireNonNull(freshness, "freshness must not be null");
    }
}
