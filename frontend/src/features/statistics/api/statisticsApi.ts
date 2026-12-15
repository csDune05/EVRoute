import type {
  StationDensityQueryParams,
  StationDensityResponse,
  StationStatisticsQueryParams,
  StationStatisticsResponse,
  StatisticsFilterParams,
} from '@/features/statistics/types/statistics.types';
import { API_PREFIX, httpClient } from '@/shared/api/httpClient';

function buildSharedFilterParams(filters: StatisticsFilterParams): Record<string, string> {
  const params: Record<string, string> = {};

  if (filters.serviceTypes && filters.serviceTypes.length > 0) {
    params.serviceTypes = filters.serviceTypes.join(',');
  }
  if (filters.statuses && filters.statuses.length > 0) {
    params.statuses = filters.statuses.join(',');
  }
  if (filters.operatorIds && filters.operatorIds.length > 0) {
    params.operatorIds = filters.operatorIds.join(',');
  }
  if (filters.currentTypes && filters.currentTypes.length > 0) {
    params.currentTypes = filters.currentTypes.join(',');
  }

  return params;
}

export async function fetchStationStatistics(
  query: StationStatisticsQueryParams,
  signal?: AbortSignal,
): Promise<StationStatisticsResponse> {
  const params: Record<string, string> = {
    groupBy: query.groupBy,
    ...buildSharedFilterParams(query),
  };

  if (query.bbox) {
    params.bbox = query.bbox;
  }

  const response = await httpClient.get<StationStatisticsResponse>(
    `${API_PREFIX.CHARGING}/statistics/stations`,
    { params, signal },
  );

  return response.data;
}

export async function fetchStationDensity(
  query: StationDensityQueryParams,
  signal?: AbortSignal,
): Promise<StationDensityResponse> {
  const params: Record<string, string | number> = {
    bbox: query.bbox,
    ...buildSharedFilterParams(query),
  };

  if (query.cellSizeMeters !== undefined) {
    params.cellSizeMeters = query.cellSizeMeters;
  }

  const response = await httpClient.get<StationDensityResponse>(
    `${API_PREFIX.CHARGING}/statistics/station-density`,
    { params, signal },
  );

  return response.data;
}
