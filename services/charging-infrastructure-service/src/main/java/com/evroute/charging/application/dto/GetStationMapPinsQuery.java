package com.evroute.charging.application.dto;

import com.evroute.charging.common.constants.ChargingQueryLimits;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.model.valueobject.StationFilterCriteria;

public record GetStationMapPinsQuery(
        StationFilterCriteria criteria,
        int limit
) {

    public GetStationMapPinsQuery {
        criteria = criteria == null ? StationFilterCriteria.builder().build() : criteria;

        if (limit < ChargingQueryLimits.MIN_MAP_PINS_LIMIT || limit > ChargingQueryLimits.MAX_MAP_PINS_LIMIT) {
            throw DomainException.invalidField(
                    "limit",
                    "phải nằm trong khoảng [" + ChargingQueryLimits.MIN_MAP_PINS_LIMIT
                            + ", " + ChargingQueryLimits.MAX_MAP_PINS_LIMIT + "]"
            );
        }
    }
}
