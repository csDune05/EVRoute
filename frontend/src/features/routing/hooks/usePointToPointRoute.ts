import { useMutation } from '@tanstack/react-query';

import { calculatePointToPointRoute } from '@/features/routing/api/routingApi';
import type { PointToPointRouteRequest } from '@/features/routing/types/routing.types';

export function usePointToPointRoute() {
  return useMutation({
    mutationFn: (payload: PointToPointRouteRequest) => calculatePointToPointRoute(payload),
  });
}
