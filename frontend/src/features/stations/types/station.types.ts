import type {
  AvailabilityFreshness,
  AvailabilityState,
  ChargingCurrentType,
  DayOfWeek,
  OpeningPeriodType,
  OpeningStatus,
  ServicePriceType,
  ServiceStatus,
  StationServiceType,
  StationStatus,
} from '@/shared/constants/evEnums';
import type { GeoPoint, PageMetadata, PageResponse } from '@/shared/types/common.types';

export interface AdministrativeAreaSummary {
  id: number;
  code: string;
  name: string;
  cityName: string;
  areaType: string | null;
}

export interface AdministrativeArea extends AdministrativeAreaSummary {
  active: boolean;
}

export interface OperatorSummary {
  id: string;
  name: string;
}

export interface Operator extends OperatorSummary {
  websiteUrl: string | null;
  phoneNumber: string | null;
}

export interface ConnectorTypeSummary {
  code: string;
  displayName: string;
}

export interface ConnectorType extends ConnectorTypeSummary {
  id: number;
  description: string | null;
}

export interface Money {
  amount: number;
  currency: string;
}

export interface PriceSummary {
  priceType: ServicePriceType;
  money: Money;
}

export interface StationMapPin {
  id: string;
  name: string;
  location: GeoPoint;
  status: StationStatus;
  bookable?: boolean;
  serviceTypes: StationServiceType[];
  maximumPowerKw: number | null;
  openingStatus: OpeningStatus;
}

export interface StationMapPinResponse {
  items: StationMapPin[];
  totalElements: number;
  truncated: boolean;
}

export interface StationSummary {
  id: string;
  name: string;
  address: string;
  location: GeoPoint | null;
  administrativeArea: AdministrativeAreaSummary | null;
  timezone: string;
  status: StationStatus;
  bookable?: boolean;
  serviceTypes: StationServiceType[];
  operators: OperatorSummary[];
  connectorTypes: ConnectorTypeSummary[];
  maximumPowerKw: number | null;
  openingStatus: OpeningStatus;
  referencePrices: PriceSummary[];
  phoneNumber: string | null;
  imageUrl: string | null;
  lastVerifiedAt: string | null;
  updatedAt: string;
}

export interface NearbyStationSummary extends StationSummary {
  location: GeoPoint;
  distanceMeters: number;
}

export type StationSearchResponse = PageResponse<StationSummary>;

export interface NearbyStationResponse {
  origin: GeoPoint;
  radiusMeters: number;
  items: NearbyStationSummary[];
  page: PageMetadata;
}

export interface OpeningPeriod {
  periodNumber: number;
  type: OpeningPeriodType;
  opensAt: string | null;
  closesAt: string | null;
}

export interface DailyOpeningHours {
  dayOfWeek: DayOfWeek;
  periods: OpeningPeriod[];
}

export interface ServicePrice {
  id: string;
  priceType: ServicePriceType;
  money: Money;
  startTime: string | null;
  endTime: string | null;
  description: string | null;
  updatedAt: string;
}

export interface ChargingCapability {
  id: string;
  connectorType: ConnectorTypeSummary | null;
  currentType: ChargingCurrentType;
  maxPowerKw: number | null;
  totalChargerCount: number | null;
  operationalChargerCount: number | null;
  totalPortCount: number | null;
  operationalPortCount: number | null;
  availablePortCount: number | null;
  availabilityState: AvailabilityState;
  availabilityFreshness: AvailabilityFreshness;
  availabilityObservedAt: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface SwapCapability {
  id: string;
  compatibleBatteryType: string | null;
  batteryCapacityKwh: number | null;
  totalCabinetCount: number | null;
  operationalCabinetCount: number | null;
  totalSlotCount: number | null;
  operationalSlotCount: number | null;
  readyBatteryCount: number | null;
  availabilityState: AvailabilityState;
  availabilityFreshness: AvailabilityFreshness;
  availabilityObservedAt: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface StationService {
  id: string;
  operator: OperatorSummary;
  serviceType: StationServiceType;
  status: ServiceStatus;
  statusUpdatedAt: string | null;
  chargingCapabilities: ChargingCapability[];
  swapCapabilities: SwapCapability[];
  prices: ServicePrice[];
  createdAt: string;
  updatedAt: string;
}

export interface StationDetail extends StationSummary {
  openingHoursKnown: boolean;
  openingHours: DailyOpeningHours[];
  services: StationService[];
  createdAt: string;
}

export interface ChargingAvailabilityItem {
  capabilityId: string;
  connectorTypeCode: string | null;
  maxPowerKw: number | null;
  operationalPortCount: number | null;
  availablePortCount: number | null;
  state: AvailabilityState;
  freshness: AvailabilityFreshness;
  observedAt: string | null;
}

export interface SwapAvailabilityItem {
  capabilityId: string;
  compatibleBatteryType: string | null;
  operationalSlotCount: number | null;
  readyBatteryCount: number | null;
  state: AvailabilityState;
  freshness: AvailabilityFreshness;
  observedAt: string | null;
}

export interface ServiceAvailability {
  serviceId: string;
  serviceType: StationServiceType;
  serviceStatus: ServiceStatus;
  state: AvailabilityState;
  charging: ChargingAvailabilityItem[];
  batterySwap: SwapAvailabilityItem[];
}

export interface StationAvailability {
  stationId: string;
  stationStatus: StationStatus;
  state: AvailabilityState;
  services: ServiceAvailability[];
  generatedAt: string;
}

export interface StationFilterState {
  serviceTypes: StationServiceType[];
  currentTypes: ChargingCurrentType[];
  operatorIds: string[];
  connectorTypeCodes: string[];
  administrativeAreaIds: number[];
  minPowerKw: number | null;
  openNow: boolean;
  includeUnknownOpeningHours: boolean;
  hasPrice: boolean;
  bookableOnly: boolean;
  favoritesOnly: boolean;
}

export interface StationBaseFilterParams {
  q?: string;
  bbox?: string;
  administrativeAreaIds?: number[];
  operatorIds?: string[];
  serviceTypes?: StationServiceType[];
  connectorTypeCodes?: string[];
  currentTypes?: ChargingCurrentType[];
  minPowerKw?: number;
  maxPowerKw?: number;
  priceType?: ServicePriceType;
  maxPriceAmount?: number;
  hasPrice?: boolean;
  openNow?: boolean;
  includeUnknownOpeningHours?: boolean;
  bookable?: boolean;
  statuses?: StationStatus[];
}

export interface StationMapPinsQueryParams extends StationBaseFilterParams {
  limit?: number;
}

export interface StationSearchQueryParams extends StationBaseFilterParams {
  page?: number;
  size?: number;
  sort?:
    | 'name,asc'
    | 'name,desc'
    | 'maxPowerKw,desc'
    | 'maxPowerKw,asc'
    | 'updatedAt,desc'
    | 'updatedAt,asc';
}

export interface NearbyStationsQueryParams extends Omit<StationBaseFilterParams, 'q' | 'bbox'> {
  latitude: number;
  longitude: number;
  radiusMeters?: number;
  page?: number;
  size?: number;
}
