package com.evroute.charging.presentation.rest.dto.response;

import com.evroute.charging.domain.enums.OpeningPeriodType;

public record OpeningPeriodResponse(
        int periodNumber,
        OpeningPeriodType type,
        String opensAt,
        String closesAt
) {
}
