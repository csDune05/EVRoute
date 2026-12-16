import type { MapActionResponse } from '@/features/assistant/types/assistant.types';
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
import type { AiHighlightedStation } from '@/shared/map';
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

export interface HighlightStationsPayload {
  reason: string;
  title: string;
  filterOnlyDefault: boolean;
  stations: AiHighlightedStation[];
}

export function extractHighlightStationsPayload(
  payload: Record<string, unknown>,
): HighlightStationsPayload | null {
  if (!Array.isArray(payload.stations)) {
    return null;
  }

  const stations: AiHighlightedStation[] = [];
  for (let i = 0; i < payload.stations.length; i += 1) {
    const raw = payload.stations[i];
    if (!isRecord(raw)) {
      continue;
    }

    const stationId = extractString(raw.stationId) ?? extractString(raw.id);
    const name = extractString(raw.name);
    const location = extractGeoPoint(raw.location);
    if (!stationId || !name || !location) {
      continue;
    }

    const rank = extractNumber(raw.rank) ?? stations.length + 1;
    stations.push({
      rank,
      stationId,
      name,
      address: extractString(raw.address),
      location,
      maximumPowerKw: extractNumber(raw.maximumPowerKw),
      openingStatus: extractString(raw.openingStatus),
      availabilityState: extractString(raw.availabilityState),
      totalAvailablePorts: extractNumber(raw.totalAvailablePorts),
      distanceMeters: extractNumber(raw.distanceMeters),
      badgeText: extractString(raw.badgeText),
    });
  }

  if (stations.length === 0) {
    return null;
  }

  return {
    reason: extractString(payload.reason) ?? 'AI_SUGGESTIONS',
    title: extractString(payload.title) ?? 'Trạm sạc EVRoute AI gợi ý',
    filterOnlyDefault: Boolean(payload.filterOnlyDefault),
    stations,
  };
}

export function extractInteractiveStationsFromActions(
  actions: MapActionResponse[],
): AiHighlightedStation[] {
  const byId = new Map<string, AiHighlightedStation>();

  for (const action of actions) {
    const payload = action.payload ?? {};

    if (action.type === 'HIGHLIGHT_STATIONS') {
      const parsed = extractHighlightStationsPayload(payload);
      if (parsed) {
        for (const st of parsed.stations) {
          if (!byId.has(st.stationId)) {
            byId.set(st.stationId, st);
          }
        }
      }
      continue;
    }

    if (action.type === 'SHOW_BEST_STATIONS') {
      const best = extractBestStationResult(payload);
      if (best) {
        for (const rec of best.recommendations) {
          if (!byId.has(rec.station.stationId)) {
            byId.set(rec.station.stationId, {
              rank: rec.rank,
              stationId: rec.station.stationId,
              name: rec.station.name,
              address: rec.station.address,
              location: rec.station.location,
              maximumPowerKw: rec.station.maximumPowerKw,
              openingStatus: rec.station.openingStatus,
              availabilityState: rec.station.availabilityState,
              totalAvailablePorts: rec.station.totalAvailablePorts,
            });
          }
        }
      }
      continue;
    }

    if (action.type === 'SHOW_EV_TRIP_PLAN') {
      const trip = extractEvTripPlanResult(payload);
      if (trip) {
        for (const stop of trip.chargingStops) {
          if (!byId.has(stop.station.stationId)) {
            byId.set(stop.station.stationId, {
              rank: stop.stopOrder,
              stationId: stop.station.stationId,
              name: stop.station.name,
              address: stop.station.address,
              location: stop.station.location,
              maximumPowerKw: stop.station.maximumPowerKw,
              openingStatus: stop.station.openingStatus,
              availabilityState: stop.station.availabilityState,
              totalAvailablePorts: stop.station.totalAvailablePorts,
            });
          }
        }
      }
      continue;
    }

    if (action.type === 'FOCUS_STATION') {
      const stationId = extractString(payload.stationId);
      const name = extractString(payload.stationName);
      const location = extractGeoPoint(payload.location);
      if (stationId && name && location && !byId.has(stationId)) {
        byId.set(stationId, {
          rank: byId.size + 1,
          stationId,
          name,
          location,
        });
      }
    }
  }

  return Array.from(byId.values()).map((item, idx) => ({
    ...item,
    rank: idx + 1,
  }));
}
