import type { UserProfileResponse } from '@/features/auth';
import type { DailyOpeningHours } from '@/features/stations';
import type {
  ChargingCurrentType,
  ServicePriceType,
  ServiceStatus,
  StationServiceType,
  StationStatus,
  UserRole,
  UserStatus,
} from '@/shared/constants/evEnums';
import type { GeoPoint, PageResponse } from '@/shared/types/common.types';

export interface ChargingCapabilityWriteRequest {
  connectorTypeCode?: string | null;
  currentType: ChargingCurrentType;
  maxPowerKw?: number | null;
  totalChargerCount?: number | null;
  operationalChargerCount?: number | null;
  totalPortCount?: number | null;
  operationalPortCount?: number | null;
  availablePortCount?: number | null;
  availabilityObservedAt?: string | null;
  note?: string | null;
}

export interface SwapCapabilityWriteRequest {
  compatibleBatteryType?: string | null;
  batteryCapacityKwh?: number | null;
  totalCabinetCount?: number | null;
  operationalCabinetCount?: number | null;
  totalSlotCount?: number | null;
  operationalSlotCount?: number | null;
  readyBatteryCount?: number | null;
  availabilityObservedAt?: string | null;
  note?: string | null;
}

export interface ServicePriceWriteRequest {
  priceType: ServicePriceType;
  amount: number;
  currency?: string;
  startTime?: string | null;
  endTime?: string | null;
  description?: string | null;
}

export interface StationServiceWriteRequest {
  operatorId: string;
  serviceType: StationServiceType;
  status?: ServiceStatus;
  chargingCapabilities?: ChargingCapabilityWriteRequest[];
  swapCapabilities?: SwapCapabilityWriteRequest[];
  prices?: ServicePriceWriteRequest[];
}

export interface StationWriteRequest {
  name: string;
  address: string;
  location: GeoPoint | null;
  administrativeAreaId?: number | null;
  dataSourceId?: string | null;
  timezone?: string;
  phoneNumber?: string | null;
  imageUrl?: string | null;
  status: StationStatus;
  bookable?: boolean;
  lastVerifiedAt?: string | null;
  note?: string | null;
  openingHours?: DailyOpeningHours[];
  services: StationServiceWriteRequest[];
}

export interface ChargingAvailabilityPatchItem {
  capabilityId: string;
  operationalPortCount?: number | null;
  availablePortCount?: number | null;
}

export interface SwapAvailabilityPatchItem {
  capabilityId: string;
  operationalSlotCount?: number | null;
  readyBatteryCount?: number | null;
}

export interface UpdateStationAvailabilityRequest {
  observedAt?: string | null;
  charging?: ChargingAvailabilityPatchItem[];
  batterySwap?: SwapAvailabilityPatchItem[];
}

export interface StationImageResponse {
  stationId: string;
  imageUrl: string;
}

export interface AdminUserQueryParams {
  keyword?: string;
  role?: UserRole;
  status?: UserStatus;
  page?: number;
  size?: number;
}

export type AdminUserPageResponse = PageResponse<UserProfileResponse>;

export interface UpdateUserStatusRequest {
  status: UserStatus;
}

export interface UpdateUserRoleRequest {
  role: UserRole;
}
