import { API_PREFIX, httpClient } from '@/shared/api/httpClient';

import type {
  AuthResponse,
  ChangePasswordRequest,
  FavoriteStationResponse,
  LoginRequest,
  LogoutRequest,
  RefreshTokenRequest,
  RegisterRequest,
  SaveFavoriteStationRequest,
  UpdateProfileRequest,
  UpsertUserVehicleRequest,
  UserProfileResponse,
  UserVehicleResponse,
} from '@/features/auth/types/auth.types';

export async function registerUser(payload: RegisterRequest): Promise<AuthResponse> {
  const response = await httpClient.post<AuthResponse>(`${API_PREFIX.IAM}/auth/register`, payload);

  return response.data;
}

export async function loginUser(payload: LoginRequest): Promise<AuthResponse> {
  const response = await httpClient.post<AuthResponse>(`${API_PREFIX.IAM}/auth/login`, payload);

  return response.data;
}

export async function refreshAuthToken(payload: RefreshTokenRequest): Promise<AuthResponse> {
  const response = await httpClient.post<AuthResponse>(`${API_PREFIX.IAM}/auth/refresh`, payload);

  return response.data;
}

export async function logoutSession(payload: LogoutRequest): Promise<void> {
  await httpClient.post(`${API_PREFIX.IAM}/auth/logout`, payload);
}

export async function logoutAllSessions(): Promise<void> {
  await httpClient.post(`${API_PREFIX.IAM}/auth/logout-all`);
}

export async function getCurrentUserProfile(signal?: AbortSignal): Promise<UserProfileResponse> {
  const response = await httpClient.get<UserProfileResponse>(`${API_PREFIX.IAM}/users/me`, {
    signal,
  });

  return response.data;
}

export async function updateCurrentUserProfile(
  payload: UpdateProfileRequest,
): Promise<UserProfileResponse> {
  const response = await httpClient.patch<UserProfileResponse>(
    `${API_PREFIX.IAM}/users/me`,
    payload,
  );

  return response.data;
}

export async function changeCurrentUserPassword(payload: ChangePasswordRequest): Promise<void> {
  await httpClient.post(`${API_PREFIX.IAM}/users/me/change-password`, payload);
}

export async function listMyFavoriteStations(
  signal?: AbortSignal,
): Promise<FavoriteStationResponse[]> {
  const response = await httpClient.get<FavoriteStationResponse[]>(
    `${API_PREFIX.IAM}/users/me/favorites`,
    { signal },
  );

  return response.data;
}

export async function saveFavoriteStation(
  stationId: string,
  payload?: SaveFavoriteStationRequest,
): Promise<FavoriteStationResponse> {
  const response = await httpClient.put<FavoriteStationResponse>(
    `${API_PREFIX.IAM}/users/me/favorites/${encodeURIComponent(stationId)}`,
    payload ?? {},
  );

  return response.data;
}

export async function removeFavoriteStation(stationId: string): Promise<void> {
  await httpClient.delete(
    `${API_PREFIX.IAM}/users/me/favorites/${encodeURIComponent(stationId)}`,
  );
}

export async function listMyVehicles(signal?: AbortSignal): Promise<UserVehicleResponse[]> {
  const response = await httpClient.get<UserVehicleResponse[]>(
    `${API_PREFIX.IAM}/users/me/vehicles`,
    { signal },
  );

  return response.data;
}

export async function createMyVehicle(
  payload: UpsertUserVehicleRequest,
): Promise<UserVehicleResponse> {
  const response = await httpClient.post<UserVehicleResponse>(
    `${API_PREFIX.IAM}/users/me/vehicles`,
    payload,
  );

  return response.data;
}

export async function updateMyVehicle(
  vehicleId: string,
  payload: UpsertUserVehicleRequest,
): Promise<UserVehicleResponse> {
  const response = await httpClient.put<UserVehicleResponse>(
    `${API_PREFIX.IAM}/users/me/vehicles/${encodeURIComponent(vehicleId)}`,
    payload,
  );

  return response.data;
}

export async function deleteMyVehicle(vehicleId: string): Promise<void> {
  await httpClient.delete(`${API_PREFIX.IAM}/users/me/vehicles/${encodeURIComponent(vehicleId)}`);
}
