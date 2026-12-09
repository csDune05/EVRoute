package com.evroute.charging.domain.enums;

import java.time.DayOfWeek;

public enum DayOfWeekCode {
    MONDAY,
    TUESDAY,
    WEDNESDAY,
    THURSDAY,
    FRIDAY,
    SATURDAY,
    SUNDAY;

    public static DayOfWeekCode fromJavaDayOfWeek(DayOfWeek dayOfWeek) {
        return switch (dayOfWeek) {
            case MONDAY -> MONDAY;
            case TUESDAY -> TUESDAY;
            case WEDNESDAY -> WEDNESDAY;
            case THURSDAY -> THURSDAY;
            case FRIDAY -> FRIDAY;
            case SATURDAY -> SATURDAY;
            case SUNDAY -> SUNDAY;
        };
    }

    public DayOfWeekCode previousDay() {
        DayOfWeekCode[] values = values();
        int prevIndex = (ordinal() - 1 + values.length) % values.length;
        return values[prevIndex];
    }
}
