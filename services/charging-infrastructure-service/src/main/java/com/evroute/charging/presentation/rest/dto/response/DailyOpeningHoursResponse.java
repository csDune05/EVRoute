package com.evroute.charging.presentation.rest.dto.response;

import com.evroute.charging.domain.enums.DayOfWeekCode;

import java.util.List;

public record DailyOpeningHoursResponse(
        DayOfWeekCode dayOfWeek,
        List<OpeningPeriodResponse> periods
) {
}
