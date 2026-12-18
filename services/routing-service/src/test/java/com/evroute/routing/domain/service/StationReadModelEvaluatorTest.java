package com.evroute.routing.domain.service;

import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.AvailabilityFreshness;
import com.evroute.routing.domain.enums.AvailabilityState;
import com.evroute.routing.domain.enums.OpeningStatus;
import com.evroute.routing.domain.enums.ServicePriceType;
import com.evroute.routing.domain.enums.StationStatus;
import com.evroute.routing.domain.model.projection.StationReadCandidate;
import com.evroute.routing.domain.model.valueobject.OpeningPeriodRule;
import com.evroute.routing.domain.model.valueobject.PriceRule;
import com.evroute.routing.domain.model.valueobject.ResolvedEffectivePrice;
import com.evroute.routing.domain.model.valueobject.StationCandidateFilter;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class StationReadModelEvaluatorTest {

    private final StationReadModelEvaluator evaluator = new StationReadModelEvaluator();

    @Test
    void evaluateOpeningStatus_shouldSupportOvernightSpilloverFromPreviousDay() {
        // 2026-12-14 is Monday; 01:30 Asia/Ho_Chi_Minh = 2026-12-13T18:30:00Z
        Instant monday0130Local = Instant.parse("2026-12-13T18:30:00Z");
        List<OpeningPeriodRule> periods = List.of(
                new OpeningPeriodRule("SUN", 1, "INTERVAL", LocalTime.of(22, 0), LocalTime.of(6, 0)),
                new OpeningPeriodRule("MON", 1, "INTERVAL", LocalTime.of(8, 0), LocalTime.of(17, 0))
        );

        OpeningStatus status = evaluator.evaluateOpeningStatus(true, "Asia/Ho_Chi_Minh", periods, monday0130Local);

        assertThat(status).isEqualTo(OpeningStatus.OPEN);
    }

    @Test
    void evaluateOpeningStatus_shouldReturnUnknown_whenHoursUnknown() {
        OpeningStatus status = evaluator.evaluateOpeningStatus(
                false,
                "Asia/Ho_Chi_Minh",
                List.of(),
                Instant.parse("2026-12-14T07:00:00Z")
        );

        assertThat(status).isEqualTo(OpeningStatus.UNKNOWN);
    }

    @Test
    void resolveEffectivePrice_shouldMatchOvernightWindowAndSkipIdleFeeByDefault() {
        // 23:00 Asia/Ho_Chi_Minh = 16:00 UTC
        Instant local2300 = Instant.parse("2026-12-14T16:00:00Z");
        List<PriceRule> rules = List.of(
                new PriceRule(ServicePriceType.IDLE_FEE, new BigDecimal("1000"), "VND", null, null),
                new PriceRule(ServicePriceType.PER_KWH, new BigDecimal("4200"), "VND", LocalTime.of(6, 0), LocalTime.of(22, 0)),
                new PriceRule(ServicePriceType.PER_KWH, new BigDecimal("3100"), "VND", LocalTime.of(22, 0), LocalTime.of(6, 0))
        );

        ResolvedEffectivePrice price = evaluator.resolveEffectivePrice(rules, null, "Asia/Ho_Chi_Minh", local2300);

        assertThat(price).isNotNull();
        assertThat(price.priceType()).isEqualTo(ServicePriceType.PER_KWH);
        assertThat(price.amount()).isEqualByComparingTo(new BigDecimal("3100"));
    }

    @Test
    void evaluateAvailabilityFreshness_shouldMarkStalePastTtlAndDowngradeStateToUnknown() {
        Instant now = Instant.parse("2026-12-14T07:00:00Z");
        Duration ttl = Duration.ofMinutes(15);

        AvailabilityFreshness fresh = evaluator.evaluateAvailabilityFreshness(now.minusSeconds(600), now, ttl);
        AvailabilityFreshness stale = evaluator.evaluateAvailabilityFreshness(now.minusSeconds(1200), now, ttl);
        AvailabilityFreshness unknown = evaluator.evaluateAvailabilityFreshness(null, now, ttl);

        assertThat(fresh).isEqualTo(AvailabilityFreshness.FRESH);
        assertThat(stale).isEqualTo(AvailabilityFreshness.STALE);
        assertThat(unknown).isEqualTo(AvailabilityFreshness.UNKNOWN);
        assertThat(evaluator.evaluateEffectiveAvailabilityState(AvailabilityState.AVAILABLE, stale))
                .isEqualTo(AvailabilityState.UNKNOWN);
        assertThat(evaluator.evaluateEffectiveAvailabilityState(AvailabilityState.AVAILABLE, fresh))
                .isEqualTo(AvailabilityState.AVAILABLE);
    }

    @Test
    void matchesEvaluatedFilters_shouldEnforcePriceAndMinAvailablePorts() {
        StationReadCandidate candidate = new StationReadCandidate(
                UUID.randomUUID(), "Trạm A", "Hà Nội", new GeoPoint(21.02, 105.85), StationStatus.ACTIVE,
                true, "Asia/Ho_Chi_Minh", List.of(), List.of(), List.of(), new BigDecimal("120"),
                true, List.of(), List.of(), 100L, 10.0,
                AvailabilityState.AVAILABLE, 4, 2, null, null, Instant.parse("2026-12-14T06:55:00Z")
        );
        ResolvedEffectivePrice price = new ResolvedEffectivePrice(
                ServicePriceType.PER_KWH,
                new BigDecimal("3858"),
                "VND"
        );
        StationCandidateFilter strictFilter = new StationCandidateFilter(
                List.of(), List.of(), List.of(), null,
                ServicePriceType.PER_KWH, new BigDecimal("4000"),
                true, false, true, 2, true, false
        );

        assertThat(evaluator.matchesEvaluatedFilters(
                candidate, OpeningStatus.OPEN, price, AvailabilityFreshness.FRESH, strictFilter
        )).isTrue();
        assertThat(evaluator.matchesEvaluatedFilters(
                candidate, OpeningStatus.OPEN, price, AvailabilityFreshness.STALE, strictFilter
        )).isFalse();
    }
}
