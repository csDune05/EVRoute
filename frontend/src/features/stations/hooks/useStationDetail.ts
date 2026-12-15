import { useQuery } from '@tanstack/react-query';

import {
  fetchStationAvailability,
  fetchStationDetail,
} from '@/features/stations/api/stationApi';
import { stationQueryKeys } from '@/features/stations/hooks/stationQueryKeys';

export function useStationDetail(stationId: string | null | undefined, enabled = true) {
  return useQuery({
    queryKey: stationQueryKeys.detail(stationId ?? ''),
    queryFn: ({ signal }) => fetchStationDetail(stationId ?? '', signal),
    enabled: enabled && Boolean(stationId),
    staleTime: 60_000,
  });
}

export function useStationAvailability(stationId: string | null | undefined, enabled = true) {
  return useQuery({
    queryKey: stationQueryKeys.availability(stationId ?? ''),
    queryFn: ({ signal }) => fetchStationAvailability(stationId ?? '', signal),
    enabled: enabled && Boolean(stationId),
    staleTime: 15_000,
    refetchOnWindowFocus: true,
  });
}
