import {
  ArrowLeft,
  ChevronRight,
  LayoutDashboard,
  LogOut,
  MapPin,
  Menu,
  ShieldCheck,
  Users,
  X,
} from 'lucide-react';
import type { LucideIcon } from 'lucide-react';
import { useState } from 'react';
import { Outlet, useLocation, useNavigate } from 'react-router-dom';

import { useAuth } from '@/features/auth';
import { ROUTE_PATHS } from '@/shared/constants/routes';
import { cn } from '@/shared/lib/cn';

interface AdminNavItem {
  path: string;
  label: string;
  icon: LucideIcon;
  exact?: boolean;
}

const ADMIN_NAV_ITEMS: AdminNavItem[] = [
  { path: ROUTE_PATHS.ADMIN, label: 'Tổng quan & Hệ thống', icon: LayoutDashboard, exact: true },
  { path: ROUTE_PATHS.ADMIN_STATIONS, label: 'Quản lý trạm sạc', icon: MapPin },
  { path: ROUTE_PATHS.ADMIN_USERS, label: 'Quản lý tài khoản', icon: Users },
];

export function AdminLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [isSidebarOpen, setIsSidebarOpen] = useState(false);

  const handleLogout = async () => {
    await logout();
    navigate(ROUTE_PATHS.EXPLORE);
  };

  return (
    <div className="flex h-dvh w-full overflow-hidden bg-canvas text-ink-primary">
      {isSidebarOpen && (
        <div
          className="fixed inset-0 z-40 bg-ink-primary/40 lg:hidden"
          onClick={() => setIsSidebarOpen(false)}
        />
      )}

      <aside
        className={cn(
          'fixed inset-y-0 left-0 z-50 flex w-64 flex-col border-r border-border bg-surface transition-transform duration-200 lg:static lg:translate-x-0',
          isSidebarOpen ? 'translate-x-0' : '-translate-x-full',
        )}
      >
        <div className="flex items-center gap-3 border-b border-border px-4 py-4">
          <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-brand text-white shadow-xs">
            <ShieldCheck className="h-5 w-5" aria-hidden="true" />
          </span>

          <div className="min-w-0 flex-1">
            <h1 className="text-sm font-bold text-ink-primary truncate">EVRoute Quản trị</h1>
            <p className="text-xs text-ink-muted truncate">{user?.email}</p>
          </div>

          <button
            type="button"
            onClick={() => setIsSidebarOpen(false)}
            aria-label="Đóng thanh điều hướng quản trị"
            className="inline-flex h-10 w-10 items-center justify-center rounded-xl text-ink-muted hover:bg-surface-subtle lg:hidden cursor-pointer"
          >
            <X className="h-5 w-5" aria-hidden="true" />
          </button>
        </div>

        <nav aria-label="Điều hướng quản trị" className="flex-1 overflow-y-auto px-3 py-4 space-y-1">
          <p className="px-3 pb-1 text-[11px] font-semibold uppercase tracking-wider text-ink-muted">
            Danh mục quản trị
          </p>

          {ADMIN_NAV_ITEMS.map((item) => {
            const Icon = item.icon;
            const isActive = item.exact
              ? location.pathname === item.path
              : location.pathname.startsWith(item.path);

            return (
              <button
                key={item.path}
                type="button"
                onClick={() => {
                  navigate(item.path);
                  setIsSidebarOpen(false);
                }}
                className={cn(
                  'flex w-full min-h-11 items-center gap-3 rounded-xl px-3 text-sm font-medium transition-colors cursor-pointer',
                  isActive
                    ? 'bg-brand-soft text-brand font-semibold'
                    : 'text-ink-secondary hover:bg-surface-subtle hover:text-ink-primary',
                )}
              >
                <Icon className="h-4.5 w-4.5 shrink-0" aria-hidden="true" />
                <span className="truncate">{item.label}</span>
                {isActive && <ChevronRight className="ml-auto h-4 w-4 shrink-0" aria-hidden="true" />}
              </button>
            );
          })}
        </nav>

        <div className="border-t border-border p-3 space-y-1">
          <button
            type="button"
            onClick={() => navigate(ROUTE_PATHS.EXPLORE)}
            className="flex w-full min-h-11 items-center gap-3 rounded-xl px-3 text-sm font-medium text-ink-secondary hover:bg-surface-subtle hover:text-ink-primary cursor-pointer"
          >
            <ArrowLeft className="h-4.5 w-4.5 shrink-0" aria-hidden="true" />
            <span>Về trang bản đồ</span>
          </button>

          <button
            type="button"
            onClick={() => void handleLogout()}
            className="flex w-full min-h-11 items-center gap-3 rounded-xl px-3 text-sm font-semibold text-status-danger hover:bg-status-danger-bg cursor-pointer"
          >
            <LogOut className="h-4.5 w-4.5 shrink-0" aria-hidden="true" />
            <span>Đăng xuất</span>
          </button>
        </div>
      </aside>

      <div className="flex flex-1 flex-col min-w-0 overflow-hidden">
        <header className="flex h-14 shrink-0 items-center gap-3 border-b border-border bg-surface px-4 lg:hidden">
          <button
            type="button"
            onClick={() => setIsSidebarOpen(true)}
            aria-label="Mở thanh điều hướng quản trị"
            className="inline-flex h-11 w-11 items-center justify-center rounded-xl text-ink-secondary hover:bg-surface-subtle cursor-pointer"
          >
            <Menu className="h-5 w-5" aria-hidden="true" />
          </button>
          <h1 className="text-base font-semibold text-ink-primary truncate">EVRoute Quản trị</h1>
        </header>

        <main className="flex-1 overflow-y-auto p-4 lg:p-6">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
