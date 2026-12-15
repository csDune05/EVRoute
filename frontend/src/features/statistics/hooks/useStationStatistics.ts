import { useQuery } from '@tanstack/react-query';

import {
  fetchStationDensity,
  fetchStationStatistics,
} from '@/features/statistics/api/statisticsApi';
import type {
  StationDensityQueryParams,
  StationStatisticDimension,
  StatisticsFilterParams,
} from '@/features/statistics/types/statistics.types';

export function useStationStatistics(
  groupBy: StationStatisticDimension,
  filters: StatisticsFilterParams = {},
  enabled = true,
) {
  return useQuery({
    queryKey: ['statistics', 'stations', groupBy, filters],
    queryFn: ({ signal }) => fetchStationStatistics({ groupBy, ...filters }, signal),
    enabled,
    staleTime: 60_000,
    retry: 1,
  });
}

export function useStationDensity(query: StationDensityQueryParams, enabled = true) {
  return useQuery({
    queryKey: ['statistics', 'density', query],
    queryFn: ({ signal }) => fetchStationDensity(query, signal),
    enabled,
    staleTime: 60_000,
    retry: 1,
  });
}
