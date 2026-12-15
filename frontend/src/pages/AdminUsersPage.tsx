import {
  AlertTriangle,
  Lock,
  Mail,
  Phone,
  RefreshCw,
  Search,
  Shield,
  Unlock,
  Users,
} from 'lucide-react';
import { useMemo, useState } from 'react';

import { useAdminUserMutations, useAdminUsersList } from '@/features/admin';
import { useAuth } from '@/features/auth';
import type { UserProfileResponse } from '@/features/auth';
import {
  Badge,
  Button,
  Card,
  EmptyState,
  ErrorBanner,
  Input,
  Modal,
  Pagination,
  Select,
  Skeleton,
} from '@/shared/components/ui';
import { UserRole, UserStatus } from '@/shared/constants/evEnums';
import { USER_ROLE_LABELS, USER_STATUS_LABELS } from '@/shared/constants/labels';
import { useDebouncedValue } from '@/shared/hooks/useDebouncedValue';
import { formatDateTime } from '@/shared/lib/formatters';

const PAGE_SIZE = 15;

type PendingUserAction =
  | { kind: 'status'; target: UserProfileResponse; nextStatus: UserStatus }
  | { kind: 'role'; target: UserProfileResponse; nextRole: UserRole }
  | null;

export function AdminUsersPage() {
  const { user: currentAdmin } = useAuth();
  const [keywordInput, setKeywordInput] = useState('');
  const [roleFilter, setRoleFilter] = useState<string>('');
  const [statusFilter, setStatusFilter] = useState<string>('');
  const [page, setPage] = useState(1);
  const [pendingAction, setPendingAction] = useState<PendingUserAction>(null);

  const debouncedKeyword = useDebouncedValue(keywordInput.trim(), 300);

  const queryParams = useMemo(
    () => ({
      keyword: debouncedKeyword || undefined,
      role: roleFilter ? (roleFilter as UserRole) : undefined,
      status: statusFilter ? (statusFilter as UserStatus) : undefined,
      page,
      size: PAGE_SIZE,
    }),
    [debouncedKeyword, page, roleFilter, statusFilter],
  );

  const usersQuery = useAdminUsersList(queryParams);
  const { statusMutation, roleMutation } = useAdminUserMutations();

  const items = usersQuery.data?.items ?? [];
  const pageMeta = usersQuery.data?.page;

  const roleOptions = useMemo(
    () => [
      { value: '', label: 'Mọi vai trò' },
      { value: UserRole.USER, label: USER_ROLE_LABELS.USER },
      { value: UserRole.ADMIN, label: USER_ROLE_LABELS.ADMIN },
    ],
    [],
  );

  const statusOptions = useMemo(
    () => [
      { value: '', label: 'Mọi trạng thái' },
      { value: UserStatus.ACTIVE, label: USER_STATUS_LABELS.ACTIVE },
      { value: UserStatus.LOCKED, label: USER_STATUS_LABELS.LOCKED },
    ],
    [],
  );

  const handleConfirmAction = async () => {
    if (!pendingAction) {
      return;
    }

    try {
      if (pendingAction.kind === 'status') {
        await statusMutation.mutateAsync({
          userId: pendingAction.target.id,
          status: pendingAction.nextStatus,
        });
      } else {
        await roleMutation.mutateAsync({
          userId: pendingAction.target.id,
          role: pendingAction.nextRole,
        });
      }
      setPendingAction(null);
    } catch {
      // Toast error is shown by the mutation hook.
    }
  };

  const isMutating = statusMutation.isPending || roleMutation.isPending;

  return (
    <div className="mx-auto max-w-6xl space-y-5">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="ev-title-page">Quản lý tài khoản</h1>
          <p className="mt-1 ev-body">
            Tra cứu thành viên, khóa/mở khóa tài khoản và phân quyền quản trị viên hệ thống.
          </p>
        </div>

        <Button
          variant="secondary"
          size="sm"
          isLoading={usersQuery.isFetching}
          leftIcon={<RefreshCw className="h-3.5 w-3.5" />}
          onClick={() => void usersQuery.refetch()}
        >
          Làm mới
        </Button>
      </div>

      {/* Bộ lọc tài khoản */}
      <Card padding="sm" className="grid grid-cols-1 md:grid-cols-12 gap-2.5">
        <div className="md:col-span-6">
          <Input
            type="search"
            placeholder="Tìm theo email hoặc họ tên người dùng..."
            value={keywordInput}
            onChange={(event) => {
              setKeywordInput(event.target.value);
              setPage(1);
            }}
            leftAddon={<Search className="h-4 w-4" aria-hidden="true" />}
          />
        </div>

        <div className="md:col-span-3">
          <Select
            ariaLabel="Lọc theo vai trò"
            size="sm"
            options={roleOptions}
            value={roleFilter}
            onValueChange={(next) => {
              setRoleFilter(next);
              setPage(1);
            }}
          />
        </div>

        <div className="md:col-span-3">
          <Select
            ariaLabel="Lọc theo trạng thái tài khoản"
            size="sm"
            options={statusOptions}
            value={statusFilter}
            onValueChange={(next) => {
              setStatusFilter(next);
              setPage(1);
            }}
          />
        </div>
      </Card>

      {usersQuery.isError ? (
        <ErrorBanner
          error={usersQuery.error}
          onRetry={() => {
            void usersQuery.refetch();
          }}
        />
      ) : usersQuery.isLoading ? (
        <div className="space-y-2.5">
          <Skeleton className="h-20 w-full rounded-2xl" />
          <Skeleton className="h-20 w-full rounded-2xl" />
          <Skeleton className="h-20 w-full rounded-2xl" />
        </div>
      ) : items.length === 0 ? (
        <EmptyState
          icon={<Users className="h-5 w-5 text-ink-muted" aria-hidden="true" />}
          title="Không tìm thấy tài khoản phù hợp"
          description="Thử thay đổi từ khóa tìm kiếm hoặc bỏ lọc vai trò / trạng thái."
          action={
            <Button
              size="sm"
              variant="secondary"
              onClick={() => {
                setKeywordInput('');
                setRoleFilter('');
                setStatusFilter('');
                setPage(1);
              }}
            >
              Xóa bộ lọc
            </Button>
          }
        />
      ) : (
        <>
          {/* Mobile Card List (< lg) */}
          <div className="space-y-3 lg:hidden">
            {items.map((account) => {
              const isSelf = currentAdmin?.id === account.id;
              const isLocked = account.status === UserStatus.LOCKED;
              const nextRole = account.role === UserRole.ADMIN ? UserRole.USER : UserRole.ADMIN;

              return (
                <Card key={account.id} padding="sm" className="space-y-2.5">
                  <div className="flex items-start justify-between gap-2">
                    <div className="min-w-0">
                      <div className="flex items-center gap-1.5">
                        <p className="ev-title-card truncate">{account.fullName}</p>
                        {isSelf && (
                          <Badge tone="unknown" size="sm">
                            Bạn
                          </Badge>
                        )}
                      </div>
                      <p className="ev-caption flex items-center gap-1 truncate mt-0.5">
                        <Mail className="h-3 w-3 shrink-0" aria-hidden="true" />
                        <span className="truncate">{account.email}</span>
                      </p>
                      {account.phoneNumber && (
                        <p className="ev-caption flex items-center gap-1 mt-0.5 tabular-nums">
                          <Phone className="h-3 w-3 shrink-0" aria-hidden="true" />
                          <span>{account.phoneNumber}</span>
                        </p>
                      )}
                    </div>

                    <div className="flex flex-col items-end gap-1 shrink-0">
                      <Badge
                        tone={account.role === UserRole.ADMIN ? 'brand' : 'route'}
                        size="sm"
                        icon={<Shield className="h-3 w-3" aria-hidden="true" />}
                      >
                        {USER_ROLE_LABELS[account.role]}
                      </Badge>
                      <Badge tone={isLocked ? 'danger' : 'ok'} size="sm" dot>
                        {USER_STATUS_LABELS[account.status]}
                      </Badge>
                    </div>
                  </div>

                  <p className="ev-caption">
                    Đăng nhập gần nhất:{' '}
                    {account.lastLoginAt ? formatDateTime(account.lastLoginAt) : 'Chưa ghi nhận'}
                  </p>

                  {isSelf ? (
                    <p className="ev-caption rounded-lg bg-canvas px-2.5 py-1.5 text-ink-muted">
                      Không thể tự khóa hoặc hạ quyền chính tài khoản đang đăng nhập.
                    </p>
                  ) : (
                    <div className="flex flex-wrap items-center gap-2 pt-2 border-t border-border/70">
                      <Button
                        size="sm"
                        variant="secondary"
                        leftIcon={<Shield className="h-3.5 w-3.5" />}
                        onClick={() =>
                          setPendingAction({ kind: 'role', target: account, nextRole })
                        }
                      >
                        {nextRole === UserRole.ADMIN ? 'Nâng Quản trị' : 'Chuyển Thành viên'}
                      </Button>

                      <Button
                        size="sm"
                        variant={isLocked ? 'secondary' : 'danger'}
                        leftIcon={
                          isLocked ? (
                            <Unlock className="h-3.5 w-3.5" />
                          ) : (
                            <Lock className="h-3.5 w-3.5" />
                          )
                        }
                        onClick={() =>
                          setPendingAction({
                            kind: 'status',
                            target: account,
                            nextStatus: isLocked ? UserStatus.ACTIVE : UserStatus.LOCKED,
                          })
                        }
                      >
                        {isLocked ? 'Mở khóa' : 'Khóa'}
                      </Button>
                    </div>
                  )}
                </Card>
              );
            })}
          </div>

          {/* Desktop Table (>= lg) */}
          <Card padding="none" className="hidden lg:block overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse">
                <thead>
                  <tr className="border-b border-border bg-canvas text-[11px] font-semibold uppercase tracking-wide text-ink-muted">
                    <th className="px-4 py-3">Tài khoản</th>
                    <th className="px-3 py-3">Vai trò</th>
                    <th className="px-3 py-3">Trạng thái</th>
                    <th className="px-3 py-3">Đăng nhập gần nhất</th>
                    <th className="px-4 py-3 text-right">Thao tác</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-border/70">
                  {items.map((account) => {
                    const isSelf = currentAdmin?.id === account.id;
                    const isLocked = account.status === UserStatus.LOCKED;
                    const nextRole =
                      account.role === UserRole.ADMIN ? UserRole.USER : UserRole.ADMIN;

                    return (
                      <tr key={account.id} className="hover:bg-canvas/60 transition-colors">
                        <td className="px-4 py-3">
                          <div className="flex items-center gap-1.5">
                            <p className="ev-title-card">{account.fullName}</p>
                            {isSelf && (
                              <Badge tone="unknown" size="sm">
                                Bạn
                              </Badge>
                            )}
                          </div>
                          <p className="ev-caption mt-0.5">
                            {account.email}
                            {account.phoneNumber ? ` · ${account.phoneNumber}` : ''}
                          </p>
                        </td>

                        <td className="px-3 py-3 whitespace-nowrap">
                          <Badge
                            tone={account.role === UserRole.ADMIN ? 'brand' : 'route'}
                            size="sm"
                            icon={<Shield className="h-3 w-3" aria-hidden="true" />}
                          >
                            {USER_ROLE_LABELS[account.role]}
                          </Badge>
                        </td>

                        <td className="px-3 py-3 whitespace-nowrap">
                          <Badge tone={isLocked ? 'danger' : 'ok'} size="sm" dot>
                            {USER_STATUS_LABELS[account.status]}
                          </Badge>
                        </td>

                        <td className="px-3 py-3 whitespace-nowrap ev-caption tabular-nums">
                          {account.lastLoginAt
                            ? formatDateTime(account.lastLoginAt)
                            : 'Chưa ghi nhận'}
                        </td>

                        <td className="px-4 py-3 whitespace-nowrap">
                          {isSelf ? (
                            <span className="ev-caption text-ink-muted block text-right">
                              Tài khoản hiện tại
                            </span>
                          ) : (
                            <div className="flex items-center justify-end gap-1.5">
                              <Button
                                size="sm"
                                variant="secondary"
                                leftIcon={<Shield className="h-3.5 w-3.5" />}
                                onClick={() =>
                                  setPendingAction({ kind: 'role', target: account, nextRole })
                                }
                              >
                                {nextRole === UserRole.ADMIN ? 'Nâng Quản trị' : 'Hạ Thành viên'}
                              </Button>

                              <Button
                                size="sm"
                                variant={isLocked ? 'secondary' : 'danger'}
                                leftIcon={
                                  isLocked ? (
                                    <Unlock className="h-3.5 w-3.5" />
                                  ) : (
                                    <Lock className="h-3.5 w-3.5" />
                                  )
                                }
                                onClick={() =>
                                  setPendingAction({
                                    kind: 'status',
                                    target: account,
                                    nextStatus: isLocked ? UserStatus.ACTIVE : UserStatus.LOCKED,
                                  })
                                }
                              >
                                {isLocked ? 'Mở khóa' : 'Khóa'}
                              </Button>
                            </div>
                          )}
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          </Card>

          {pageMeta && (
            <Pagination
              page={page}
              totalPages={pageMeta.totalPages}
              totalElements={pageMeta.totalElements}
              onPageChange={setPage}
            />
          )}
        </>
      )}

      {/* Modal xác nhận khóa/mở khóa hoặc đổi vai trò */}
      <Modal
        isOpen={Boolean(pendingAction)}
        onClose={() => setPendingAction(null)}
        title={
          pendingAction?.kind === 'status'
            ? pendingAction.nextStatus === UserStatus.LOCKED
              ? 'Xác nhận khóa tài khoản'
              : 'Xác nhận mở khóa tài khoản'
            : 'Xác nhận thay đổi vai trò'
        }
        size="sm"
      >
        {pendingAction && (
          <div className="space-y-4">
            <div className="flex items-start gap-3 rounded-xl border border-status-warn/30 bg-status-warn-bg/60 p-3">
              <AlertTriangle
                className="h-5 w-5 shrink-0 text-status-warn mt-0.5"
                aria-hidden="true"
              />
              <div className="space-y-1 text-xs text-ink-secondary leading-relaxed">
                <p className="font-semibold text-ink-primary">
                  {pendingAction.target.fullName} ({pendingAction.target.email})
                </p>
                {pendingAction.kind === 'status' ? (
                  <p>
                    {pendingAction.nextStatus === UserStatus.LOCKED
                      ? 'Tài khoản bị khóa sẽ không thể đăng nhập và mọi phiên làm việc hiện tại sẽ bị thu hồi.'
                      : 'Tài khoản sẽ được khôi phục quyền đăng nhập và sử dụng hệ thống bình thường.'}
                  </p>
                ) : (
                  <p>
                    Vai trò tài khoản sẽ chuyển từ{' '}
                    <strong className="text-ink-primary">
                      {USER_ROLE_LABELS[pendingAction.target.role]}
                    </strong>{' '}
                    sang{' '}
                    <strong className="text-ink-primary">
                      {USER_ROLE_LABELS[pendingAction.nextRole]}
                    </strong>
                    .
                  </p>
                )}
              </div>
            </div>

            <div className="flex items-center justify-end gap-2">
              <Button
                type="button"
                variant="secondary"
                size="sm"
                onClick={() => setPendingAction(null)}
              >
                Hủy
              </Button>
              <Button
                type="button"
                variant={
                  pendingAction.kind === 'status' && pendingAction.nextStatus === UserStatus.LOCKED
                    ? 'danger'
                    : 'primary'
                }
                size="sm"
                isLoading={isMutating}
                onClick={() => void handleConfirmAction()}
              >
                Xác nhận
              </Button>
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
}
