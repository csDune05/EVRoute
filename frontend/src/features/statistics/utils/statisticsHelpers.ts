import {
  StationStatisticDimension,
  type StationStatisticBucket,
} from '@/features/statistics/types/statistics.types';
import type { StationServiceType } from '@/shared/constants/evEnums';
import { SERVICE_TYPE_LABELS } from '@/shared/constants/labels';

export interface ChartBucketItem {
  key: string;
  label: string;
  stationCount: number;
  serviceCount: number;
}

export function localizeBucketLabel(
  dimension: StationStatisticDimension,
  key: string,
  fallbackLabel: string,
): string {
  if (dimension === StationStatisticDimension.SERVICE_TYPE) {
    const mapped = SERVICE_TYPE_LABELS[key as StationServiceType];
    if (mapped) {
      return mapped;
    }
  }

  return fallbackLabel || key;
}

export function prepareTopBuckets(
  buckets: StationStatisticBucket[],
  dimension: StationStatisticDimension,
  maxItems: number,
  groupRestAsOther = false,
): ChartBucketItem[] {
  const sorted = [...buckets]
    .filter((item) => item.stationCount > 0 || item.serviceCount > 0)
    .sort((a, b) => b.stationCount - a.stationCount || b.serviceCount - a.serviceCount)
    .map((item) => ({
      key: item.key,
      label: localizeBucketLabel(dimension, item.key, item.label),
      stationCount: item.stationCount,
      serviceCount: item.serviceCount,
    }));

  if (sorted.length <= maxItems) {
    return sorted;
  }

  const head = sorted.slice(0, maxItems);
  if (!groupRestAsOther) {
    return head;
  }

  const rest = sorted.slice(maxItems);
  const otherStations = rest.reduce((sum, item) => sum + item.stationCount, 0);
  const otherServices = rest.reduce((sum, item) => sum + item.serviceCount, 0);

  return [
    ...head,
    {
      key: '__other__',
      label: `Khác (${rest.length})`,
      stationCount: otherStations,
      serviceCount: otherServices,
    },
  ];
}

export function computeDensityRadius(stationCount: number, maxStationCount: number): number {
  if (maxStationCount <= 0 || stationCount <= 0) {
    return 7;
  }

  const ratio = Math.sqrt(stationCount / maxStationCount);

  return Math.round(7 + ratio * 19);
}

export function getDensityFillColor(stationCount: number, maxStationCount: number): string {
  if (maxStationCount <= 0) {
    return '#10b981';
  }

  const ratio = stationCount / maxStationCount;
  if (ratio >= 0.7) {
    return '#dc2626';
  }
  if (ratio >= 0.4) {
    return '#d97706';
  }
  if (ratio >= 0.18) {
    return '#0284c7';
  }

  return '#059669';
}
