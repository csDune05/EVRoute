package com.evroute.charging.domain.service;

import com.evroute.charging.domain.enums.DayOfWeekCode;
import com.evroute.charging.domain.enums.OpeningPeriodType;
import com.evroute.charging.domain.enums.OpeningStatus;
import com.evroute.charging.domain.model.valueobject.DailyOpeningHours;
import com.evroute.charging.domain.model.valueobject.OpeningPeriod;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OpeningHoursEvaluatorTest {

    private static final String HANOI_TZ = "Asia/Ho_Chi_Minh";

    private final OpeningHoursEvaluator evaluator = new OpeningHoursEvaluator();

    @Test
    void evaluate_shouldReturnUnknown_whenScheduleIsEmpty() {
        Instant now = Instant.parse("2026-12-01T03:00:00Z");

        OpeningStatus status = evaluator.evaluate(List.of(), HANOI_TZ, now);

        assertThat(status).isEqualTo(OpeningStatus.UNKNOWN);
    }

    @Test
    void evaluate_shouldReturnOpen_whenDayIsOpen24Hours() {
        List<DailyOpeningHours> schedule = List.of(
                new DailyOpeningHours(
                        DayOfWeekCode.TUESDAY,
                        List.of(new OpeningPeriod(1, OpeningPeriodType.OPEN_24_HOURS, null, null))
                )
        );

        OpeningStatus status = evaluator.evaluate(schedule, HANOI_TZ, Instant.parse("2026-12-01T03:00:00Z"));

        assertThat(status).isEqualTo(OpeningStatus.OPEN);
    }

    @Test
    void evaluate_shouldHandleMultiShiftDayTimeRangesAndExactBoundaries() {
        List<DailyOpeningHours> schedule = List.of(
                new DailyOpeningHours(
                        DayOfWeekCode.TUESDAY,
                        List.of(
                                new OpeningPeriod(1, OpeningPeriodType.TIME_RANGE, LocalTime.of(8, 0), LocalTime.of(12, 0)),
                                new OpeningPeriod(2, OpeningPeriodType.TIME_RANGE, LocalTime.of(13, 30), LocalTime.of(22, 0))
                        )
                )
        );

        assertThat(evaluator.evaluate(schedule, HANOI_TZ, Instant.parse("2026-12-01T01:00:00Z")))
                .isEqualTo(OpeningStatus.OPEN);
        assertThat(evaluator.evaluate(schedule, HANOI_TZ, Instant.parse("2026-12-01T05:00:00Z")))
                .isEqualTo(OpeningStatus.CLOSED);
        assertThat(evaluator.evaluate(schedule, HANOI_TZ, Instant.parse("2026-12-01T07:00:00Z")))
                .isEqualTo(OpeningStatus.OPEN);
    }

    @Test
    void evaluate_shouldMatchOvernightShiftSpillingIntoNextMorning() {
        List<DailyOpeningHours> schedule = List.of(
                new DailyOpeningHours(
                        DayOfWeekCode.MONDAY,
                        List.of(new OpeningPeriod(1, OpeningPeriodType.TIME_RANGE, LocalTime.of(22, 0), LocalTime.of(6, 0)))
                ),
                new DailyOpeningHours(
                        DayOfWeekCode.TUESDAY,
                        List.of(new OpeningPeriod(1, OpeningPeriodType.CLOSED, null, null))
                )
        );

        assertThat(evaluator.evaluate(schedule, HANOI_TZ, Instant.parse("2026-11-30T19:30:00Z")))
                .isEqualTo(OpeningStatus.OPEN);
        assertThat(evaluator.evaluate(schedule, HANOI_TZ, Instant.parse("2026-11-30T23:00:00Z")))
                .isEqualTo(OpeningStatus.CLOSED);
    }
}
