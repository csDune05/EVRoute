import { describe, expect, it } from 'vitest';

import type { StationDensityCell } from '@/features/statistics/types/statistics.types';
import {
  buildHeatmapColorLut,
  computeHeatmapBrushRadius,
  computeHeatmapIntensity,
  findNearestDensityCell,
} from '@/features/statistics/utils/heatmapPalette';

describe('heatmapPalette', () => {
  it('builds a 256-entry RGBA lookup table transitioning from transparent to crimson', () => {
    const lut = buildHeatmapColorLut();

    expect(lut).toHaveLength(256 * 4);
    expect(lut[3]).toBe(0);
    // Peak index 255 -> crimson (220, 38, 38)
    expect(lut[255 * 4]).toBe(220);
    expect(lut[255 * 4 + 1]).toBe(38);
    expect(lut[255 * 4 + 2]).toBe(38);
    expect(lut[255 * 4 + 3]).toBeGreaterThan(220);
  });

  it('normalizes heatmap intensity smoothly between 0 and 1', () => {
    expect(computeHeatmapIntensity(0, 20)).toBe(0);
    expect(computeHeatmapIntensity(20, 20)).toBe(1);
    const low = computeHeatmapIntensity(2, 20);
    const mid = computeHeatmapIntensity(10, 20);
    expect(low).toBeGreaterThan(0.18);
    expect(mid).toBeGreaterThan(low);
    expect(mid).toBeLessThan(1);
  });

  it('scales brush radius smoothly with zoom and grid cell size within clamped bounds', () => {
    const rZoomOut = computeHeatmapBrushRadius(10, 1_000);
    const rZoomIn = computeHeatmapBrushRadius(14, 1_000);
    const rCoarse = computeHeatmapBrushRadius(11, 5_000);

    expect(rZoomOut).toBeGreaterThanOrEqual(20);
    expect(rZoomIn).toBeGreaterThan(rZoomOut);
    expect(rCoarse).toBeGreaterThanOrEqual(rZoomOut);
    expect(rZoomIn).toBeLessThanOrEqual(72);
  });

  it('finds the nearest density cell within hit distance and returns null outside range', () => {
    const cells: StationDensityCell[] = [
      {
        cellId: 'c1',
        center: { latitude: 21.0285, longitude: 105.8542 },
        stationCount: 12,
      },
      {
        cellId: 'c2',
        center: { latitude: 21.0333, longitude: 105.7944 },
        stationCount: 8,
      },
    ];

    const hit = findNearestDensityCell(cells, { latitude: 21.0289, longitude: 105.854 }, 600);
    expect(hit?.cellId).toBe('c1');

    const miss = findNearestDensityCell(cells, { latitude: 21.25, longitude: 105.8 }, 1_000);
    expect(miss).toBeNull();
  });
});
