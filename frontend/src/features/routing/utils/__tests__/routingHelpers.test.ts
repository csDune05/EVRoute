import { describe, expect, it } from 'vitest';

import type { CriterionScore, RouteStep } from '@/features/routing/types/routing.types';
import {
  compactRouteSteps,
  DEFAULT_CUSTOM_WEIGHTS,
  formatCriterionRawValue,
  normalizeRankingWeights,
} from '@/features/routing/utils/routingHelpers';

describe('routingHelpers', () => {
  it('normalizes arbitrary non-negative weights to sum to 1.0', () => {
    const normalized = normalizeRankingWeights({
      distance: 1,
      travelTime: 1,
      price: 2,
      power: 0,
      availability: 0,
    });

    expect(normalized.distance).toBeCloseTo(0.25);
    expect(normalized.travelTime).toBeCloseTo(0.25);
    expect(normalized.price).toBeCloseTo(0.5);
    expect(normalized.power).toBe(0);
    expect(normalized.availability).toBe(0);
  });

  it('falls back to default weights when all inputs are zero or negative', () => {
    const normalized = normalizeRankingWeights({
      distance: 0,
      travelTime: -5,
      price: 0,
      power: 0,
      availability: 0,
    });

    expect(normalized).toEqual(DEFAULT_CUSTOM_WEIGHTS);
  });

  it('returns em-dash for UNKNOWN or null criterion raw values without fabricating 0', () => {
    const unknownScore: CriterionScore = {
      criterion: 'PRICE',
      weight: 0.2,
      rawValue: null,
      normalizedScore: 0.5,
      weightedScore: 0.1,
      dataStatus: 'UNKNOWN',
    };

    const knownDistance: CriterionScore = {
      criterion: 'DISTANCE',
      weight: 0.3,
      rawValue: 2450,
      normalizedScore: 0.85,
      weightedScore: 0.255,
      dataStatus: 'KNOWN',
    };

    expect(formatCriterionRawValue(unknownScore)).toBe('—');
    expect(formatCriterionRawValue(knownDistance)).toBe('2,5 km');
  });

  it('merges consecutive road steps with identical names into compact segments', () => {
    const steps: RouteStep[] = [
      {
        sequence: 1,
        edgeId: 101,
        roadName: 'Phố Tràng Thi',
        roadRef: null,
        distanceMeters: 220,
        durationSeconds: 30,
      },
      {
        sequence: 2,
        edgeId: 102,
        roadName: 'Phố Tràng Thi',
        roadRef: null,
        distanceMeters: 180,
        durationSeconds: 25,
      },
      {
        sequence: 3,
        edgeId: 103,
        roadName: null,
        roadRef: 'QL32',
        distanceMeters: 500,
        durationSeconds: 50,
        bridge: true,
      },
    ];

    const compacted = compactRouteSteps(steps);
    expect(compacted).toHaveLength(2);
    expect(compacted[0]?.roadLabel).toBe('Phố Tràng Thi');
    expect(compacted[0]?.distanceMeters).toBe(400);
    expect(compacted[1]?.roadLabel).toBe('QL32');
    expect(compacted[1]?.hasBridge).toBe(true);
  });
});
