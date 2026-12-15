import {
  BarChart3,
  ChevronDown,
  LogOut,
  Navigation,
  Settings,
  ShieldCheck,
  UserCircle,
  Zap,
} from 'lucide-react';
import { useState } from 'react';
import { Link, NavLink, useLocation, useNavigate } from 'react-router-dom';

import { useAuth } from '@/features/auth';
import { USER_ROLE_LABELS } from '@/shared/constants/labels';
import { ROUTE_PATHS } from '@/shared/constants/routes';
import { cn } from '@/shared/lib/cn';
import { useMapState } from '@/shared/map';

export interface DesktopNavBarProps {
  variant?: 'floating' | 'header';
}

export function DesktopNavBar({ variant = 'header' }: DesktopNavBarProps) {
  const { user, isAuthenticated, isAdmin, openAuthModal, openProfileModal, logout } = useAuth();
  const { isRoutingMode, openRoutingWorkspace, exitRoutingMode } = useMapState();
  const navigate = useNavigate();
  const location = useLocation();
  const [isMenuOpen, setIsMenuOpen] = useState(false);

  const isExploreRoute = location.pathname === ROUTE_PATHS.EXPLORE;

  const handleOpenMap = () => {
    exitRoutingMode();
    if (!isExploreRoute) {
      navigate(ROUTE_PATHS.EXPLORE);
    }
  };

  const handleOpenRouting = () => {
    openRoutingWorkspace('point-to-point');
    if (!isExploreRoute) {
      navigate(ROUTE_PATHS.EXPLORE);
    }
  };

  const handleLogout = async () => {
    setIsMenuOpen(false);
    await logout();
  };

  const navLinks = (
    <nav aria-label="Điều hướng chính" className="flex items-center gap-1">
      <button
        type="button"
        onClick={handleOpenMap}
        className={cn(
          'inline-flex items-center gap-1.5 h-9 px-3 rounded-xl text-xs font-semibold transition-colors cursor-pointer',
          isExploreRoute && !isRoutingMode
            ? 'bg-brand-soft text-brand'
            : 'text-ink-secondary hover:bg-surface-subtle hover:text-ink-primary',
        )}
      >
        <Zap className="h-3.5 w-3.5" aria-hidden="true" />
        <span>Bản đồ</span>
      </button>

      <button
        type="button"
        onClick={handleOpenRouting}
        className={cn(
          'inline-flex items-center gap-1.5 h-9 px-3 rounded-xl text-xs font-semibold transition-colors cursor-pointer',
          isExploreRoute && isRoutingMode
            ? 'bg-brand-soft text-brand'
            : 'text-ink-secondary hover:bg-surface-subtle hover:text-ink-primary',
        )}
      >
        <Navigation className="h-3.5 w-3.5" aria-hidden="true" />
        <span>Chỉ đường</span>
      </button>

      <NavLink
        to={ROUTE_PATHS.STATISTICS}
        className={({ isActive }) =>
          cn(
            'inline-flex items-center gap-1.5 h-9 px-3 rounded-xl text-xs font-semibold transition-colors',
            isActive
              ? 'bg-brand-soft text-brand'
              : 'text-ink-secondary hover:bg-surface-subtle hover:text-ink-primary',
          )
        }
      >
        <BarChart3 className="h-3.5 w-3.5" aria-hidden="true" />
        <span>Thống kê</span>
      </NavLink>

      {isAdmin && (
        <NavLink
          to={ROUTE_PATHS.ADMIN}
          className={({ isActive }) =>
            cn(
              'inline-flex items-center gap-1.5 h-9 px-3 rounded-xl text-xs font-semibold transition-colors',
              isActive
                ? 'bg-brand-soft text-brand'
                : 'text-ink-secondary hover:bg-surface-subtle hover:text-ink-primary',
            )
          }
        >
          <ShieldCheck className="h-3.5 w-3.5" aria-hidden="true" />
          <span>Quản trị</span>
        </NavLink>
      )}
    </nav>
  );

  const accountControl = isAuthenticated && user ? (
    <div className="relative">
      <button
        type="button"
        onClick={() => setIsMenuOpen((prev) => !prev)}
        className="inline-flex h-9 items-center gap-2 rounded-xl border border-border bg-surface px-2.5 text-xs font-semibold text-ink-primary hover:bg-surface-subtle cursor-pointer"
      >
        <span className="flex h-6 w-6 items-center justify-center rounded-full bg-brand-soft text-brand">
          <UserCircle className="h-4 w-4" aria-hidden="true" />
        </span>
        <span className="max-w-28 truncate">{user.fullName}</span>
        <ChevronDown className="h-3.5 w-3.5 text-ink-muted" aria-hidden="true" />
      </button>

      {isMenuOpen && (
        <>
          <div className="fixed inset-0 z-40" onClick={() => setIsMenuOpen(false)} />
          <div className="absolute right-0 mt-2 z-50 w-60 rounded-2xl border border-border bg-surface shadow-xl overflow-hidden">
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
                onClick={() => {
                  setIsMenuOpen(false);
                  openProfileModal();
                }}
                className="flex w-full h-10 items-center gap-2.5 px-4 text-xs font-medium text-ink-primary hover:bg-surface-subtle cursor-pointer"
              >
                <Settings className="h-4 w-4 text-ink-muted" aria-hidden="true" />
                <span>Thông tin cá nhân</span>
              </button>

              {isAdmin && (
                <button
                  type="button"
                  onClick={() => {
                    setIsMenuOpen(false);
                    navigate(ROUTE_PATHS.ADMIN);
                  }}
                  className="flex w-full h-10 items-center gap-2.5 px-4 text-xs font-medium text-brand hover:bg-brand-soft/60 cursor-pointer"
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
                className="flex w-full h-10 items-center gap-2.5 px-4 text-xs font-semibold text-status-danger hover:bg-status-danger-bg cursor-pointer"
              >
                <LogOut className="h-4 w-4" aria-hidden="true" />
                <span>Đăng xuất</span>
              </button>
            </div>
          </div>
        </>
      )}
    </div>
  ) : (
    <button
      type="button"
      onClick={() => openAuthModal({ tab: 'login' })}
      className="inline-flex h-9 items-center gap-1.5 rounded-xl bg-brand px-3.5 text-xs font-semibold text-white shadow-xs hover:bg-brand-hover cursor-pointer"
    >
      <UserCircle className="h-4 w-4" aria-hidden="true" />
      <span>Đăng nhập</span>
    </button>
  );

  if (variant === 'floating') {
    return (
      <div className="hidden lg:flex fixed top-3 right-4 z-30 items-center gap-2 rounded-2xl border border-border/80 bg-surface/95 p-1.5 shadow-lg backdrop-blur-md">
        {navLinks}
        <div className="h-5 w-px bg-border" aria-hidden="true" />
        {accountControl}
      </div>
    );
  }

  return (
    <header className="hidden lg:flex h-14 shrink-0 items-center justify-between gap-6 border-b border-border bg-surface px-5 z-30">
      <div className="flex items-center gap-5">
        <Link
          to={ROUTE_PATHS.EXPLORE}
          className="inline-flex items-center gap-2 text-ink-primary font-bold tracking-tight"
        >
          <span className="flex h-8 w-8 items-center justify-center rounded-xl bg-brand text-white shadow-xs">
            <Zap className="h-4 w-4" aria-hidden="true" />
          </span>
          <span className="text-sm font-bold">EVRoute</span>
        </Link>

        {navLinks}
      </div>

      {accountControl}
    </header>
  );
}
