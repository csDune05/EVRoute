package com.evroute.charging.domain.model.valueobject;

import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.error.FieldViolation;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record StationAvailabilityPatchSpec(
        Instant observedAt,
        List<ChargingAvailabilityPatch> charging,
        List<SwapAvailabilityPatch> batterySwap
) {

    public StationAvailabilityPatchSpec {
        charging = charging == null ? List.of() : List.copyOf(charging);
        batterySwap = batterySwap == null ? List.of() : List.copyOf(batterySwap);

        List<FieldViolation> violations = new ArrayList<>();
        if (charging.isEmpty() && batterySwap.isEmpty()) {
            violations.add(new FieldViolation(
                    "availability",
                    "phải có ít nhất một phần tử trong charging hoặc batterySwap"
            ));
        }

        checkDuplicateIds(
                charging.stream().map(ChargingAvailabilityPatch::capabilityId).toList(),
                "charging",
                violations
        );
        checkDuplicateIds(
                batterySwap.stream().map(SwapAvailabilityPatch::capabilityId).toList(),
                "batterySwap",
                violations
        );

        if (!violations.isEmpty()) {
            throw DomainException.invalidFields(violations);
        }
    }

    private static void checkDuplicateIds(
            List<UUID> ids,
            String field,
            List<FieldViolation> violations
    ) {
        Set<UUID> seen = new HashSet<>();
        for (UUID id : ids) {
            if (!seen.add(id)) {
                violations.add(new FieldViolation(field, "trùng lặp capabilityId '" + id + "'"));
            }
        }
    }
}
