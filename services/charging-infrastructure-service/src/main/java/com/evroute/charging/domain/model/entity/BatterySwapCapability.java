package com.evroute.charging.domain.model.entity;

import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.enums.AvailabilityFreshness;
import com.evroute.charging.domain.enums.AvailabilityState;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record BatterySwapCapability(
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

    public BatterySwapCapability {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(availabilityState, "availabilityState must not be null");
        Objects.requireNonNull(availabilityFreshness, "availabilityFreshness must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
        Objects.requireNonNull(updatedAt, "updatedAt must not be null");

        if (batteryCapacityKwh != null && batteryCapacityKwh.compareTo(BigDecimal.ZERO) <= 0) {
            throw DomainException.invalidField("batteryCapacityKwh", "phải lớn hơn 0");
        }

        validateCountHierarchy(totalCabinetCount, operationalCabinetCount, null, "cabinetCount");
        validateCountHierarchy(totalSlotCount, operationalSlotCount, readyBatteryCount, "slotCount");
    }

    private static void validateCountHierarchy(
            Integer total,
            Integer operational,
            Integer ready,
            String field
    ) {
        if (total != null && total < 0) {
            throw DomainException.invalidField(field, "total không được âm");
        }
        if (operational != null && operational < 0) {
            throw DomainException.invalidField(field, "operational không được âm");
        }
        if (ready != null && ready < 0) {
            throw DomainException.invalidField(field, "ready không được âm");
        }

        if (total != null && operational != null && operational > total) {
            throw DomainException.invalidField(field, "operational không được vượt quá total");
        }
        if (operational != null && ready != null && ready > operational) {
            throw DomainException.invalidField(field, "ready không được vượt quá operational");
        }
        if (total != null && ready != null && ready > total) {
            throw DomainException.invalidField(field, "ready không được vượt quá total");
        }
    }
}
