import { useMemo, useState } from 'react';
import type { ReactNode } from 'react';

import { RoutingSessionContext } from '@/features/routing/context/routingSessionContext';
import type {
  BestStationDraftState,
  PointToPointDraftState,
} from '@/features/routing/context/routingSessionContext';
import type { BestStationRouteResponse } from '@/features/routing/types/routing.types';
import { DEFAULT_CUSTOM_WEIGHTS } from '@/features/routing/utils/routingHelpers';
import {
  RankingPriorityPreset,
  RouteObjective,
  VehicleProfileCode,
} from '@/shared/constants/evEnums';

export interface RoutingSessionProviderProps {
  children: ReactNode;
}

const INITIAL_POINT_TO_POINT_DRAFT: PointToPointDraftState = {
  vehicleProfile: VehicleProfileCode.CAR,
  objective: RouteObjective.FASTEST,
};

const INITIAL_BEST_STATION_DRAFT: BestStationDraftState = {
  vehicleProfile: VehicleProfileCode.CAR,
  routeObjective: RouteObjective.FASTEST,
  searchRadiusMeters: 10_000,
  preset: RankingPriorityPreset.BALANCED,
  customWeights: DEFAULT_CUSTOM_WEIGHTS,
  serviceTypes: [],
  dcOnly: false,
  minPower60: false,
  openNow: true,
  requireAvailable: false,
};

export function RoutingSessionProvider({ children }: RoutingSessionProviderProps) {
  const [pointToPointDraft, setPointToPointDraft] = useState<PointToPointDraftState>(
    INITIAL_POINT_TO_POINT_DRAFT,
  );
  const [bestStationDraft, setBestStationDraft] = useState<BestStationDraftState>(
    INITIAL_BEST_STATION_DRAFT,
  );
  const [bestStationResult, setBestStationResult] = useState<BestStationRouteResponse | null>(null);
  const [expandedBreakdownId, setExpandedBreakdownId] = useState<string | null>(null);

  const value = useMemo(
    () => ({
      pointToPointDraft,
      setPointToPointDraft,
      bestStationDraft,
      setBestStationDraft,
      bestStationResult,
      setBestStationResult,
      expandedBreakdownId,
      setExpandedBreakdownId,
    }),
    [bestStationDraft, bestStationResult, expandedBreakdownId, pointToPointDraft],
  );

  return <RoutingSessionContext.Provider value={value}>{children}</RoutingSessionContext.Provider>;
}
