package com.evroute.routing.domain.enums;

import com.evroute.routing.common.error.DomainException;

import java.util.Locale;

public enum StationStatus {

    ACTIVE,
    INACTIVE,
    MAINTENANCE,
    TEMPORARILY_CLOSED;

    public static StationStatus fromCode(String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            throw DomainException.invalidField("status", "trạng thái trạm không được để trống");
        }

        String normalized = rawValue.trim().toUpperCase(Locale.ROOT);
        for (StationStatus value : values()) {
            if (value.name().equals(normalized)) {
                return value;
            }
        }

        throw DomainException.invalidField("status", "trạng thái trạm không hợp lệ: " + rawValue);
    }
}
