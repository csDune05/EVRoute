import type {
  CriterionScore,
  RankingWeights,
  RouteStep,
  StationCandidateSnapshot,
} from '@/features/routing/types/routing.types';
import { CriterionDataStatus, RankingCriterion } from '@/shared/constants/evEnums';
import {
  formatDistance,
  formatDuration,
  formatPowerKw,
  formatPrice,
} from '@/shared/lib/formatters';

export const DEFAULT_CUSTOM_WEIGHTS: RankingWeights = {
  distance: 0.25,
  travelTime: 0.3,
  price: 0.15,
  power: 0.15,
  availability: 0.15,
};

export interface CompactRouteSegment {
  id: string;
  roadLabel: string;
  distanceMeters: number;
  durationSeconds: number;
  hasBridge: boolean;
  hasTunnel: boolean;
}

/**
 * Normalizes non-negative custom weights so their sum equals 1.0.
 * Falls back to DEFAULT_CUSTOM_WEIGHTS if every weight is 0.
 */
export function normalizeRankingWeights(weights: RankingWeights): RankingWeights {
  const safeDistance = Math.max(0, weights.distance);
  const safeTravelTime = Math.max(0, weights.travelTime);
  const safePrice = Math.max(0, weights.price);
  const safePower = Math.max(0, weights.power);
  const safeAvailability = Math.max(0, weights.availability);

  const sum = safeDistance + safeTravelTime + safePrice + safePower + safeAvailability;
  if (sum <= 0) {
    return { ...DEFAULT_CUSTOM_WEIGHTS };
  }

  return {
    distance: safeDistance / sum,
    travelTime: safeTravelTime / sum,
    price: safePrice / sum,
    power: safePower / sum,
    availability: safeAvailability / sum,
  };
}

export function formatCriterionRawValue(
  score: CriterionScore,
  station?: StationCandidateSnapshot,
): string {
  if (score.dataStatus === CriterionDataStatus.UNKNOWN || score.rawValue === null) {
    return '—';
  }

  switch (score.criterion) {
    case RankingCriterion.DISTANCE:
      return formatDistance(score.rawValue);
    case RankingCriterion.TRAVEL_TIME:
      return formatDuration(score.rawValue);
    case RankingCriterion.PRICE:
      return formatPrice(
        score.rawValue,
        station?.effectivePriceType ?? null,
        station?.effectivePriceCurrency ?? 'VND',
      );
    case RankingCriterion.POWER:
      return formatPowerKw(score.rawValue);
    case RankingCriterion.AVAILABILITY:
      return `${Math.round(score.rawValue)} chỗ trống`;
  }
}

/**
 * Merges consecutive pgRouting edges sharing the same road name into concise turn-by-turn steps.
 */
export function compactRouteSteps(steps: RouteStep[]): CompactRouteSegment[] {
  const result: CompactRouteSegment[] = [];

  for (const step of steps) {
    const roadLabel = step.roadName?.trim() || step.roadRef?.trim() || 'Đường nội bộ';
    const last = result[result.length - 1];

    if (last && last.roadLabel === roadLabel) {
      last.distanceMeters += step.distanceMeters;
      last.durationSeconds += step.durationSeconds;
      last.hasBridge = last.hasBridge || Boolean(step.bridge);
      last.hasTunnel = last.hasTunnel || Boolean(step.tunnel);
    } else {
      result.push({
        id: `${step.sequence}-${step.edgeId}`,
        roadLabel,
        distanceMeters: step.distanceMeters,
        durationSeconds: step.durationSeconds,
        hasBridge: Boolean(step.bridge),
        hasTunnel: Boolean(step.tunnel),
      });
    }
  }

  return result;
}
