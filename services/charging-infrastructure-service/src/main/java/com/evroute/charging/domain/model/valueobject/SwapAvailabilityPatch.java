package com.evroute.charging.domain.model.valueobject;

import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.error.FieldViolation;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record SwapAvailabilityPatch(
        UUID capabilityId,
        Integer operationalSlotCount,
        Integer readyBatteryCount
) {

    public SwapAvailabilityPatch {
        List<FieldViolation> violations = new ArrayList<>();

        if (capabilityId == null) {
            violations.add(new FieldViolation("capabilityId", "không được để trống"));
        }
        if (operationalSlotCount != null && operationalSlotCount < 0) {
            violations.add(new FieldViolation("operationalSlotCount", "không được âm"));
        }
        if (readyBatteryCount != null && readyBatteryCount < 0) {
            violations.add(new FieldViolation("readyBatteryCount", "không được âm"));
        }
        if (operationalSlotCount != null && readyBatteryCount != null
                && readyBatteryCount > operationalSlotCount) {
            violations.add(new FieldViolation(
                    "readyBatteryCount",
                    "không được vượt quá operationalSlotCount"
            ));
        }

        if (!violations.isEmpty()) {
            throw DomainException.invalidFields(violations);
        }
    }
}
