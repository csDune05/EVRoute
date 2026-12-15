import type {
  NearbyStationsQueryParams,
  StationMapPinsQueryParams,
  StationSearchQueryParams,
} from '@/features/stations/types/station.types';

export const stationQueryKeys = {
  all: ['stations'] as const,
  mapPins: (params: StationMapPinsQueryParams) =>
    [...stationQueryKeys.all, 'map-pins', params] as const,
  search: (params: StationSearchQueryParams) =>
    [...stationQueryKeys.all, 'search', params] as const,
  nearby: (params: NearbyStationsQueryParams) =>
    [...stationQueryKeys.all, 'nearby', params] as const,
  detail: (stationId: string) => [...stationQueryKeys.all, 'detail', stationId] as const,
  availability: (stationId: string) =>
    [...stationQueryKeys.all, 'availability', stationId] as const,
  reference: () => [...stationQueryKeys.all, 'reference'] as const,
  operators: () => [...stationQueryKeys.reference(), 'operators'] as const,
  connectorTypes: () => [...stationQueryKeys.reference(), 'connector-types'] as const,
  administrativeAreas: () => [...stationQueryKeys.reference(), 'administrative-areas'] as const,
};
