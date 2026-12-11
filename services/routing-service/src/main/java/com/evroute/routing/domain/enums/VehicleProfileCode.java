package com.evroute.routing.domain.enums;

import com.evroute.routing.common.error.DomainException;

import java.util.Locale;

public enum VehicleProfileCode {

    CAR,
    MOTORCYCLE;

    public static VehicleProfileCode fromCode(String rawCode) {
        if (rawCode == null || rawCode.isBlank()) {
            throw DomainException.invalidField("vehicleProfile", "không được để trống");
        }

        String normalized = rawCode.trim().toUpperCase(Locale.ROOT);
        for (VehicleProfileCode value : values()) {
            if (value.name().equals(normalized)) {
                return value;
            }
        }

        throw DomainException.invalidField(
                "vehicleProfile",
                "hồ sơ phương tiện không hợp lệ; chỉ chấp nhận: CAR, MOTORCYCLE"
        );
    }
}
