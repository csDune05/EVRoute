import type {
  ChargingCurrentType,
  OpeningStatus,
  ServicePriceType,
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
