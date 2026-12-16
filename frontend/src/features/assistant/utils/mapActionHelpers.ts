import type {
  BestStationRouteResponse,
  EvTripPlanResponse,
  PointToPointRouteResponse,
} from '@/features/routing/types/routing.types';
import type { StationFilterState } from '@/features/stations';
import {
  ChargingCurrentType,
  RankingPriorityPreset,
  RouteObjective,
  StationServiceType,
  VehicleProfileCode,
} from '@/shared/constants/evEnums';
import type { GeoPoint } from '@/shared/types/common.types';

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

export function extractGeoPoint(value: unknown): GeoPoint | null {
  if (!isRecord(value)) {
    return null;
  }

  const lat = Number(value.latitude);
  const lon = Number(value.longitude);

  if (
    !Number.isFinite(lat) ||
    !Number.isFinite(lon) ||
    lat < -90 ||
    lat > 90 ||
    lon < -180 ||
    lon > 180
  ) {
    return null;
  }

  return { latitude: lat, longitude: lon };
}

export function extractString(value: unknown): string | null {
  if (typeof value !== 'string') {
    return null;
  }
  const trimmed = value.trim();

  return trimmed.length > 0 ? trimmed : null;
}

export function extractNumber(value: unknown): number | null {
  if (typeof value === 'number' && Number.isFinite(value)) {
    return value;
  }
  if (typeof value === 'string' && value.trim().length > 0) {
    const parsed = Number(value);

    return Number.isFinite(parsed) ? parsed : null;
  }

  return null;
}

export function parseVehicleProfile(value: unknown): VehicleProfileCode {
  return value === VehicleProfileCode.MOTORCYCLE
    ? VehicleProfileCode.MOTORCYCLE
    : VehicleProfileCode.CAR;
}

export function parseRouteObjective(value: unknown): RouteObjective {
  return value === RouteObjective.SHORTEST ? RouteObjective.SHORTEST : RouteObjective.FASTEST;
}

const VALID_PRESETS = new Set<string>(Object.values(RankingPriorityPreset));

export function parsePriorityPreset(value: unknown): RankingPriorityPreset {
  if (typeof value === 'string' && VALID_PRESETS.has(value)) {
    return value as RankingPriorityPreset;
  }

  return RankingPriorityPreset.BALANCED;
}

const VALID_SERVICES = new Set<string>(Object.values(StationServiceType));
const VALID_CURRENTS = new Set<string>([ChargingCurrentType.AC, ChargingCurrentType.DC]);

export function parseStationFilterPatch(
  rawFilters: unknown,
): Partial<StationFilterState> {
  if (!isRecord(rawFilters)) {
    return {};
  }

  const patch: Partial<StationFilterState> = {};

  if (Array.isArray(rawFilters.serviceTypes)) {
    const serviceTypes = rawFilters.serviceTypes.filter(
      (item): item is StationServiceType => typeof item === 'string' && VALID_SERVICES.has(item),
    );
    if (serviceTypes.length > 0) {
      patch.serviceTypes = serviceTypes;
    }
  }

  if (Array.isArray(rawFilters.currentTypes)) {
    const currentTypes = rawFilters.currentTypes.filter(
      (item): item is ChargingCurrentType => typeof item === 'string' && VALID_CURRENTS.has(item),
    );
    if (currentTypes.length > 0) {
      patch.currentTypes = currentTypes;
    }
  }

  const minPower = extractNumber(rawFilters.minPowerKw);
  if (minPower !== null && minPower > 0) {
    patch.minPowerKw = minPower;
  }

  if (typeof rawFilters.openNow === 'boolean') {
    patch.openNow = rawFilters.openNow;
  }

  return patch;
}

export function extractPointToPointResult(payload: Record<string, unknown>): PointToPointRouteResponse | null {
  const candidate = payload.routeResult;
  if (!isRecord(candidate) || !isRecord(candidate.summary)) {
    return null;
  }

  return candidate as unknown as PointToPointRouteResponse;
}

export function extractBestStationResult(payload: Record<string, unknown>): BestStationRouteResponse | null {
  const candidate = payload.bestStationResult;
  if (!isRecord(candidate) || !Array.isArray(candidate.recommendations)) {
    return null;
  }

  return candidate as unknown as BestStationRouteResponse;
}

export function extractEvTripPlanResult(payload: Record<string, unknown>): EvTripPlanResponse | null {
  const candidate = payload.tripPlanResult;
  if (!isRecord(candidate) || !Array.isArray(candidate.legs)) {
    return null;
  }

  return candidate as unknown as EvTripPlanResponse;
}
