import { useMutation } from '@tanstack/react-query';

import { findRouteToBestStation } from '@/features/routing/api/routingApi';
import type { BestStationRouteRequest } from '@/features/routing/types/routing.types';

export function useBestStationRoute() {
  return useMutation({
    mutationFn: (payload: BestStationRouteRequest) => findRouteToBestStation(payload),
  });
}
