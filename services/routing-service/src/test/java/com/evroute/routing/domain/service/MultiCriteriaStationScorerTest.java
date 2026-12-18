package com.evroute.routing.domain.service;

import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.AvailabilityFreshness;
import com.evroute.routing.domain.enums.AvailabilityState;
import com.evroute.routing.domain.enums.CriterionDataStatus;
import com.evroute.routing.domain.enums.OpeningStatus;
import com.evroute.routing.domain.enums.RankingCriterion;
import com.evroute.routing.domain.enums.RankingPriorityPreset;
import com.evroute.routing.domain.enums.ServicePriceType;
import com.evroute.routing.domain.enums.StationStatus;
import com.evroute.routing.domain.model.projection.EvaluatedStationCandidate;
import com.evroute.routing.domain.model.projection.RankedStationRoute;
import com.evroute.routing.domain.model.projection.StationReadCandidate;
import com.evroute.routing.domain.model.valueobject.CriterionScore;
import com.evroute.routing.domain.model.valueobject.RankingWeights;
import com.evroute.routing.domain.model.valueobject.ResolvedEffectivePrice;
import com.evroute.routing.domain.model.valueobject.RouteSummary;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class MultiCriteriaStationScorerTest {

    private final MultiCriteriaStationScorer scorer = new MultiCriteriaStationScorer();

    @Test
    void rank_shouldChangeWinnerDynamicallyAccordingToPriorityPreset() {
        EvaluatedStationCandidate nearestSlowExpensive = buildEvaluated(
                "Trạm Gần", 600.0, 60.0, "5500", "22", 1, AvailabilityFreshness.FRESH
        );
        EvaluatedStationCandidate fartherCheapFast = buildEvaluated(
                "Trạm Rẻ Mạnh Trống", 3000.0, 260.0, "3200", "180", 8, AvailabilityFreshness.FRESH
        );

        List<RankedStationRoute> byNearest = scorer.rank(
                List.of(nearestSlowExpensive, fartherCheapFast),
                RankingWeights.forPreset(RankingPriorityPreset.NEAREST)
        );
        List<RankedStationRoute> byHighestPower = scorer.rank(
                List.of(nearestSlowExpensive, fartherCheapFast),
                RankingWeights.forPreset(RankingPriorityPreset.HIGHEST_POWER)
        );
        List<RankedStationRoute> byMostAvailable = scorer.rank(
                List.of(nearestSlowExpensive, fartherCheapFast),
                RankingWeights.forPreset(RankingPriorityPreset.MOST_AVAILABLE)
        );

        assertThat(byNearest.getFirst().evaluatedCandidate().candidate().name()).isEqualTo("Trạm Gần");
        assertThat(byHighestPower.getFirst().evaluatedCandidate().candidate().name()).isEqualTo("Trạm Rẻ Mạnh Trống");
        assertThat(byMostAvailable.getFirst().evaluatedCandidate().candidate().name()).isEqualTo("Trạm Rẻ Mạnh Trống");
        assertThat(byNearest.getFirst().rank()).isEqualTo(1);
        assertThat(byNearest.get(1).rank()).isEqualTo(2);
    }

    @Test
    void rank_shouldAssignNeutralScoreAndUnknownDataStatusForMissingFields() {
        EvaluatedStationCandidate unknownStation = buildEvaluated(
                "Trạm Thiếu Dữ Liệu", 1000.0, 120.0, null, null, null, AvailabilityFreshness.UNKNOWN
        );

        List<RankedStationRoute> ranked = scorer.rank(
                List.of(unknownStation),
                RankingWeights.forPreset(RankingPriorityPreset.BALANCED)
        );

        assertThat(ranked).hasSize(1);
        List<CriterionScore> breakdown = ranked.getFirst().scoreBreakdown();
        assertThat(breakdown).hasSize(5);

        CriterionScore priceScore = breakdown.stream()
                .filter(s -> s.criterion() == RankingCriterion.PRICE)
                .findFirst().orElseThrow();
        CriterionScore availabilityScore = breakdown.stream()
                .filter(s -> s.criterion() == RankingCriterion.AVAILABILITY)
                .findFirst().orElseThrow();

        assertThat(priceScore.dataStatus()).isEqualTo(CriterionDataStatus.UNKNOWN);
        assertThat(priceScore.rawValue()).isNull();
        assertThat(priceScore.normalizedScore()).isCloseTo(0.5, within(1e-6));
        assertThat(availabilityScore.dataStatus()).isEqualTo(CriterionDataStatus.UNKNOWN);
        assertThat(availabilityScore.rawValue()).isNull();
    }

    @Test
    void rankingWeights_shouldNormalizeCustomWeightsToSumOne() {
        RankingWeights custom = RankingWeights.resolve(
                RankingPriorityPreset.CUSTOM,
                new RankingWeights(0.4, 0.4, 0.2, 0.6, 0.4)
        );

        double sum = custom.distance() + custom.travelTime() + custom.price() + custom.power() + custom.availability();
        assertThat(sum).isCloseTo(1.0, within(1e-9));
        assertThat(custom.power()).isCloseTo(0.3, within(1e-9));
    }

    private static EvaluatedStationCandidate buildEvaluated(
            String name,
            double distanceMeters,
            double durationSeconds,
            String priceAmount,
            String powerKw,
            Integer availablePorts,
            AvailabilityFreshness freshness
    ) {
        StationReadCandidate raw = new StationReadCandidate(
                UUID.randomUUID(),
                name,
                "Hà Nội",
                new GeoPoint(21.0285, 105.8541),
                StationStatus.ACTIVE,
                true,
                "Asia/Ho_Chi_Minh",
                List.of(),
                List.of(),
                List.of(),
                powerKw != null ? new BigDecimal(powerKw) : null,
                true,
                List.of(),
                List.of(),
                12345L,
                15.0,
                availablePorts != null ? AvailabilityState.AVAILABLE : AvailabilityState.UNKNOWN,
                availablePorts,
                availablePorts,
                null,
                null,
                freshness == AvailabilityFreshness.FRESH ? Instant.parse("2026-12-14T07:00:00Z") : null
        );
        ResolvedEffectivePrice price = priceAmount != null
                ? new ResolvedEffectivePrice(ServicePriceType.PER_KWH, new BigDecimal(priceAmount), "VND")
                : null;

        return new EvaluatedStationCandidate(
                raw,
                OpeningStatus.OPEN,
                price,
                freshness == AvailabilityFreshness.FRESH ? AvailabilityState.AVAILABLE : AvailabilityState.UNKNOWN,
                freshness,
                new RouteSummary(distanceMeters, durationSeconds, 12)
        );
    }
}
