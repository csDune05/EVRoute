import { createContext, useContext } from 'react';

import type {
  BestStationRouteResponse,
  EvTripPlanResponse,
  RankingWeights,
} from '@/features/routing/types/routing.types';
import type {
  RankingPriorityPreset,
  RouteObjective,
  StationServiceType,
  VehicleProfileCode,
} from '@/shared/constants/evEnums';

export interface PointToPointDraftState {
  vehicleProfile: VehicleProfileCode;
  objective: RouteObjective;
}

export interface BestStationDraftState {
  vehicleProfile: VehicleProfileCode;
  routeObjective: RouteObjective;
  searchRadiusMeters: number;
  preset: RankingPriorityPreset;
  customWeights: RankingWeights;
  serviceTypes: StationServiceType[];
  dcOnly: boolean;
  minPower60: boolean;
  openNow: boolean;
  requireAvailable: boolean;
}

export type TripVehicleSource = 'auto' | 'user-vehicle' | 'preset' | 'manual';

export interface TripPlannerDraftState {
  vehicleSource: TripVehicleSource;
  selectedUserVehicleId: string | null;
  selectedPresetId: string | null;
  vehicleProfile: VehicleProfileCode;
  routeObjective: RouteObjective;
  batteryCapacityKwh: number;
  currentSocPercent: number;
  minArrivalSocPercent: number;
  targetChargeSocPercent: number;
  consumptionKwhPer100Km: number;
  maxVehicleChargePowerKw: number | null;
  preferredConnectorCode: string;
  corridorBufferMeters: number;
  maxStops: number;
  openNow: boolean;
  rankingPreset: RankingPriorityPreset;
}

export interface RoutingSessionContextValue {
  pointToPointDraft: PointToPointDraftState;
  setPointToPointDraft: (
    updater:
      | PointToPointDraftState
      | ((prev: PointToPointDraftState) => PointToPointDraftState),
  ) => void;
  bestStationDraft: BestStationDraftState;
  setBestStationDraft: (
    updater:
      | BestStationDraftState
      | ((prev: BestStationDraftState) => BestStationDraftState),
  ) => void;
  bestStationResult: BestStationRouteResponse | null;
  setBestStationResult: (result: BestStationRouteResponse | null) => void;
  expandedBreakdownId: string | null;
  setExpandedBreakdownId: (stationId: string | null) => void;
  tripPlannerDraft: TripPlannerDraftState;
  setTripPlannerDraft: (
    updater:
      | TripPlannerDraftState
      | ((prev: TripPlannerDraftState) => TripPlannerDraftState),
  ) => void;
  tripPlanResult: EvTripPlanResponse | null;
  setTripPlanResult: (result: EvTripPlanResponse | null) => void;
}

export const RoutingSessionContext = createContext<RoutingSessionContextValue | null>(null);

export function useRoutingSession(): RoutingSessionContextValue {
  const context = useContext(RoutingSessionContext);
  if (!context) {
    throw new Error('useRoutingSession phải được sử dụng bên trong RoutingSessionProvider.');
  }

  return context;
}
