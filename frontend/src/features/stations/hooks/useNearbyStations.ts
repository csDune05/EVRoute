import { keepPreviousData, useQuery } from '@tanstack/react-query';

import { fetchNearbyStations } from '@/features/stations/api/stationApi';
import { stationQueryKeys } from '@/features/stations/hooks/stationQueryKeys';
import type { NearbyStationsQueryParams } from '@/features/stations/types/station.types';

export function useNearbyStations(params: NearbyStationsQueryParams, enabled = true) {
  return useQuery({
    queryKey: stationQueryKeys.nearby(params),
    queryFn: ({ signal }) => fetchNearbyStations(params, signal),
    enabled,
    staleTime: 30_000,
    placeholderData: keepPreviousData,
  });
}
