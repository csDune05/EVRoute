package com.evroute.charging.application.dto;

import com.evroute.charging.common.constants.ChargingQueryLimits;
import com.evroute.charging.common.error.DomainException;

public record ListAdministrativeAreasQuery(
        String cityName,
        boolean activeOnly
) {

    public ListAdministrativeAreasQuery {
        if (cityName != null) {
            String trimmed = cityName.trim();
            if (trimmed.isEmpty() || trimmed.length() > ChargingQueryLimits.MAX_CITY_NAME_LENGTH) {
                throw DomainException.invalidField(
                        "cityName",
                        "không được rỗng và tối đa 100 ký tự"
                );
            }
            cityName = trimmed;
        }
    }
}
