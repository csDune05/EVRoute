import type { UserRole, UserStatus, VehicleProfileCode } from '@/shared/constants/evEnums';

export interface UserProfileResponse {
  id: string;
  email: string;
  fullName: string;
  phoneNumber: string | null;
  role: UserRole;
  status: UserStatus;
  lastLoginAt: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface AuthResponse {
  tokenType: string;
  accessToken: string;
  refreshToken: string;
  expiresInSeconds: number;
  user: UserProfileResponse;
}

export interface RegisterRequest {
  email: string;
  password: string;
  fullName: string;
  phoneNumber?: string | null;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface RefreshTokenRequest {
  refreshToken: string;
}

export interface LogoutRequest {
  refreshToken: string;
}

export interface UpdateProfileRequest {
  fullName: string;
  phoneNumber?: string | null;
}

export interface ChangePasswordRequest {
  currentPassword: string;
  newPassword: string;
}

export interface SaveFavoriteStationRequest {
  note?: string | null;
}

export interface FavoriteStationResponse {
  stationId: string;
  note: string | null;
  createdAt: string;
}

export interface UpsertUserVehicleRequest {
  nickname: string;
  vehicleProfileCode: VehicleProfileCode;
  batteryCapacityKwh: number;
  consumptionKwhPer100km: number;
  preferredConnectorCode?: string | null;
  isDefault?: boolean;
}

export interface UserVehicleResponse {
  id: string;
  nickname: string;
  vehicleProfileCode: VehicleProfileCode;
  batteryCapacityKwh: number;
  consumptionKwhPer100km: number;
  preferredConnectorCode: string | null;
  isDefault: boolean;
  createdAt: string;
  updatedAt: string;
}
