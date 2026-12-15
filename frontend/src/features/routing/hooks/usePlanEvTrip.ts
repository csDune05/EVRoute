import { useMutation } from '@tanstack/react-query';

import { planEvTrip } from '@/features/routing/api/routingApi';
import type { EvTripPlanRequest } from '@/features/routing/types/routing.types';

export function usePlanEvTrip() {
  return useMutation({
    mutationFn: (payload: EvTripPlanRequest) => planEvTrip(payload),
  });
}
