package com.evroute.charging.domain.model.projection;

import java.util.Objects;

public record AdministrativeAreaSummary(
        int id,
        String code,
        String name,
        String cityName,
        String areaType
) {

    public AdministrativeAreaSummary {
        Objects.requireNonNull(code, "code must not be null");
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(cityName, "cityName must not be null");
    }
}
