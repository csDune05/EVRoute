import type {
  StationBaseFilterParams,
  StationFilterState,
} from '@/features/stations/types/station.types';

export const EMPTY_STATION_FILTERS: StationFilterState = {
  serviceTypes: [],
  currentTypes: [],
  operatorIds: [],
  connectorTypeCodes: [],
  administrativeAreaIds: [],
  minPowerKw: null,
  openNow: false,
  includeUnknownOpeningHours: false,
  hasPrice: false,
  bookableOnly: false,
  favoritesOnly: false,
};

export function filterStateToQueryParams(filters: StationFilterState): StationBaseFilterParams {
  return {
    serviceTypes: filters.serviceTypes.length > 0 ? filters.serviceTypes : undefined,
    currentTypes: filters.currentTypes.length > 0 ? filters.currentTypes : undefined,
    operatorIds: filters.operatorIds.length > 0 ? filters.operatorIds : undefined,
    connectorTypeCodes:
      filters.connectorTypeCodes.length > 0 ? filters.connectorTypeCodes : undefined,
    administrativeAreaIds:
      filters.administrativeAreaIds.length > 0 ? filters.administrativeAreaIds : undefined,
    minPowerKw: filters.minPowerKw ?? undefined,
    openNow: filters.openNow ? true : undefined,
    includeUnknownOpeningHours:
      filters.openNow && filters.includeUnknownOpeningHours ? true : undefined,
    hasPrice: filters.hasPrice ? true : undefined,
    bookable: filters.bookableOnly ? true : undefined,
  };
}

export function countActiveStationFilters(filters: StationFilterState): number {
  let count = 0;

  if (filters.serviceTypes.length > 0) count += filters.serviceTypes.length;
  if (filters.currentTypes.length > 0) count += filters.currentTypes.length;
  if (filters.operatorIds.length > 0) count += filters.operatorIds.length;
  if (filters.connectorTypeCodes.length > 0) count += filters.connectorTypeCodes.length;
  if (filters.administrativeAreaIds.length > 0) count += filters.administrativeAreaIds.length;
  if (filters.minPowerKw !== null) count += 1;
  if (filters.openNow) count += 1;
  if (filters.hasPrice) count += 1;
  if (filters.bookableOnly) count += 1;
  if (filters.favoritesOnly) count += 1;

  return count;
}

export function buildStationQueryParams(
  params: StationBaseFilterParams & Record<string, unknown>,
): Record<string, string | number | boolean> {
  const query: Record<string, string | number | boolean> = {};

  if (typeof params.q === 'string') {
    const trimmed = params.q.trim();
    if (trimmed.length >= 2) {
      query.q = trimmed;
    }
  }

  if (params.bbox) {
    query.bbox = params.bbox;
  }

  if (params.administrativeAreaIds && params.administrativeAreaIds.length > 0) {
    query.administrativeAreaIds = params.administrativeAreaIds.join(',');
  }

  if (params.operatorIds && params.operatorIds.length > 0) {
    query.operatorIds = params.operatorIds.join(',');
  }

  if (params.serviceTypes && params.serviceTypes.length > 0) {
    query.serviceTypes = params.serviceTypes.join(',');
  }

  if (params.connectorTypeCodes && params.connectorTypeCodes.length > 0) {
    query.connectorTypeCodes = params.connectorTypeCodes.join(',');
  }

  if (params.currentTypes && params.currentTypes.length > 0) {
    query.currentTypes = params.currentTypes.join(',');
  }

  if (params.statuses && params.statuses.length > 0) {
    query.statuses = params.statuses.join(',');
  }

  if (typeof params.minPowerKw === 'number' && params.minPowerKw > 0) {
    query.minPowerKw = params.minPowerKw;
  }

  if (typeof params.maxPowerKw === 'number' && params.maxPowerKw > 0) {
    query.maxPowerKw = params.maxPowerKw;
  }

  if (params.priceType) {
    query.priceType = params.priceType;
    if (typeof params.maxPriceAmount === 'number' && params.maxPriceAmount >= 0) {
      query.maxPriceAmount = params.maxPriceAmount;
    }
  }

  if (typeof params.hasPrice === 'boolean') {
    query.hasPrice = params.hasPrice;
  }

  if (typeof params.openNow === 'boolean') {
    query.openNow = params.openNow;
  }

  if (typeof params.includeUnknownOpeningHours === 'boolean') {
    query.includeUnknownOpeningHours = params.includeUnknownOpeningHours;
  }

  if (typeof params.bookable === 'boolean') {
    query.bookable = params.bookable;
  }

  const scalarKeys = ['limit', 'page', 'size', 'sort', 'latitude', 'longitude', 'radiusMeters'];
  for (const key of scalarKeys) {
    const value = params[key];
    if (typeof value === 'string' || typeof value === 'number' || typeof value === 'boolean') {
      query[key] = value;
    }
  }

  return query;
}
