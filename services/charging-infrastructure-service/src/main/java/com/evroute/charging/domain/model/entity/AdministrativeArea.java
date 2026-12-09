package com.evroute.charging.domain.model.entity;

import java.util.Objects;

public record AdministrativeArea(
        int id,
        String code,
        String name,
        String cityName,
        String areaType,
        boolean active
) {

    public AdministrativeArea {
        Objects.requireNonNull(code, "code must not be null");
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(cityName, "cityName must not be null");
    }
}
