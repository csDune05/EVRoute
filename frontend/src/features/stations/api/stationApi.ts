import { buildStationQueryParams } from '@/features/stations/api/stationQueryParams';
import type {
  NearbyStationResponse,
  NearbyStationsQueryParams,
  StationAvailability,
  StationDetail,
  StationMapPinResponse,
  StationMapPinsQueryParams,
  StationSearchQueryParams,
  StationSearchResponse,
} from '@/features/stations/types/station.types';
import { API_PREFIX, httpClient } from '@/shared/api/httpClient';
import { MAP_PIN_FETCH_LIMIT } from '@/shared/constants/hanoiMap';

export async function fetchStationMapPins(
  params: StationMapPinsQueryParams,
  signal?: AbortSignal,
): Promise<StationMapPinResponse> {
  const query = buildStationQueryParams({
    ...params,
    limit: params.limit ?? MAP_PIN_FETCH_LIMIT,
  });

  const response = await httpClient.get<StationMapPinResponse>(
    `${API_PREFIX.CHARGING}/stations/map-pins`,
    {
      params: query,
      signal,
    },
  );

  return response.data;
}

export async function searchStations(
  params: StationSearchQueryParams,
  signal?: AbortSignal,
): Promise<StationSearchResponse> {
  const query = buildStationQueryParams({ ...params });

  const response = await httpClient.get<StationSearchResponse>(`${API_PREFIX.CHARGING}/stations`, {
    params: query,
    signal,
  });

  return response.data;
}

export async function fetchNearbyStations(
  params: NearbyStationsQueryParams,
  signal?: AbortSignal,
): Promise<NearbyStationResponse> {
  const query = buildStationQueryParams({ ...params });

  const response = await httpClient.get<NearbyStationResponse>(
    `${API_PREFIX.CHARGING}/stations/nearby`,
    {
      params: query,
      signal,
    },
  );

  return response.data;
}

export async function fetchStationDetail(
  stationId: string,
  signal?: AbortSignal,
): Promise<StationDetail> {
  const response = await httpClient.get<StationDetail>(
    `${API_PREFIX.CHARGING}/stations/${encodeURIComponent(stationId)}`,
    { signal },
  );

  return response.data;
}

export async function fetchStationAvailability(
  stationId: string,
  signal?: AbortSignal,
): Promise<StationAvailability> {
  const response = await httpClient.get<StationAvailability>(
    `${API_PREFIX.CHARGING}/stations/${encodeURIComponent(stationId)}/availability`,
    { signal },
  );

  return response.data;
}
