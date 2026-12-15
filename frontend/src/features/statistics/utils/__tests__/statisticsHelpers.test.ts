import { describe, expect, it } from 'vitest';

import { StationStatisticDimension } from '@/features/statistics/types/statistics.types';
import {
  computeDensityRadius,
  getDensityFillColor,
  localizeBucketLabel,
  prepareTopBuckets,
} from '@/features/statistics/utils/statisticsHelpers';

describe('statisticsHelpers', () => {
  it('localizes SERVICE_TYPE dimension keys into Vietnamese labels', () => {
    expect(
      localizeBucketLabel(StationStatisticDimension.SERVICE_TYPE, 'CAR_CHARGING', 'CAR_CHARGING'),
    ).toBe('Sạc ô tô');
    expect(
      localizeBucketLabel(StationStatisticDimension.SERVICE_TYPE, 'BATTERY_SWAP', 'BATTERY_SWAP'),
    ).toBe('Đổi pin');
    expect(
      localizeBucketLabel(StationStatisticDimension.ADMINISTRATIVE_AREA, '9', 'Quận Cầu Giấy'),
    ).toBe('Quận Cầu Giấy');
  });

  it('sorts buckets descending and optionally groups tail items into Other', () => {
    const raw = [
      { key: 'a', label: 'A', stationCount: 5, serviceCount: 5 },
      { key: 'b', label: 'B', stationCount: 30, serviceCount: 35 },
      { key: 'c', label: 'C', stationCount: 15, serviceCount: 16 },
      { key: 'd', label: 'D', stationCount: 2, serviceCount: 2 },
    ];

    const grouped = prepareTopBuckets(raw, StationStatisticDimension.OPERATOR, 2, true);
    expect(grouped).toHaveLength(3);
    expect(grouped[0].key).toBe('b');
    expect(grouped[1].key).toBe('c');
    expect(grouped[2].key).toBe('__other__');
    expect(grouped[2].stationCount).toBe(7);
  });

  it('scales density circle radius and color smoothly by intensity ratio', () => {
    expect(computeDensityRadius(1, 100)).toBeLessThan(computeDensityRadius(100, 100));
    expect(computeDensityRadius(0, 0)).toBe(7);
    expect(getDensityFillColor(90, 100)).toBe('#dc2626');
    expect(getDensityFillColor(10, 100)).toBe('#059669');
  });
});
