import { API_PREFIX, httpClient } from '@/shared/api/httpClient';

import type {
  AuthResponse,
  ChangePasswordRequest,
  LoginRequest,
  LogoutRequest,
  RefreshTokenRequest,
  RegisterRequest,
  UpdateProfileRequest,
  UserProfileResponse,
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
