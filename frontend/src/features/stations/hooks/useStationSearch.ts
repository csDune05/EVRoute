import { useQuery } from '@tanstack/react-query';

import { searchStations } from '@/features/stations/api/stationApi';
import { stationQueryKeys } from '@/features/stations/hooks/stationQueryKeys';
import type { StationSearchQueryParams } from '@/features/stations/types/station.types';

export function useStationSearch(params: StationSearchQueryParams, enabled = true) {
  const hasValidKeyword = typeof params.q === 'string' && params.q.trim().length >= 2;

  return useQuery({
    queryKey: stationQueryKeys.search(params),
    queryFn: ({ signal }) => searchStations(params, signal),
    enabled: enabled && hasValidKeyword,
    staleTime: 30_000,
  });
}
