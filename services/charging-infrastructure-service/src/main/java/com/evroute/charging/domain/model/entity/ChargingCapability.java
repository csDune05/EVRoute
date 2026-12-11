package com.evroute.charging.domain.model.entity;

import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.enums.AvailabilityFreshness;
import com.evroute.charging.domain.enums.AvailabilityState;
import com.evroute.charging.domain.enums.ChargingCurrentType;
import com.evroute.charging.domain.model.projection.ConnectorTypeSummary;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ChargingCapability(
        UUID id,
        ConnectorTypeSummary connectorType,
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

    public ChargingCapability {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(currentType, "currentType must not be null");
        Objects.requireNonNull(availabilityState, "availabilityState must not be null");
        Objects.requireNonNull(availabilityFreshness, "availabilityFreshness must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
        Objects.requireNonNull(updatedAt, "updatedAt must not be null");

        if (maxPowerKw != null && maxPowerKw.compareTo(BigDecimal.ZERO) <= 0) {
            throw DomainException.invalidField("maxPowerKw", "phải lớn hơn 0");
        }

        validateCountHierarchy(totalChargerCount, operationalChargerCount, null, "chargerCount");
        validateCountHierarchy(totalPortCount, operationalPortCount, availablePortCount, "portCount");
    }

    private static void validateCountHierarchy(
            Integer total,
            Integer operational,
            Integer available,
            String field
    ) {
        if (total != null && total < 0) {
            throw DomainException.invalidField(field, "total không được âm");
        }
        if (operational != null && operational < 0) {
            throw DomainException.invalidField(field, "operational không được âm");
        }
        if (available != null && available < 0) {
            throw DomainException.invalidField(field, "available không được âm");
        }

        if (total != null && operational != null && operational > total) {
            throw DomainException.invalidField(field, "operational không được vượt quá total");
        }
        if (operational != null && available != null && available > operational) {
            throw DomainException.invalidField(field, "available không được vượt quá operational");
        }
        if (total != null && available != null && available > total) {
            throw DomainException.invalidField(field, "available không được vượt quá total");
        }
    }
}
