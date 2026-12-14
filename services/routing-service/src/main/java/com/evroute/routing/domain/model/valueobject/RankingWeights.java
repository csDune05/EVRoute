package com.evroute.routing.domain.model.valueobject;

import com.evroute.routing.common.error.DomainException;
import com.evroute.routing.domain.enums.RankingCriterion;
import com.evroute.routing.domain.enums.RankingPriorityPreset;

public record RankingWeights(
        double distance,
        double travelTime,
        double price,
        double power,
        double availability
) {

    public RankingWeights {
        validateWeight("ranking.weights.distance", distance);
        validateWeight("ranking.weights.travelTime", travelTime);
        validateWeight("ranking.weights.price", price);
        validateWeight("ranking.weights.power", power);
        validateWeight("ranking.weights.availability", availability);

        double total = distance + travelTime + price + power + availability;
        if (!Double.isFinite(total) || total <= 0.0) {
            throw DomainException.invalidField("ranking.weights", "phải có ít nhất một trọng số lớn hơn 0");
        }
    }

    public static RankingWeights forPreset(RankingPriorityPreset preset) {
        RankingPriorityPreset effective = preset == null ? RankingPriorityPreset.BALANCED : preset;

        return switch (effective) {
            case BALANCED -> new RankingWeights(0.25, 0.30, 0.15, 0.15, 0.15);
            case NEAREST -> new RankingWeights(0.55, 0.25, 0.05, 0.05, 0.10);
            case FASTEST_ARRIVAL -> new RankingWeights(0.20, 0.55, 0.05, 0.10, 0.10);
            case CHEAPEST -> new RankingWeights(0.10, 0.15, 0.55, 0.10, 0.10);
            case HIGHEST_POWER -> new RankingWeights(0.10, 0.15, 0.10, 0.55, 0.10);
            case MOST_AVAILABLE -> new RankingWeights(0.10, 0.20, 0.10, 0.10, 0.50);
            case CUSTOM -> throw DomainException.invalidField(
                    "ranking.weights",
                    "bắt buộc cung cấp trọng số khi priorityPreset = CUSTOM"
            );
        };
    }

    public static RankingWeights resolve(RankingPriorityPreset preset, RankingWeights customWeights) {
        if (preset == RankingPriorityPreset.CUSTOM) {
            if (customWeights == null) {
                throw DomainException.invalidField(
                        "ranking.weights",
                        "bắt buộc cung cấp trọng số khi priorityPreset = CUSTOM"
                );
            }
            return customWeights.normalize();
        }
        if (customWeights != null && preset == null) {
            return customWeights.normalize();
        }

        return forPreset(preset).normalize();
    }

    public RankingWeights normalize() {
        double sum = distance + travelTime + price + power + availability;

        return new RankingWeights(
                distance / sum,
                travelTime / sum,
                price / sum,
                power / sum,
                availability / sum
        );
    }

    public double weightFor(RankingCriterion criterion) {
        return switch (criterion) {
            case DISTANCE -> distance;
            case TRAVEL_TIME -> travelTime;
            case PRICE -> price;
            case POWER -> power;
            case AVAILABILITY -> availability;
        };
    }

    private static void validateWeight(String field, double value) {
        if (!Double.isFinite(value) || value < 0.0 || value > 1.0) {
            throw DomainException.invalidField(field, "phải nằm trong khoảng [0, 1]");
        }
    }
}
