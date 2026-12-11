package com.evroute.charging.application.dto;

import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.enums.StationStatisticDimension;
import com.evroute.charging.domain.model.valueobject.StationFilterCriteria;

public record GetStationStatisticsQuery(
        StationStatisticDimension groupBy,
        StationFilterCriteria criteria
) {

    public GetStationStatisticsQuery {
        if (groupBy == null) {
            throw DomainException.invalidField("groupBy", "tham số groupBy là bắt buộc");
        }

        criteria = criteria == null ? StationFilterCriteria.builder().build() : criteria;
    }
}
