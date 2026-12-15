import { ArrowLeft, Lock, ShieldAlert } from 'lucide-react';
import type { ReactNode } from 'react';
import { Outlet, useNavigate } from 'react-router-dom';

import { useAuth } from '@/features/auth/context/authContext';
import { Button, Card, Skeleton } from '@/shared/components/ui';
import { ROUTE_PATHS } from '@/shared/constants/routes';

export interface AdminGuardProps {
  children?: ReactNode;
}

export function AdminGuard({ children }: AdminGuardProps) {
  const { isAuthenticated, isAdmin, isRestoringSession, openAuthModal } = useAuth();
  const navigate = useNavigate();

  if (isRestoringSession) {
    return (
      <div className="flex min-h-dvh items-center justify-center bg-canvas p-4">
        <Card className="w-full max-w-md space-y-3">
          <Skeleton className="h-6 w-48" />
          <Skeleton className="h-4 w-full" />
          <Skeleton className="h-10 w-full" />
        </Card>
      </div>
    );
  }

  if (!isAuthenticated) {
    return (
      <div className="flex min-h-dvh items-center justify-center bg-canvas p-4">
        <Card className="w-full max-w-md space-y-4 text-center">
          <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-2xl bg-brand-soft text-brand">
            <Lock className="h-6 w-6" aria-hidden="true" />
          </div>

          <div className="space-y-1.5">
            <h1 className="text-lg font-semibold text-ink-primary">
              Yêu cầu đăng nhập Quản trị viên
            </h1>
            <p className="text-sm text-ink-secondary leading-relaxed">
              Khu vực quản trị hạ tầng và hệ thống chỉ dành cho tài khoản Quản trị viên EVRoute.
            </p>
          </div>

          <div className="flex flex-col sm:flex-row gap-2.5 pt-1">
            <Button
              fullWidth
              onClick={() =>
                openAuthModal({
                  tab: 'login',
                  promptMessage: 'Đăng nhập bằng tài khoản Quản trị viên để truy cập khu vực này.',
                })
              }
            >
              Đăng nhập ngay
            </Button>
            <Button
              variant="secondary"
              fullWidth
              leftIcon={<ArrowLeft className="h-4 w-4" />}
              onClick={() => navigate(ROUTE_PATHS.EXPLORE)}
            >
              Về bản đồ
            </Button>
          </div>
        </Card>
      </div>
    );
  }

  if (!isAdmin) {
    return (
      <div className="flex min-h-dvh items-center justify-center bg-canvas p-4">
        <Card className="w-full max-w-md space-y-4 text-center">
          <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-2xl bg-status-danger-bg text-status-danger">
            <ShieldAlert className="h-6 w-6" aria-hidden="true" />
          </div>

          <div className="space-y-1.5">
            <h1 className="text-lg font-semibold text-ink-primary">Không có quyền truy cập</h1>
            <p className="text-sm text-ink-secondary leading-relaxed">
              Tài khoản hiện tại không có quyền Quản trị viên. Bạn vẫn có thể sử dụng đầy đủ tính
              năng bản đồ, tìm trạm sạc và dẫn đường EVRoute.
            </p>
          </div>

          <Button
            fullWidth
            variant="secondary"
            leftIcon={<ArrowLeft className="h-4 w-4" />}
            onClick={() => navigate(ROUTE_PATHS.EXPLORE)}
          >
            Quay lại bản đồ EVRoute
          </Button>
        </Card>
      </div>
    );
  }

  return children ? <>{children}</> : <Outlet />;
}
