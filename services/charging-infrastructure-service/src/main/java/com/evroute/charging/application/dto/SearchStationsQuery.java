package com.evroute.charging.application.dto;

import com.evroute.charging.common.constants.ChargingQueryLimits;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.error.FieldViolation;
import com.evroute.charging.domain.model.valueobject.StationFilterCriteria;
import com.evroute.charging.domain.model.valueobject.StationSort;

import java.util.ArrayList;
import java.util.List;

public record SearchStationsQuery(
        StationFilterCriteria criteria,
        StationSort sort,
        int page,
        int size
) {

    public SearchStationsQuery {
        criteria = criteria == null ? StationFilterCriteria.builder().build() : criteria;
        sort = sort == null ? StationSort.DEFAULT : sort;

        List<FieldViolation> violations = new ArrayList<>();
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
