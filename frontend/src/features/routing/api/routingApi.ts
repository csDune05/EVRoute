import type {
  BestStationRouteRequest,
  BestStationRouteResponse,
  EvTripPlanRequest,
  EvTripPlanResponse,
  PointToPointRouteRequest,
  PointToPointRouteResponse,
  VehicleProfileResponse,
} from '@/features/routing/types/routing.types';
import { API_PREFIX, httpClient } from '@/shared/api/httpClient';

export async function fetchVehicleProfiles(
  signal?: AbortSignal,
): Promise<VehicleProfileResponse[]> {
  const response = await httpClient.get<VehicleProfileResponse[]>(
    `${API_PREFIX.ROUTING}/vehicle-profiles`,
    { signal },
  );

  return response.data;
}

export async function calculatePointToPointRoute(
  payload: PointToPointRouteRequest,
  signal?: AbortSignal,
): Promise<PointToPointRouteResponse> {
  const response = await httpClient.post<PointToPointRouteResponse>(
    `${API_PREFIX.ROUTING}/routes/point-to-point`,
    payload,
    { signal },
  );

  return response.data;
}

export async function findRouteToBestStation(
  payload: BestStationRouteRequest,
): Promise<BestStationRouteResponse> {
  const response = await httpClient.post<BestStationRouteResponse>(
    `${API_PREFIX.ROUTING}/routes/to-best-station`,
    payload,
  );

  return response.data;
}

export async function planEvTrip(payload: EvTripPlanRequest): Promise<EvTripPlanResponse> {
  const response = await httpClient.post<EvTripPlanResponse>(
    `${API_PREFIX.ROUTING}/routes/plan-trip`,
    payload,
  );

  return response.data;
}
