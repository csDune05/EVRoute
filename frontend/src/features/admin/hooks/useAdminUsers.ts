import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';

import {
  listAdminUsers,
  updateAdminUserRole,
  updateAdminUserStatus,
} from '@/features/admin/api/adminUsersApi';
import type { AdminUserQueryParams } from '@/features/admin/types/admin.types';
import { isApiProblemError } from '@/shared/api/problemDetails';
import type { UserRole, UserStatus } from '@/shared/constants/evEnums';
import { USER_ROLE_LABELS, USER_STATUS_LABELS } from '@/shared/constants/labels';
import { useToast } from '@/shared/hooks/toastContext';

export const ADMIN_USERS_QUERY_KEY = ['admin', 'users'] as const;

export function useAdminUsersList(query: AdminUserQueryParams, enabled = true) {
  return useQuery({
    queryKey: [...ADMIN_USERS_QUERY_KEY, query],
    queryFn: ({ signal }) => listAdminUsers(query, signal),
    enabled,
    staleTime: 30_000,
    retry: false,
  });
}

export function useAdminUserMutations() {
  const queryClient = useQueryClient();
  const { pushToast } = useToast();

  const statusMutation = useMutation({
    mutationFn: ({ userId, status }: { userId: string; status: UserStatus }) =>
      updateAdminUserStatus(userId, { status }),
    onSuccess: (updated) => {
      void queryClient.invalidateQueries({ queryKey: ADMIN_USERS_QUERY_KEY });
      pushToast({
        title: 'Đã cập nhật trạng thái tài khoản',
        description: `${updated.fullName} hiện ở trạng thái ${USER_STATUS_LABELS[updated.status]}.`,
        tone: 'ok',
      });
    },
    onError: (error: unknown) => {
      pushToast({
        title: 'Không thể cập nhật trạng thái',
        description: isApiProblemError(error) ? error.detail : 'Vui lòng thử lại sau.',
        tone: 'danger',
      });
    },
  });

  const roleMutation = useMutation({
    mutationFn: ({ userId, role }: { userId: string; role: UserRole }) =>
      updateAdminUserRole(userId, { role }),
    onSuccess: (updated) => {
      void queryClient.invalidateQueries({ queryKey: ADMIN_USERS_QUERY_KEY });
      pushToast({
        title: 'Đã cập nhật phân quyền',
        description: `${updated.fullName} hiện có vai trò ${USER_ROLE_LABELS[updated.role]}.`,
        tone: 'ok',
      });
    },
    onError: (error: unknown) => {
      pushToast({
        title: 'Không thể cập nhật vai trò',
        description: isApiProblemError(error) ? error.detail : 'Vui lòng thử lại sau.',
        tone: 'danger',
      });
    },
  });

  return {
    statusMutation,
    roleMutation,
  };
}
