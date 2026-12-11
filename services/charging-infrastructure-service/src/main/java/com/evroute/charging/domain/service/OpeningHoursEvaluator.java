package com.evroute.charging.domain.service;

import com.evroute.charging.common.constants.GeoConstants;
import com.evroute.charging.domain.enums.DayOfWeekCode;
import com.evroute.charging.domain.enums.OpeningPeriodType;
import com.evroute.charging.domain.enums.OpeningStatus;
import com.evroute.charging.domain.model.valueobject.DailyOpeningHours;
import com.evroute.charging.domain.model.valueobject.OpeningPeriod;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class OpeningHoursEvaluator {

    private static final ZoneId FALLBACK_ZONE = ZoneId.of(GeoConstants.DEFAULT_TIMEZONE);

    public OpeningStatus evaluate(
            List<DailyOpeningHours> schedule,
            String timezone,
            Instant evaluationTime
    ) {
        Objects.requireNonNull(evaluationTime, "evaluationTime must not be null");
        if (schedule == null || schedule.isEmpty()) {
            return OpeningStatus.UNKNOWN;
        }

        Map<DayOfWeekCode, List<OpeningPeriod>> byDay = indexPeriodsByDay(schedule);
        if (byDay.isEmpty()) {
            return OpeningStatus.UNKNOWN;
        }

        ZonedDateTime localDateTime = evaluationTime.atZone(resolveZoneId(timezone));
        DayOfWeekCode today = DayOfWeekCode.fromJavaDayOfWeek(localDateTime.getDayOfWeek());
        DayOfWeekCode yesterday = today.previousDay();
        LocalTime localTime = localDateTime.toLocalTime();

        if (isOpenFromOvernightPreviousDay(byDay.getOrDefault(yesterday, List.of()), localTime)) {
            return OpeningStatus.OPEN;
        }
        if (isOpenToday(byDay.getOrDefault(today, List.of()), localTime)) {
            return OpeningStatus.OPEN;
        }

        return OpeningStatus.CLOSED;
    }

    public static ZoneId resolveZoneId(String timezone) {
        if (timezone == null || timezone.isBlank()) {
            return FALLBACK_ZONE;
        }

        try {
            return ZoneId.of(timezone.trim());
        } catch (DateTimeException ex) {
            return FALLBACK_ZONE;
        }
    }

    private static Map<DayOfWeekCode, List<OpeningPeriod>> indexPeriodsByDay(List<DailyOpeningHours> schedule) {
        Map<DayOfWeekCode, List<OpeningPeriod>> byDay = new EnumMap<>(DayOfWeekCode.class);
        for (DailyOpeningHours daily : schedule) {
            if (daily != null && !daily.periods().isEmpty()) {
                byDay.put(daily.dayOfWeek(), daily.periods());
            }
        }

        return byDay;
    }

    private static boolean isOpenFromOvernightPreviousDay(List<OpeningPeriod> yesterdayPeriods, LocalTime localTime) {
        for (OpeningPeriod period : yesterdayPeriods) {
            if (period.type() == OpeningPeriodType.TIME_RANGE
                    && period.opensAt().isAfter(period.closesAt())
                    && localTime.isBefore(period.closesAt())) {
                return true;
            }
        }

        return false;
    }

    private static boolean isOpenToday(List<OpeningPeriod> todayPeriods, LocalTime localTime) {
        for (OpeningPeriod period : todayPeriods) {
            if (period.type() == OpeningPeriodType.OPEN_24_HOURS) {
                return true;
            }
            if (period.type() == OpeningPeriodType.TIME_RANGE && matchesTodayRange(period, localTime)) {
                return true;
            }
        }

        return false;
    }

    private static boolean matchesTodayRange(OpeningPeriod period, LocalTime localTime) {
        LocalTime opensAt = period.opensAt();
        LocalTime closesAt = period.closesAt();

        if (opensAt.isBefore(closesAt)) {
            return !localTime.isBefore(opensAt) && localTime.isBefore(closesAt);
        }

        return !localTime.isBefore(opensAt);
    }
}
