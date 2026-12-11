package com.evroute.charging.domain.model.valueobject;

import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.error.FieldViolation;
import com.evroute.charging.domain.enums.ServicePriceType;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public record ServicePriceWriteSpec(
        ServicePriceType priceType,
        Money money,
        LocalTime startTime,
        LocalTime endTime,
        String description
) {

    public ServicePriceWriteSpec {
        description = normalizeOptional(description);

        List<FieldViolation> violations = new ArrayList<>();

        if (priceType == null) {
            violations.add(new FieldViolation("priceType", "không được để trống"));
        }
        if (money == null) {
            violations.add(new FieldViolation("money", "không được để trống"));
        }
        if ((startTime == null) != (endTime == null)) {
            violations.add(new FieldViolation(
                    "timeWindow",
                    "startTime và endTime phải cùng null hoặc cùng khác null"
            ));
        }
        if (description != null && description.length() > 255) {
            violations.add(new FieldViolation("description", "không được vượt quá 255 ký tự"));
        }

        if (!violations.isEmpty()) {
            throw DomainException.invalidFields(violations);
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
