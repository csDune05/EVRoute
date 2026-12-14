package com.evroute.routing.domain.service;

import com.evroute.routing.domain.enums.CriterionDataStatus;
import com.evroute.routing.domain.enums.RankingCriterion;
import com.evroute.routing.domain.model.projection.EvaluatedStationCandidate;
import com.evroute.routing.domain.model.projection.RankedStationRoute;
import com.evroute.routing.domain.model.valueobject.CriterionScore;
import com.evroute.routing.domain.model.valueobject.RankingWeights;
import com.evroute.routing.domain.service.scoring.AvailabilityScoringCriterion;
import com.evroute.routing.domain.service.scoring.DistanceScoringCriterion;
import com.evroute.routing.domain.service.scoring.PowerScoringCriterion;
import com.evroute.routing.domain.service.scoring.PriceScoringCriterion;
import com.evroute.routing.domain.service.scoring.StationScoringCriterion;
import com.evroute.routing.domain.service.scoring.TravelTimeScoringCriterion;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class MultiCriteriaStationScorer {

    private static final double NEUTRAL_UNKNOWN_SCORE = 0.5;
    private static final double RANGE_EPSILON = 1e-9;

    private final List<StationScoringCriterion> criteria;

    public MultiCriteriaStationScorer() {
        this(List.of(
                new DistanceScoringCriterion(),
                new TravelTimeScoringCriterion(),
                new PriceScoringCriterion(),
                new PowerScoringCriterion(),
                new AvailabilityScoringCriterion()
        ));
    }

    public MultiCriteriaStationScorer(List<StationScoringCriterion> criteria) {
        this.criteria = List.copyOf(criteria);
    }

    public List<RankedStationRoute> rank(
            List<EvaluatedStationCandidate> candidates,
            RankingWeights effectiveWeights
    ) {
        if (candidates == null || candidates.isEmpty()) {
            return List.of();
        }

        Map<RankingCriterion, ValueRange> ranges = computeRanges(candidates);
        List<ScoredEntry> scored = new ArrayList<>(candidates.size());

        for (EvaluatedStationCandidate candidate : candidates) {
            List<CriterionScore> breakdown = new ArrayList<>(criteria.size());
            double totalScore = 0.0;

            for (StationScoringCriterion strategy : criteria) {
                CriterionScore item = scoreCriterion(candidate, strategy, effectiveWeights, ranges.get(strategy.criterion()));
                breakdown.add(item);
                totalScore += item.weightedScore();
            }

            scored.add(new ScoredEntry(candidate, clampUnit(totalScore), breakdown));
        }

        scored.sort(Comparator.comparingDouble(ScoredEntry::totalScore).reversed()
                .thenComparingDouble(e -> e.candidate().route().durationSeconds())
                .thenComparingDouble(e -> e.candidate().route().distanceMeters())
                .thenComparing(e -> e.candidate().candidate().stationId()));

        List<RankedStationRoute> ranked = new ArrayList<>(scored.size());
        for (int i = 0; i < scored.size(); i++) {
            ScoredEntry entry = scored.get(i);
            ranked.add(new RankedStationRoute(
                    i + 1,
                    entry.totalScore(),
                    entry.breakdown(),
                    entry.candidate(),
                    entry.candidate().route(),
                    null
            ));
        }

        return ranked;
    }

    private Map<RankingCriterion, ValueRange> computeRanges(List<EvaluatedStationCandidate> candidates) {
        Map<RankingCriterion, ValueRange> ranges = new EnumMap<>(RankingCriterion.class);

        for (StationScoringCriterion strategy : criteria) {
            double min = Double.POSITIVE_INFINITY;
            double max = Double.NEGATIVE_INFINITY;
            boolean hasKnown = false;

            for (EvaluatedStationCandidate candidate : candidates) {
                Double value = strategy.extractRawValue(candidate);
                if (value != null && Double.isFinite(value)) {
                    min = Math.min(min, value);
                    max = Math.max(max, value);
                    hasKnown = true;
                }
            }

            ranges.put(strategy.criterion(), hasKnown ? new ValueRange(min, max, true) : new ValueRange(0, 0, false));
        }

        return ranges;
    }

    private static CriterionScore scoreCriterion(
            EvaluatedStationCandidate candidate,
            StationScoringCriterion strategy,
            RankingWeights weights,
            ValueRange range
    ) {
        double weight = weights.weightFor(strategy.criterion());
        Double rawValue = strategy.extractRawValue(candidate);

        if (rawValue == null || !Double.isFinite(rawValue) || !range.hasKnown()) {
            return new CriterionScore(
                    strategy.criterion(),
                    weight,
                    null,
                    NEUTRAL_UNKNOWN_SCORE,
                    weight * NEUTRAL_UNKNOWN_SCORE,
                    CriterionDataStatus.UNKNOWN
            );
        }

        double normalized = normalizeValue(rawValue, range, strategy.isHigherBetter());

        return new CriterionScore(
                strategy.criterion(),
                weight,
                rawValue,
                normalized,
                weight * normalized,
                CriterionDataStatus.KNOWN
        );
    }

    private static double normalizeValue(double value, ValueRange range, boolean higherBetter) {
        double span = range.max() - range.min();
        if (span <= RANGE_EPSILON) {
            return 1.0;
        }

        double ratio = higherBetter
                ? (value - range.min()) / span
                : (range.max() - value) / span;

        return clampUnit(ratio);
    }

    private static double clampUnit(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    private record ValueRange(double min, double max, boolean hasKnown) {
    }

    private record ScoredEntry(
            EvaluatedStationCandidate candidate,
            double totalScore,
            List<CriterionScore> breakdown
    ) {
    }
}
