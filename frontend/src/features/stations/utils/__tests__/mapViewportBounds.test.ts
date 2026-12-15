import { describe, expect, it } from 'vitest';

import {
  expandAndClampViewportBox,
  formatBoxToBboxParam,
  isBoxContainedIn,
  isPointInBox,
} from '@/features/stations/utils/mapViewportBounds';

describe('mapViewportBounds', () => {
  it('expands a viewport box with generous padding while clamping within Hanoi bounds', () => {
    const centralHanoi = {
      minLon: 105.78,
      minLat: 21.0,
      maxLon: 105.86,
      maxLat: 21.06,
    };

    const expanded = expandAndClampViewportBox(centralHanoi);

    expect(isBoxContainedIn(centralHanoi, expanded)).toBe(true);
    expect(expanded.minLon).toBeLessThan(centralHanoi.minLon);
    expect(expanded.maxLon).toBeGreaterThan(centralHanoi.maxLon);
    expect(expanded.minLat).toBeLessThan(centralHanoi.minLat);
    expect(expanded.maxLat).toBeGreaterThan(centralHanoi.maxLat);
  });

  it('clamps oversized boxes safely within WGS84 limits', () => {
    const oversized = {
      minLon: -200,
      minLat: -95,
      maxLon: 200,
      maxLat: 95,
    };

    const clamped = expandAndClampViewportBox(oversized);

    expect(clamped.minLon).toBeGreaterThanOrEqual(-179.9);
    expect(clamped.minLat).toBeGreaterThanOrEqual(-84.9);
    expect(clamped.maxLon).toBeLessThanOrEqual(179.9);
    expect(clamped.maxLat).toBeLessThanOrEqual(84.9);
  });

  it('detects when a panned viewport moves outside the cached box', () => {
    const cached = {
      minLon: 105.7,
      minLat: 20.95,
      maxLon: 105.95,
      maxLat: 21.12,
    };

    expect(
      isBoxContainedIn({ minLon: 105.75, minLat: 20.98, maxLon: 105.9, maxLat: 21.08 }, cached),
    ).toBe(true);

    expect(
      isBoxContainedIn({ minLon: 105.9, minLat: 20.98, maxLon: 106.05, maxLat: 21.08 }, cached),
    ).toBe(false);
  });

  it('formats bounding boxes in OpenAPI minLon,minLat,maxLon,maxLat order', () => {
    const formatted = formatBoxToBboxParam({
      minLon: 105.7,
      minLat: 20.9,
      maxLon: 106.0,
      maxLat: 21.2,
    });

    expect(formatted).toBe('105.700000,20.900000,106.000000,21.200000');
  });

  it('accurately checks whether a station coordinate is inside the active viewport box', () => {
    const viewport = {
      minLon: 105.78,
      minLat: 21.01,
      maxLon: 105.84,
      maxLat: 21.05,
    };

    expect(isPointInBox({ latitude: 21.03, longitude: 105.81 }, viewport)).toBe(true);
    expect(isPointInBox({ latitude: 21.08, longitude: 105.81 }, viewport)).toBe(false);
    expect(isPointInBox({ latitude: 21.03, longitude: 105.75 }, viewport)).toBe(false);
  });
});
