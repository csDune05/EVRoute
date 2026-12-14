package com.evroute.routing.domain.enums;

import com.evroute.routing.common.error.DomainException;

import java.util.Locale;

public enum AvailabilityState {

    AVAILABLE,
    FULL,
    UNAVAILABLE,
    UNKNOWN;

    public static AvailabilityState fromCode(String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            return UNKNOWN;
        }

        String normalized = rawValue.trim().toUpperCase(Locale.ROOT);
        for (AvailabilityState value : values()) {
            if (value.name().equals(normalized)) {
                return value;
            }
        }

        throw DomainException.invalidField("overallState", "trạng thái khả dụng không hợp lệ: " + rawValue);
    }
}
