import { useQuery } from '@tanstack/react-query';

import {
  fetchAdministrativeAreas,
  fetchConnectorTypes,
  fetchOperators,
} from '@/features/stations/api/referenceDataApi';
import { stationQueryKeys } from '@/features/stations/hooks/stationQueryKeys';

const REFERENCE_STALE_TIME_MS = 30 * 60 * 1000;

export function useOperators(enabled = true) {
  return useQuery({
    queryKey: stationQueryKeys.operators(),
    queryFn: ({ signal }) => fetchOperators(signal),
    enabled,
    staleTime: REFERENCE_STALE_TIME_MS,
  });
}

export function useConnectorTypes(enabled = true) {
  return useQuery({
    queryKey: stationQueryKeys.connectorTypes(),
    queryFn: ({ signal }) => fetchConnectorTypes(signal),
    enabled,
    staleTime: REFERENCE_STALE_TIME_MS,
  });
}

export function useAdministrativeAreas(enabled = true) {
  return useQuery({
    queryKey: stationQueryKeys.administrativeAreas(),
    queryFn: ({ signal }) => fetchAdministrativeAreas(signal),
    enabled,
    staleTime: REFERENCE_STALE_TIME_MS,
  });
}
