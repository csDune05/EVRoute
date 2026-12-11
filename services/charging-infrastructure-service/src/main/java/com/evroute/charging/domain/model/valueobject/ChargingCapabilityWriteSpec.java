package com.evroute.charging.domain.model.valueobject;

import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.error.FieldViolation;
import com.evroute.charging.domain.enums.ChargingCurrentType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public record ChargingCapabilityWriteSpec(
        String connectorTypeCode,
        ChargingCurrentType currentType,
        BigDecimal maxPowerKw,
        Integer totalChargerCount,
        Integer operationalChargerCount,
        Integer totalPortCount,
        Integer operationalPortCount,
        Integer availablePortCount,
        Instant availabilityObservedAt,
        String note
) {

    public ChargingCapabilityWriteSpec {
        connectorTypeCode = normalizeOptional(connectorTypeCode);
        currentType = currentType == null ? ChargingCurrentType.UNKNOWN : currentType;
        note = normalizeOptional(note);

        List<FieldViolation> violations = new ArrayList<>();

        if (connectorTypeCode != null && connectorTypeCode.length() > 50) {
            violations.add(new FieldViolation("connectorTypeCode", "không được vượt quá 50 ký tự"));
        }
        if (maxPowerKw != null && maxPowerKw.compareTo(BigDecimal.ZERO) <= 0) {
            violations.add(new FieldViolation("maxPowerKw", "phải lớn hơn 0"));
        }
        if (note != null && note.length() > 500) {
            violations.add(new FieldViolation("note", "không được vượt quá 500 ký tự"));
        }

        validateCountHierarchy(
                totalChargerCount, operationalChargerCount, null, "chargerCount", violations
        );
        validateCountHierarchy(
                totalPortCount, operationalPortCount, availablePortCount, "portCount", violations
        );

        if (!violations.isEmpty()) {
            throw DomainException.invalidFields(violations);
        }
    }

    private static void validateCountHierarchy(
            Integer total,
            Integer operational,
            Integer available,
            String field,
            List<FieldViolation> violations
    ) {
        if (total != null && total < 0) {
            violations.add(new FieldViolation(field, "total không được âm"));
        }
        if (operational != null && operational < 0) {
            violations.add(new FieldViolation(field, "operational không được âm"));
        }
        if (available != null && available < 0) {
            violations.add(new FieldViolation(field, "available không được âm"));
        }

        if (total != null && operational != null && operational > total) {
            violations.add(new FieldViolation(field, "operational không được vượt quá total"));
        }
        if (operational != null && available != null && available > operational) {
            violations.add(new FieldViolation(field, "available không được vượt quá operational"));
        }
        if (total != null && available != null && available > total) {
            violations.add(new FieldViolation(field, "available không được vượt quá total"));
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
