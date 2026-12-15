import { keepPreviousData, useQuery } from '@tanstack/react-query';

import { fetchStationMapPins } from '@/features/stations/api/stationApi';
import { stationQueryKeys } from '@/features/stations/hooks/stationQueryKeys';
import type { StationMapPinsQueryParams } from '@/features/stations/types/station.types';

export function useStationMapPins(params: StationMapPinsQueryParams, enabled = true) {
  return useQuery({
    queryKey: stationQueryKeys.mapPins(params),
    queryFn: ({ signal }) => fetchStationMapPins(params, signal),
    enabled,
    staleTime: 30_000,
    placeholderData: keepPreviousData,
  });
}
