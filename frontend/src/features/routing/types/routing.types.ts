import type {
  AvailabilityFreshness,
  AvailabilityState,
  ChargingCurrentType,
  CriterionDataStatus,
  OpeningStatus,
  RankingCriterion,
  RankingPriorityPreset,
  RouteObjective,
  ServicePriceType,
  StationServiceType,
  StationStatus,
  VehicleProfileCode,
} from '@/shared/constants/evEnums';
import type { GeoJsonLineString, GeoPoint } from '@/shared/types/common.types';

export interface VehicleProfileResponse {
  id: number;
  code: VehicleProfileCode;
  name: string;
  active: boolean;
}

export interface SnappedPoint {
  requestedLocation: GeoPoint;
  snappedLocation: GeoPoint;
  nodeId: number;
  snapDistanceMeters: number;
}

export interface RouteSummary {
  distanceMeters: number;
  durationSeconds: number;
  edgeCount: number;
}

export interface RouteStep {
  sequence: number;
  edgeId: number;
  roadName: string | null;
  roadRef: string | null;
  distanceMeters: number;
  durationSeconds: number;
  bridge?: boolean;
  tunnel?: boolean;
}

export interface PointToPointRouteRequest {
  origin: GeoPoint;
  destination: GeoPoint;
  vehicleProfile: VehicleProfileCode;
  objective?: RouteObjective;
  includeGeometry?: boolean;
  includeSteps?: boolean;
}

export interface PointToPointRouteResponse {
  vehicleProfile: VehicleProfileCode;
  objective: RouteObjective;
  originSnap: SnappedPoint;
  destinationSnap: SnappedPoint;
  summary: RouteSummary;
  geometry: GeoJsonLineString | null;
  steps: RouteStep[];
  generatedAt: string;
}

export interface StationCandidateFilter {
  serviceTypes?: StationServiceType[];
  connectorTypeCodes?: string[];
  currentTypes?: ChargingCurrentType[];
  minPowerKw?: number;
  priceType?: ServicePriceType;
  maxPriceAmount?: number;
  openNow?: boolean;
  includeUnknownOpeningHours?: boolean;
  requireKnownAvailability?: boolean;
  minAvailablePorts?: number | null;
  excludeLowConfidenceCoordinates?: boolean;
  bookableOnly?: boolean;
}

export interface RankingWeights {
  distance: number;
  travelTime: number;
  price: number;
  power: number;
  availability: number;
}

export interface StationRankingPreference {
  priorityPreset: RankingPriorityPreset;
  weights?: RankingWeights;
}

export interface BestStationRouteRequest {
  origin: GeoPoint;
  vehicleProfile: VehicleProfileCode;
  routeObjective?: RouteObjective;
  searchRadiusMeters?: number;
  maxCandidates?: number;
  limit?: number;
  includeGeometry?: boolean;
  filters?: StationCandidateFilter;
  ranking?: StationRankingPreference;
}

export interface CriterionScore {
  criterion: RankingCriterion;
  weight: number;
  rawValue: number | null;
  normalizedScore: number;
  weightedScore: number;
  dataStatus: CriterionDataStatus;
}

export interface StationCandidateSnapshot {
  stationId: string;
  name: string;
  address: string;
  location: GeoPoint;
  status: StationStatus;
  bookable: boolean;
  serviceTypes: StationServiceType[];
  connectorTypeCodes: string[];
  currentTypes: ChargingCurrentType[];
  maximumPowerKw: number | null;
  openingStatus: OpeningStatus;
  effectivePriceType: ServicePriceType | null;
  effectivePriceAmount: number | null;
  effectivePriceCurrency: string | null;
  availabilityState: AvailabilityState;
  availabilityFreshness: AvailabilityFreshness;
  totalAvailablePorts: number | null;
  totalReadyBatteries: number | null;
  availabilityObservedAt: string | null;
}

export interface RankedStationRoute {
  rank: number;
  totalScore: number;
  scoreBreakdown: CriterionScore[];
  station: StationCandidateSnapshot;
  route: RouteSummary;
  geometry: GeoJsonLineString | null;
}

export interface BestStationRouteResponse {
  vehicleProfile: VehicleProfileCode;
  routeObjective: RouteObjective;
  originSnap: SnappedPoint;
  effectiveWeights: RankingWeights;
  evaluatedCandidateCount: number;
  recommendations: RankedStationRoute[];
  generatedAt: string;
}

export interface VehicleEnergyProfile {
  batteryCapacityKwh: number;
  currentSocPercent: number;
  minArrivalSocPercent?: number;
  targetChargeSocPercent?: number;
  consumptionKwhPer100Km: number;
  maxVehicleChargePowerKw?: number | null;
}

export interface EvTripPlanRequest {
  origin: GeoPoint;
  destination: GeoPoint;
  vehicleProfile: VehicleProfileCode;
  routeObjective?: RouteObjective;
  vehicleEnergy: VehicleEnergyProfile;
  corridorBufferMeters?: number;
  maxStops?: number;
  includeGeometry?: boolean;
  stationFilters?: StationCandidateFilter;
  ranking?: StationRankingPreference;
  viaStationIds?: string[];
}

export interface TripLeg {
  legIndex: number;
  fromLabel: string;
  toLabel: string;
  distanceMeters: number;
  durationSeconds: number;
  energyConsumedKwh: number;
  departureSocPercent: number;
  arrivalSocPercent: number;
  geometry: GeoJsonLineString | null;
}

export interface PlannedChargingStop {
  stopOrder: number;
  station: StationCandidateSnapshot;
  arrivalSocPercent: number;
  targetSocPercent: number;
  energyAddedKwh: number;
  estimatedChargePowerKw: number;
  estimatedChargingSeconds: number;
  detourDistanceMeters: number;
  scoreBreakdown: CriterionScore[];
}

export interface EvTripPlanResponse {
  vehicleProfile: VehicleProfileCode;
  routeObjective: RouteObjective;
  feasible?: boolean;
  infeasibilityReason?: string | null;
  chargingRequired: boolean;
  totalDistanceMeters: number;
  totalDrivingSeconds: number;
  totalChargingSeconds: number;
  totalTripSeconds: number;
  estimatedTotalEnergyKwh: number;
  startingSocPercent: number;
  estimatedFinalArrivalSocPercent: number;
  legs: TripLeg[];
  chargingStops: PlannedChargingStop[];
  generatedAt: string;
}
