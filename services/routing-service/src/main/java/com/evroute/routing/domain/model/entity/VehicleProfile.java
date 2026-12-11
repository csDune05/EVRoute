package com.evroute.routing.domain.model.entity;

import com.evroute.routing.common.error.DomainException;
import com.evroute.routing.domain.enums.VehicleProfileCode;

import java.util.Objects;

public record VehicleProfile(
        short id,
        VehicleProfileCode code,
        String name,
        boolean active
) {

    public VehicleProfile {
        if (id <= 0) {
            throw DomainException.invalidField("vehicleProfileId", "phải lớn hơn 0");
        }
        Objects.requireNonNull(code, "code must not be null");
        if (name == null || name.isBlank()) {
            throw DomainException.invalidField("name", "tên hồ sơ phương tiện không được để trống");
        }
        name = name.trim();
    }
}
