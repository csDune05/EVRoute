import { KeyRound, LogOut, Mail, Phone, Shield, User, UserCircle } from 'lucide-react';
import { useState } from 'react';
import type { FormEvent } from 'react';

import { useAuth } from '@/features/auth/context/authContext';
import type { UserProfileResponse } from '@/features/auth/types/auth.types';
import { getFieldErrorMap, isApiProblemError } from '@/shared/api/problemDetails';
import { Badge, Button, Input, Modal, Tabs } from '@/shared/components/ui';
import type { TabItem } from '@/shared/components/ui';
import { UserRole } from '@/shared/constants/evEnums';
import { USER_ROLE_LABELS, USER_STATUS_LABELS } from '@/shared/constants/labels';

type ProfileTab = 'info' | 'security';

const PROFILE_TABS: TabItem<ProfileTab>[] = [
  { value: 'info', label: 'Thông tin cá nhân', icon: <User className="h-3.5 w-3.5" /> },
  { value: 'security', label: 'Bảo mật & Phiên', icon: <KeyRound className="h-3.5 w-3.5" /> },
];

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
      size="sm"
    >
      <ProfileModalBody key={user.updatedAt} user={user} />
    </Modal>
  );
}

interface ProfileModalBodyProps {
  user: UserProfileResponse;
}

function ProfileModalBody({ user }: ProfileModalBodyProps) {
  const { updateProfile, changePassword, logout, logoutAll } = useAuth();

  const [activeTab, setActiveTab] = useState<ProfileTab>('info');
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

      <Tabs items={PROFILE_TABS} value={activeTab} onChange={setActiveTab} fullWidth />

      {activeTab === 'info' ? (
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
      ) : (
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
