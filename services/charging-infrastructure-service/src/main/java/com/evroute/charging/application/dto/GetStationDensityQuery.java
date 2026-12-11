package com.evroute.charging.application.dto;

import com.evroute.charging.common.constants.ChargingQueryLimits;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.error.FieldViolation;
import com.evroute.charging.common.model.BoundingBox;
import com.evroute.charging.domain.model.valueobject.StationFilterCriteria;

import java.util.ArrayList;
import java.util.List;

public record GetStationDensityQuery(
        BoundingBox boundingBox,
        int cellSizeMeters,
        StationFilterCriteria criteria
) {

    public GetStationDensityQuery {
        List<FieldViolation> violations = new ArrayList<>();
        if (boundingBox == null) {
            violations.add(new FieldViolation("bbox", "tham số bbox là bắt buộc"));
        }
        if (cellSizeMeters < ChargingQueryLimits.MIN_CELL_SIZE_METERS
                || cellSizeMeters > ChargingQueryLimits.MAX_CELL_SIZE_METERS) {
            violations.add(new FieldViolation(
                    "cellSizeMeters",
                    "phải nằm trong khoảng [" + ChargingQueryLimits.MIN_CELL_SIZE_METERS
                            + ", " + ChargingQueryLimits.MAX_CELL_SIZE_METERS + "]"
            ));
        }

        if (!violations.isEmpty()) {
            throw DomainException.invalidFields(violations);
        }

        criteria = criteria == null
                ? StationFilterCriteria.builder().boundingBox(boundingBox).build()
                : criteria;
    }
}
