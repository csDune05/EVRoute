package com.evroute.charging.domain.model.valueobject;

import com.evroute.charging.domain.enums.DayOfWeekCode;

import java.util.List;
import java.util.Objects;

public record DailyOpeningHours(
        DayOfWeekCode dayOfWeek,
        List<OpeningPeriod> periods
) {

    public DailyOpeningHours {
        Objects.requireNonNull(dayOfWeek, "dayOfWeek must not be null");
        periods = periods == null ? List.of() : List.copyOf(periods);
    }
}
