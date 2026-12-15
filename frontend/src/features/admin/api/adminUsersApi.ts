import type {
  AdminUserPageResponse,
  AdminUserQueryParams,
  UpdateUserRoleRequest,
  UpdateUserStatusRequest,
} from '@/features/admin/types/admin.types';
import type { UserProfileResponse } from '@/features/auth';
import { API_PREFIX, httpClient } from '@/shared/api/httpClient';

export async function listAdminUsers(
  query: AdminUserQueryParams,
  signal?: AbortSignal,
): Promise<AdminUserPageResponse> {
  const params: Record<string, string | number> = {};

  if (query.keyword && query.keyword.trim().length > 0) {
    params.keyword = query.keyword.trim();
  }
  if (query.role) {
    params.role = query.role;
  }
  if (query.status) {
    params.status = query.status;
  }
  if (query.page !== undefined) {
    params.page = query.page;
  }
  if (query.size !== undefined) {
    params.size = query.size;
  }

  const response = await httpClient.get<AdminUserPageResponse>(
    `${API_PREFIX.IAM}/admin/users`,
    { params, signal },
  );

  return response.data;
}

export async function updateAdminUserStatus(
  userId: string,
  payload: UpdateUserStatusRequest,
): Promise<UserProfileResponse> {
  const response = await httpClient.patch<UserProfileResponse>(
    `${API_PREFIX.IAM}/admin/users/${encodeURIComponent(userId)}/status`,
    payload,
  );

  return response.data;
}

export async function updateAdminUserRole(
  userId: string,
  payload: UpdateUserRoleRequest,
): Promise<UserProfileResponse> {
  const response = await httpClient.patch<UserProfileResponse>(
    `${API_PREFIX.IAM}/admin/users/${encodeURIComponent(userId)}/role`,
    payload,
  );

  return response.data;
}
