import {
  BarChart3,
  LogOut,
  Map,
  Navigation,
  Settings,
  ShieldCheck,
  UserCircle,
  Zap,
} from 'lucide-react';
import { useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';

import { useAuth } from '@/features/auth';
import { USER_ROLE_LABELS } from '@/shared/constants/labels';
import { ROUTE_PATHS } from '@/shared/constants/routes';
import { cn } from '@/shared/lib/cn';
import { useMapState } from '@/shared/map';

export function BottomTabBar() {
  const { user, isAuthenticated, isAdmin, openAuthModal, openProfileModal, logout } = useAuth();
  const {
    isRoutingMode,
    isNearbySheetOpen,
    setIsNearbySheetOpen,
    openRoutingWorkspace,
    exitRoutingMode,
  } = useMapState();
  const navigate = useNavigate();
  const location = useLocation();
  const [isAccountMenuOpen, setIsAccountMenuOpen] = useState(false);

  if (isRoutingMode && location.pathname === ROUTE_PATHS.EXPLORE) {
    return null;
  }

  const isExploreRoute = location.pathname === ROUTE_PATHS.EXPLORE;
  const isRoutingRoute = location.pathname === ROUTE_PATHS.ROUTING;

  const handleOpenMap = () => {
    setIsAccountMenuOpen(false);
    setIsNearbySheetOpen(false);
    exitRoutingMode();
    if (!isExploreRoute) {
      navigate(ROUTE_PATHS.EXPLORE);
    }
  };

  const handleOpenRouting = () => {
    setIsAccountMenuOpen(false);
    openRoutingWorkspace('point-to-point');
    if (!isExploreRoute) {
      navigate(ROUTE_PATHS.EXPLORE);
    }
  };

  const handleOpenBestStations = () => {
    setIsAccountMenuOpen(false);
    openRoutingWorkspace('best-station');
    if (!isExploreRoute) {
      navigate(ROUTE_PATHS.EXPLORE);
    }
  };

  const handleAccountClick = () => {
    if (!isAuthenticated) {
      openAuthModal({ tab: 'login' });

      return;
    }

    setIsAccountMenuOpen((prev) => !prev);
  };

  const handleOpenAdmin = () => {
    setIsAccountMenuOpen(false);
    navigate(ROUTE_PATHS.ADMIN);
  };

  const handleOpenStatistics = () => {
    setIsAccountMenuOpen(false);
    navigate(ROUTE_PATHS.STATISTICS);
  };

  const handleOpenProfile = () => {
    setIsAccountMenuOpen(false);
    openProfileModal();
  };

  const handleLogout = async () => {
    setIsAccountMenuOpen(false);
    await logout();
  };

  return (
    <>
      {isAuthenticated && isAccountMenuOpen && (
        <div
          className="fixed inset-0 z-40 bg-ink-primary/20 backdrop-blur-[1px] lg:hidden"
          onClick={() => setIsAccountMenuOpen(false)}
        />
      )}

      {isAuthenticated && isAccountMenuOpen && user && (
        <div className="fixed bottom-20 right-3 z-50 w-64 rounded-2xl border border-border bg-surface shadow-xl overflow-hidden lg:hidden">
          <div className="border-b border-border bg-canvas px-4 py-3">
            <p className="text-sm font-semibold text-ink-primary truncate">{user.fullName}</p>
            <p className="text-xs text-ink-muted truncate">{user.email}</p>
            <p className="mt-1 text-[11px] font-semibold text-brand">
              {USER_ROLE_LABELS[user.role]}
            </p>
          </div>

          <div className="py-1.5">
            <button
              type="button"
              onClick={handleOpenProfile}
              className="flex w-full min-h-11 items-center gap-3 px-4 text-sm font-medium text-ink-primary hover:bg-surface-subtle cursor-pointer"
            >
              <Settings className="h-4 w-4 text-ink-muted" aria-hidden="true" />
              <span>Thông tin cá nhân</span>
            </button>

            <button
              type="button"
              onClick={handleOpenStatistics}
              className="flex w-full min-h-11 items-center gap-3 px-4 text-sm font-medium text-ink-primary hover:bg-surface-subtle cursor-pointer"
            >
              <BarChart3 className="h-4 w-4 text-ink-muted" aria-hidden="true" />
              <span>Thống kê Hà Nội</span>
            </button>

            {isAdmin && (
              <button
                type="button"
                onClick={handleOpenAdmin}
                className="flex w-full min-h-11 items-center gap-3 px-4 text-sm font-medium text-brand hover:bg-brand-soft/60 cursor-pointer"
              >
                <ShieldCheck className="h-4 w-4" aria-hidden="true" />
                <span>Không gian Quản trị</span>
              </button>
            )}
          </div>

          <div className="border-t border-border py-1.5">
            <button
              type="button"
              onClick={() => void handleLogout()}
              className="flex w-full min-h-11 items-center gap-3 px-4 text-sm font-semibold text-status-danger hover:bg-status-danger-bg cursor-pointer"
            >
              <LogOut className="h-4 w-4" aria-hidden="true" />
              <span>Đăng xuất</span>
            </button>
          </div>
        </div>
      )}

      <nav
        aria-label="Điều hướng chính trên di động"
        className={cn(
          'lg:hidden fixed bottom-0 inset-x-0 z-30 border-t border-border bg-surface/95 backdrop-blur-md',
          'pb-[env(safe-area-inset-bottom)] shadow-[0_-4px_20px_rgba(15,23,42,0.06)]',
        )}
      >
        <div className={cn('grid h-16', isAdmin ? 'grid-cols-5' : 'grid-cols-4')}>
          <button
            type="button"
            onClick={handleOpenMap}
            className={cn(
              'flex flex-col items-center justify-center gap-0.5 min-h-11 text-[11px] font-medium transition-colors cursor-pointer',
              isExploreRoute && !isNearbySheetOpen
                ? 'text-brand font-semibold'
                : 'text-ink-muted hover:text-ink-primary',
            )}
          >
            <span
              className={cn(
                'flex h-7 w-10 items-center justify-center rounded-full transition-colors',
                isExploreRoute && !isNearbySheetOpen && 'bg-brand-soft',
              )}
            >
              <Map className="h-5 w-5" aria-hidden="true" />
            </span>
            <span>Bản đồ</span>
          </button>

          <button
            type="button"
            onClick={handleOpenRouting}
            className={cn(
              'flex flex-col items-center justify-center gap-0.5 min-h-11 text-[11px] font-medium transition-colors cursor-pointer',
              isRoutingRoute
                ? 'text-brand font-semibold'
                : 'text-ink-muted hover:text-ink-primary',
            )}
          >
            <span
              className={cn(
                'flex h-7 w-10 items-center justify-center rounded-full transition-colors',
                isRoutingRoute && 'bg-brand-soft',
              )}
            >
              <Navigation className="h-5 w-5" aria-hidden="true" />
            </span>
            <span>Chỉ đường</span>
          </button>

          <button
            type="button"
            onClick={handleOpenBestStations}
            className={cn(
              'flex flex-col items-center justify-center gap-0.5 min-h-11 text-[11px] font-medium transition-colors cursor-pointer',
              isExploreRoute && isNearbySheetOpen
                ? 'text-brand font-semibold'
                : 'text-ink-muted hover:text-ink-primary',
            )}
          >
            <span
              className={cn(
                'flex h-7 w-10 items-center justify-center rounded-full transition-colors',
                isExploreRoute && isNearbySheetOpen && 'bg-brand-soft',
              )}
            >
              <Zap className="h-5 w-5" aria-hidden="true" />
            </span>
            <span className="truncate max-w-full px-0.5">Tìm trạm tốt</span>
          </button>

          {isAdmin && (
            <button
              type="button"
              onClick={handleOpenAdmin}
              className="flex flex-col items-center justify-center gap-0.5 min-h-11 text-[11px] font-medium text-ink-muted hover:text-brand transition-colors cursor-pointer"
            >
              <span className="flex h-7 w-10 items-center justify-center rounded-full">
                <ShieldCheck className="h-5 w-5" aria-hidden="true" />
              </span>
              <span>Quản trị</span>
            </button>
          )}

          <button
            type="button"
            onClick={handleAccountClick}
            className={cn(
              'flex flex-col items-center justify-center gap-0.5 min-h-11 text-[11px] font-medium transition-colors cursor-pointer',
              isAccountMenuOpen
                ? 'text-brand font-semibold'
                : 'text-ink-muted hover:text-ink-primary',
            )}
          >
            <span
              className={cn(
                'flex h-7 w-10 items-center justify-center rounded-full transition-colors',
                isAccountMenuOpen && 'bg-brand-soft',
              )}
            >
              <UserCircle className="h-5 w-5" aria-hidden="true" />
            </span>
            <span>{isAuthenticated ? 'Tài khoản' : 'Đăng nhập'}</span>
          </button>
        </div>
      </nav>
    </>
  );
}
