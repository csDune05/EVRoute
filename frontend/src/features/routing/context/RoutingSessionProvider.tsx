import { useMemo, useState } from 'react';
import type { ReactNode } from 'react';

import { RoutingSessionContext } from '@/features/routing/context/routingSessionContext';
import type {
  BestStationDraftState,
  PointToPointDraftState,
  TripPlannerDraftState,
} from '@/features/routing/context/routingSessionContext';
import type {
  BestStationRouteResponse,
  EvTripPlanResponse,
} from '@/features/routing/types/routing.types';
import { DEFAULT_CUSTOM_WEIGHTS } from '@/features/routing/utils/routingHelpers';
import {
  RankingPriorityPreset,
  RouteObjective,
  VehicleProfileCode,
} from '@/shared/constants/evEnums';
import {
  getDefaultPresetForProfile,
} from '@/shared/constants/evVehiclePresets';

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

const DEFAULT_PRESET = getDefaultPresetForProfile(VehicleProfileCode.CAR);

const INITIAL_TRIP_PLANNER_DRAFT: TripPlannerDraftState = {
  vehicleSource: 'auto',
  selectedUserVehicleId: null,
  selectedPresetId: DEFAULT_PRESET.id,
  vehicleProfile: DEFAULT_PRESET.vehicleProfileCode,
  routeObjective: RouteObjective.FASTEST,
  batteryCapacityKwh: DEFAULT_PRESET.batteryCapacityKwh,
  currentSocPercent: 30,
  minArrivalSocPercent: 15,
  targetChargeSocPercent: 80,
  consumptionKwhPer100Km: DEFAULT_PRESET.consumptionKwhPer100Km,
  maxVehicleChargePowerKw: DEFAULT_PRESET.maxVehicleChargePowerKw,
  preferredConnectorCode: DEFAULT_PRESET.preferredConnectorCode ?? '',
  corridorBufferMeters: 3_000,
  maxStops: 3,
  openNow: true,
  rankingPreset: RankingPriorityPreset.BALANCED,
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
  const [tripPlannerDraft, setTripPlannerDraft] = useState<TripPlannerDraftState>(
    INITIAL_TRIP_PLANNER_DRAFT,
  );
  const [tripPlanResult, setTripPlanResult] = useState<EvTripPlanResponse | null>(null);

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
      tripPlannerDraft,
      setTripPlannerDraft,
      tripPlanResult,
      setTripPlanResult,
    }),
    [
      bestStationDraft,
      bestStationResult,
      expandedBreakdownId,
      pointToPointDraft,
      tripPlanResult,
      tripPlannerDraft,
    ],
  );

  return <RoutingSessionContext.Provider value={value}>{children}</RoutingSessionContext.Provider>;
}
