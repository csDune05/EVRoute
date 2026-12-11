package com.evroute.charging.domain.service;

import com.evroute.charging.domain.enums.AvailabilityFreshness;
import com.evroute.charging.domain.enums.AvailabilityState;
import com.evroute.charging.domain.enums.StationServiceStatus;
import com.evroute.charging.domain.enums.StationStatus;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AvailabilityEvaluatorTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:15:00Z");

    private final AvailabilityEvaluator evaluator = new AvailabilityEvaluator(Duration.ofMinutes(15));

    @Test
    void evaluateFreshness_shouldDistinguishFreshStaleAndUnknown() {
        assertThat(evaluator.evaluateFreshness(null, NOW)).isEqualTo(AvailabilityFreshness.UNKNOWN);
        assertThat(evaluator.evaluateFreshness(Instant.parse("2026-12-01T10:05:00Z"), NOW))
                .isEqualTo(AvailabilityFreshness.FRESH);
        assertThat(evaluator.evaluateFreshness(Instant.parse("2026-12-01T10:00:00Z"), NOW))
                .isEqualTo(AvailabilityFreshness.FRESH);
        assertThat(evaluator.evaluateFreshness(Instant.parse("2026-12-01T09:59:59Z"), NOW))
                .isEqualTo(AvailabilityFreshness.STALE);
    }

    @Test
    void evaluateCapabilityState_shouldNeverTreatNullOrStaleAsZeroOrAvailable() {
        assertThat(evaluator.evaluateCapabilityState(
                StationServiceStatus.OPERATIONAL,
                4,
                null,
                AvailabilityFreshness.UNKNOWN
        )).isEqualTo(AvailabilityState.UNKNOWN);

        assertThat(evaluator.evaluateCapabilityState(
                StationServiceStatus.OPERATIONAL,
                4,
                2,
                AvailabilityFreshness.STALE
        )).isEqualTo(AvailabilityState.UNKNOWN);

        assertThat(evaluator.evaluateCapabilityState(
                StationServiceStatus.OPERATIONAL,
                4,
                0,
                AvailabilityFreshness.FRESH
        )).isEqualTo(AvailabilityState.FULL);

        assertThat(evaluator.evaluateCapabilityState(
                StationServiceStatus.OPERATIONAL,
                4,
                2,
                AvailabilityFreshness.FRESH
        )).isEqualTo(AvailabilityState.AVAILABLE);

        assertThat(evaluator.evaluateCapabilityState(
                StationServiceStatus.MAINTENANCE,
                4,
                2,
                AvailabilityFreshness.FRESH
        )).isEqualTo(AvailabilityState.UNAVAILABLE);
    }

    @Test
    void rollupStationAndServiceState_shouldFollowPriorityRules() {
        assertThat(evaluator.rollupServiceState(
                StationServiceStatus.OPERATIONAL,
                List.of(AvailabilityState.FULL, AvailabilityState.AVAILABLE)
        )).isEqualTo(AvailabilityState.AVAILABLE);

        assertThat(evaluator.rollupServiceState(
                StationServiceStatus.OPERATIONAL,
                List.of(AvailabilityState.FULL, AvailabilityState.UNKNOWN)
        )).isEqualTo(AvailabilityState.UNKNOWN);

        assertThat(evaluator.rollupServiceState(
                StationServiceStatus.OPERATIONAL,
                List.of(AvailabilityState.FULL, AvailabilityState.UNAVAILABLE)
        )).isEqualTo(AvailabilityState.FULL);

        assertThat(evaluator.rollupStationState(
                StationStatus.TEMPORARILY_CLOSED,
                List.of(AvailabilityState.AVAILABLE)
        )).isEqualTo(AvailabilityState.UNAVAILABLE);
    }
}
