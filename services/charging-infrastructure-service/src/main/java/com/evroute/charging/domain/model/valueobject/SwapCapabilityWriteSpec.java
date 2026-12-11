package com.evroute.charging.domain.model.valueobject;

import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.error.FieldViolation;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public record SwapCapabilityWriteSpec(
        String compatibleBatteryType,
        BigDecimal batteryCapacityKwh,
        Integer totalCabinetCount,
        Integer operationalCabinetCount,
        Integer totalSlotCount,
        Integer operationalSlotCount,
        Integer readyBatteryCount,
        Instant availabilityObservedAt,
        String note
) {

    public SwapCapabilityWriteSpec {
        compatibleBatteryType = normalizeOptional(compatibleBatteryType);
        note = normalizeOptional(note);

        List<FieldViolation> violations = new ArrayList<>();

        if (compatibleBatteryType != null && compatibleBatteryType.length() > 150) {
            violations.add(new FieldViolation("compatibleBatteryType", "không được vượt quá 150 ký tự"));
        }
        if (batteryCapacityKwh != null && batteryCapacityKwh.compareTo(BigDecimal.ZERO) <= 0) {
            violations.add(new FieldViolation("batteryCapacityKwh", "phải lớn hơn 0"));
        }
        if (note != null && note.length() > 500) {
            violations.add(new FieldViolation("note", "không được vượt quá 500 ký tự"));
        }

        validateCountHierarchy(
                totalCabinetCount, operationalCabinetCount, null, "cabinetCount", violations
        );
        validateCountHierarchy(
                totalSlotCount, operationalSlotCount, readyBatteryCount, "slotCount", violations
        );

        if (!violations.isEmpty()) {
            throw DomainException.invalidFields(violations);
        }
    }

    private static void validateCountHierarchy(
            Integer total,
            Integer operational,
            Integer ready,
            String field,
            List<FieldViolation> violations
    ) {
        if (total != null && total < 0) {
            violations.add(new FieldViolation(field, "total không được âm"));
        }
        if (operational != null && operational < 0) {
            violations.add(new FieldViolation(field, "operational không được âm"));
        }
        if (ready != null && ready < 0) {
            violations.add(new FieldViolation(field, "ready không được âm"));
        }

        if (total != null && operational != null && operational > total) {
            violations.add(new FieldViolation(field, "operational không được vượt quá total"));
        }
        if (operational != null && ready != null && ready > operational) {
            violations.add(new FieldViolation(field, "ready không được vượt quá operational"));
        }
        if (total != null && ready != null && ready > total) {
            violations.add(new FieldViolation(field, "ready không được vượt quá total"));
        }
    }

    private static String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }

        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
