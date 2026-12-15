import { useQuery } from '@tanstack/react-query';

import { fetchVehicleProfiles } from '@/features/routing/api/routingApi';
import { routingQueryKeys } from '@/features/routing/hooks/routingQueryKeys';

const VEHICLE_PROFILES_STALE_TIME_MS = 30 * 60 * 1000;

export function useVehicleProfiles(enabled = true) {
  return useQuery({
    queryKey: routingQueryKeys.vehicleProfiles(),
    queryFn: ({ signal }) => fetchVehicleProfiles(signal),
    enabled,
    staleTime: VEHICLE_PROFILES_STALE_TIME_MS,
  });
}
