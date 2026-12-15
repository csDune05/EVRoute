import {
  ArrowUpRight,
  Car,
  KeyRound,
  LogOut,
  Mail,
  Phone,
  Shield,
  Star,
  Trash2,
  User,
  UserCircle,
} from 'lucide-react';
import { useState } from 'react';
import type { FormEvent } from 'react';
import { useNavigate } from 'react-router-dom';

import { ProfileVehiclesSection } from '@/features/auth/components/ProfileVehiclesSection';
import { useAuth } from '@/features/auth/context/authContext';
import type { ProfileModalTab } from '@/features/auth/context/authContext';
import { useFavoriteStations } from '@/features/auth/hooks/useFavoriteStations';
import { useUserVehicles } from '@/features/auth/hooks/useUserVehicles';
import type { UserProfileResponse } from '@/features/auth/types/auth.types';
import { getFieldErrorMap, isApiProblemError } from '@/shared/api/problemDetails';
import {
  Badge,
  Button,
  EmptyState,
  ErrorBanner,
  Input,
  Modal,
  Skeleton,
  Tabs,
} from '@/shared/components/ui';
import type { TabItem } from '@/shared/components/ui';
import { UserRole } from '@/shared/constants/evEnums';
import { USER_ROLE_LABELS, USER_STATUS_LABELS } from '@/shared/constants/labels';
import { buildStationDetailPath } from '@/shared/constants/routes';
import { formatDateTime } from '@/shared/lib/formatters';

export function ProfileModal() {
  const { user, isProfileModalOpen, closeProfileModal } = useAuth();

  if (!isProfileModalOpen || !user) {
    return null;
  }

  return (
    <Modal
      isOpen={isProfileModalOpen}
      onClose={closeProfileModal}
      title="Tài khoản cá nhân"
      size="md"
    >
      <ProfileModalBody key={user.updatedAt} user={user} onClose={closeProfileModal} />
    </Modal>
  );
}

interface ProfileModalBodyProps {
  user: UserProfileResponse;
  onClose: () => void;
}

function ProfileModalBody({ user, onClose }: ProfileModalBodyProps) {
  const navigate = useNavigate();
  const {
    profileModalTab,
    setProfileModalTab,
    updateProfile,
    changePassword,
    logout,
    logoutAll,
  } = useAuth();
  const {
    favorites,
    isLoading: isLoadingFavorites,
    isError: isFavoritesError,
    error: favoritesError,
    refetch: refetchFavorites,
    isToggling,
    removeFavorite,
  } = useFavoriteStations();
  const { vehicles } = useUserVehicles();

  const [fullName, setFullName] = useState(user.fullName);
  const [phoneNumber, setPhoneNumber] = useState(user.phoneNumber ?? '');
  const [isSavingProfile, setIsSavingProfile] = useState(false);
  const [profileError, setProfileError] = useState<string | null>(null);
  const [profileFieldErrors, setProfileFieldErrors] = useState<Record<string, string>>({});

  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [isChangingPassword, setIsChangingPassword] = useState(false);
  const [passwordError, setPasswordError] = useState<string | null>(null);
  const [passwordFieldErrors, setPasswordFieldErrors] = useState<Record<string, string>>({});

  const [isLoggingOut, setIsLoggingOut] = useState(false);

  const profileTabs: TabItem<ProfileModalTab>[] = [
    { value: 'info', label: 'Hồ sơ', icon: <User className="h-3.5 w-3.5" /> },
    {
      value: 'vehicles',
      label: 'Xe EV',
      icon: <Car className="h-3.5 w-3.5" />,
      badge: vehicles.length > 0 ? vehicles.length : undefined,
    },
    {
      value: 'favorites',
      label: 'Yêu thích',
      icon: <Star className="h-3.5 w-3.5" />,
      badge: favorites.length > 0 ? favorites.length : undefined,
    },
    { value: 'security', label: 'Bảo mật', icon: <KeyRound className="h-3.5 w-3.5" /> },
  ];

  const handleSaveProfile = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setProfileError(null);
    setProfileFieldErrors({});

    const trimmedName = fullName.trim();
    if (trimmedName.length < 2) {
      setProfileFieldErrors({ fullName: 'Họ và tên cần tối thiểu 2 ký tự.' });

      return;
    }

    setIsSavingProfile(true);
    try {
      await updateProfile({
        fullName: trimmedName,
        phoneNumber: phoneNumber.trim() || null,
      });
    } catch (error: unknown) {
      setProfileFieldErrors(getFieldErrorMap(error));
      setProfileError(
        isApiProblemError(error) ? error.detail : 'Không thể cập nhật thông tin cá nhân.',
      );
    } finally {
      setIsSavingProfile(false);
    }
  };

  const handleChangePassword = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setPasswordError(null);
    setPasswordFieldErrors({});

    if (newPassword.length < 8) {
      setPasswordFieldErrors({ newPassword: 'Mật khẩu mới cần tối thiểu 8 ký tự.' });

      return;
    }

    if (newPassword !== confirmPassword) {
      setPasswordFieldErrors({ confirmPassword: 'Xác nhận mật khẩu mới chưa khớp.' });

      return;
    }

    setIsChangingPassword(true);
    try {
      await changePassword({ currentPassword, newPassword });
      setCurrentPassword('');
      setNewPassword('');
      setConfirmPassword('');
    } catch (error: unknown) {
      setPasswordFieldErrors(getFieldErrorMap(error));
      setPasswordError(isApiProblemError(error) ? error.detail : 'Không thể đổi mật khẩu lúc này.');
    } finally {
      setIsChangingPassword(false);
    }
  };

  const handleLogoutCurrent = async () => {
    setIsLoggingOut(true);
    try {
      await logout();
    } finally {
      setIsLoggingOut(false);
    }
  };

  const handleLogoutEverywhere = async () => {
    setIsLoggingOut(true);
    try {
      await logoutAll();
    } catch (error: unknown) {
      setPasswordError(
        isApiProblemError(error) ? error.detail : 'Không thể đăng xuất mọi thiết bị lúc này.',
      );
    } finally {
      setIsLoggingOut(false);
    }
  };

  const handleOpenFavoriteStation = (stationId: string) => {
    onClose();
    navigate(buildStationDetailPath(stationId));
  };

  return (
    <div className="space-y-4">
      <div className="flex items-center gap-3.5 rounded-2xl border border-border bg-canvas p-3.5">
        <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-full bg-brand-soft text-brand">
          <UserCircle className="h-7 w-7" aria-hidden="true" />
        </div>

        <div className="min-w-0 flex-1">
          <p className="text-sm font-semibold text-ink-primary truncate">{user.fullName}</p>
          <p className="text-xs text-ink-secondary flex items-center gap-1 truncate mt-0.5">
            <Mail className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
            <span className="truncate">{user.email}</span>
          </p>
          <div className="mt-1.5 flex flex-wrap items-center gap-1.5">
            <Badge tone={user.role === UserRole.ADMIN ? 'brand' : 'route'} size="sm">
              <Shield className="h-3 w-3" aria-hidden="true" />
              {USER_ROLE_LABELS[user.role]}
            </Badge>
            <Badge tone={user.status === 'ACTIVE' ? 'ok' : 'danger'} size="sm" dot>
              {USER_STATUS_LABELS[user.status]}
            </Badge>
          </div>
        </div>
      </div>

      <Tabs
        items={profileTabs}
        value={profileModalTab}
        onChange={setProfileModalTab}
        fullWidth
        className="overflow-x-auto [scrollbar-width:none]"
      />

      {profileModalTab === 'info' && (
        <form onSubmit={(event) => void handleSaveProfile(event)} className="space-y-3.5">
          <Input
            label="Họ và tên"
            type="text"
            required
            minLength={2}
            maxLength={120}
            value={fullName}
            onChange={(event) => setFullName(event.target.value)}
            error={profileFieldErrors.fullName}
            leftAddon={<User className="h-4 w-4" aria-hidden="true" />}
          />

          <Input
            label="Email"
            type="email"
            value={user.email}
            disabled
            hint="Email đăng nhập không thể tự thay đổi."
            leftAddon={<Mail className="h-4 w-4" aria-hidden="true" />}
          />

          <Input
            label="Số điện thoại"
            type="tel"
            inputMode="tel"
            maxLength={20}
            placeholder="Nhập số điện thoại liên hệ"
            value={phoneNumber}
            onChange={(event) => setPhoneNumber(event.target.value)}
            error={profileFieldErrors.phoneNumber}
            leftAddon={<Phone className="h-4 w-4" aria-hidden="true" />}
          />

          {profileError && (
            <div
              role="alert"
              className="rounded-xl border border-status-danger/25 bg-status-danger-bg px-3.5 py-2.5 text-xs font-medium text-status-danger"
            >
              {profileError}
            </div>
          )}

          <Button type="submit" fullWidth size="md" isLoading={isSavingProfile}>
            Lưu thay đổi
          </Button>
        </form>
      )}

      {profileModalTab === 'vehicles' && <ProfileVehiclesSection />}

      {profileModalTab === 'favorites' && (
        <div className="space-y-2.5">
          {isLoadingFavorites ? (
            <div className="space-y-2">
              <Skeleton className="h-16 w-full rounded-xl" />
              <Skeleton className="h-16 w-full rounded-xl" />
            </div>
          ) : isFavoritesError ? (
            <ErrorBanner
              error={favoritesError}
              onRetry={() => {
                void refetchFavorites();
              }}
            />
          ) : favorites.length === 0 ? (
            <EmptyState
              icon={<Star className="h-5 w-5 text-status-warn" aria-hidden="true" />}
              title="Chưa có trạm yêu thích nào"
              description="Bấm biểu tượng ngôi sao trên bất kỳ trạm sạc nào trên bản đồ để lưu lại xem nhanh."
              className="py-6"
            />
          ) : (
            <ul className="space-y-2 max-h-72 overflow-y-auto pr-0.5">
              {favorites.map((item) => (
                <li
                  key={item.stationId}
                  className="flex items-center justify-between gap-2.5 rounded-xl border border-border bg-canvas px-3 py-2.5"
                >
                  <button
                    type="button"
                    onClick={() => handleOpenFavoriteStation(item.stationId)}
                    className="flex min-w-0 flex-1 items-center gap-2.5 text-left cursor-pointer group"
                  >
                    <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-status-warn-bg text-status-warn">
                      <Star className="h-4 w-4 fill-current" aria-hidden="true" />
                    </span>
                    <div className="min-w-0 flex-1">
                      <p className="text-sm font-semibold text-ink-primary truncate group-hover:text-brand">
                        {item.note || `Trạm sạc ${item.stationId.slice(0, 8)}`}
                      </p>
                      <p className="text-[11px] text-ink-muted tabular-nums">
                        Đã lưu lúc {formatDateTime(item.createdAt)}
                      </p>
                    </div>
                    <ArrowUpRight
                      className="h-4 w-4 shrink-0 text-ink-muted group-hover:text-brand"
                      aria-hidden="true"
                    />
                  </button>

                  <button
                    type="button"
                    disabled={isToggling(item.stationId)}
                    onClick={() => void removeFavorite(item.stationId, item.note ?? undefined)}
                    aria-label="Xóa khỏi trạm yêu thích"
                    className="inline-flex h-9 w-9 shrink-0 items-center justify-center rounded-xl text-ink-muted hover:bg-status-danger-bg hover:text-status-danger cursor-pointer disabled:opacity-50"
                  >
                    <Trash2 className="h-4 w-4" aria-hidden="true" />
                  </button>
                </li>
              ))}
            </ul>
          )}
        </div>
      )}

      {profileModalTab === 'security' && (
        <div className="space-y-4">
          <form onSubmit={(event) => void handleChangePassword(event)} className="space-y-3">
            <Input
              label="Mật khẩu hiện tại"
              type="password"
              autoComplete="current-password"
              required
              value={currentPassword}
              onChange={(event) => setCurrentPassword(event.target.value)}
              error={passwordFieldErrors.currentPassword}
            />

            <Input
              label="Mật khẩu mới"
              type="password"
              autoComplete="new-password"
              required
              minLength={8}
              placeholder="Tối thiểu 8 ký tự"
              value={newPassword}
              onChange={(event) => setNewPassword(event.target.value)}
              error={passwordFieldErrors.newPassword}
            />

            <Input
              label="Nhập lại mật khẩu mới"
              type="password"
              autoComplete="new-password"
              required
              value={confirmPassword}
              onChange={(event) => setConfirmPassword(event.target.value)}
              error={passwordFieldErrors.confirmPassword}
            />

            {passwordError && (
              <div
                role="alert"
                className="rounded-xl border border-status-danger/25 bg-status-danger-bg px-3.5 py-2.5 text-xs font-medium text-status-danger"
              >
                {passwordError}
              </div>
            )}

            <Button type="submit" fullWidth size="md" isLoading={isChangingPassword}>
              Đổi mật khẩu
            </Button>
          </form>

          <div className="border-t border-border pt-3.5 space-y-2">
            <p className="text-xs font-semibold text-ink-secondary">Quản lý phiên đăng nhập</p>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
              <Button
                variant="secondary"
                size="sm"
                isLoading={isLoggingOut}
                leftIcon={<LogOut className="h-4 w-4" />}
                onClick={() => void handleLogoutCurrent()}
              >
                Đăng xuất máy này
              </Button>
              <Button
                variant="danger"
                size="sm"
                isLoading={isLoggingOut}
                leftIcon={<LogOut className="h-4 w-4" />}
                onClick={() => void handleLogoutEverywhere()}
              >
                Đăng xuất mọi thiết bị
              </Button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
