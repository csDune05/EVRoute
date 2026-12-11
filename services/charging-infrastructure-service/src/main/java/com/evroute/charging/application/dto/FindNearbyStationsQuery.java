package com.evroute.charging.application.dto;

import com.evroute.charging.common.constants.ChargingQueryLimits;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.error.FieldViolation;
import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.domain.model.valueobject.StationFilterCriteria;

import java.util.ArrayList;
import java.util.List;

public record FindNearbyStationsQuery(
        GeoPoint origin,
        int radiusMeters,
        StationFilterCriteria criteria,
        int page,
        int size
) {

    public FindNearbyStationsQuery {
        criteria = criteria == null ? StationFilterCriteria.builder().build() : criteria;

        List<FieldViolation> violations = new ArrayList<>();
        if (origin == null) {
            violations.add(new FieldViolation("origin", "tọa độ trung tâm là bắt buộc"));
        }
        if (radiusMeters < ChargingQueryLimits.MIN_NEARBY_RADIUS_METERS
                || radiusMeters > ChargingQueryLimits.MAX_NEARBY_RADIUS_METERS) {
            violations.add(new FieldViolation(
                    "radiusMeters",
                    "phải nằm trong khoảng [" + ChargingQueryLimits.MIN_NEARBY_RADIUS_METERS
                            + ", " + ChargingQueryLimits.MAX_NEARBY_RADIUS_METERS + "]"
            ));
        }
        if (page < 0) {
            violations.add(new FieldViolation("page", "phải lớn hơn hoặc bằng 0"));
        }
        if (size < ChargingQueryLimits.MIN_PAGE_SIZE || size > ChargingQueryLimits.MAX_PAGE_SIZE) {
            violations.add(new FieldViolation(
                    "size",
                    "phải nằm trong khoảng [" + ChargingQueryLimits.MIN_PAGE_SIZE
                            + ", " + ChargingQueryLimits.MAX_PAGE_SIZE + "]"
            ));
        }

        if (!violations.isEmpty()) {
            throw DomainException.invalidFields(violations);
        }
    }
}
