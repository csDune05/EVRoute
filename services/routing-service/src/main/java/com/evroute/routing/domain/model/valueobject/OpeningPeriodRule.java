package com.evroute.routing.domain.model.valueobject;

import java.time.LocalTime;

public record OpeningPeriodRule(
        String dayOfWeek,
        int periodNumber,
        String type,
        LocalTime opensAt,
        LocalTime closesAt
) {
}
