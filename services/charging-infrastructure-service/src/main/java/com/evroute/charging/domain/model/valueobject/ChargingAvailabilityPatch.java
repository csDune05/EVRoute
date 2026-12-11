package com.evroute.charging.domain.model.valueobject;

import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.error.FieldViolation;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record ChargingAvailabilityPatch(
        UUID capabilityId,
        Integer operationalPortCount,
        Integer availablePortCount
) {

    public ChargingAvailabilityPatch {
        List<FieldViolation> violations = new ArrayList<>();

        if (capabilityId == null) {
            violations.add(new FieldViolation("capabilityId", "không được để trống"));
        }
        if (operationalPortCount != null && operationalPortCount < 0) {
            violations.add(new FieldViolation("operationalPortCount", "không được âm"));
        }
        if (availablePortCount != null && availablePortCount < 0) {
            violations.add(new FieldViolation("availablePortCount", "không được âm"));
        }
        if (operationalPortCount != null && availablePortCount != null
                && availablePortCount > operationalPortCount) {
            violations.add(new FieldViolation(
                    "availablePortCount",
                    "không được vượt quá operationalPortCount"
            ));
        }

        if (!violations.isEmpty()) {
            throw DomainException.invalidFields(violations);
        }
    }
}
