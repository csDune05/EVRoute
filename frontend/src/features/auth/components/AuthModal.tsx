import { Info, Lock, Mail, Phone, User } from 'lucide-react';
import { useState } from 'react';
import type { FormEvent } from 'react';

import { useAuth } from '@/features/auth/context/authContext';
import type { AuthModalTab } from '@/features/auth/context/authContext';
import { getFieldErrorMap, isApiProblemError } from '@/shared/api/problemDetails';
import { Button, Input, Modal, Tabs } from '@/shared/components/ui';
import type { TabItem } from '@/shared/components/ui';

const AUTH_TABS: TabItem<AuthModalTab>[] = [
  { value: 'login', label: 'Đăng nhập' },
  { value: 'register', label: 'Đăng ký' },
];

export function AuthModal() {
  const { isAuthModalOpen, authModalTab, closeAuthModal } = useAuth();

  if (!isAuthModalOpen) {
    return null;
  }

  return (
    <Modal
      isOpen={isAuthModalOpen}
      onClose={closeAuthModal}
      title={authModalTab === 'login' ? 'Đăng nhập EVRoute' : 'Tạo tài khoản EVRoute'}
      description={
        authModalTab === 'login'
          ? 'Đồng bộ trạm yêu thích và hồ sơ xe điện cá nhân trên mọi thiết bị'
          : 'Tạo tài khoản miễn phí để lưu trạm yêu thích và cấu hình xe điện'
      }
      size="sm"
    >
      <AuthModalBody />
    </Modal>
  );
}

function AuthModalBody() {
  const { authModalTab, authPromptMessage, setAuthModalTab, login, register } = useAuth();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [fullName, setFullName] = useState('');
  const [phoneNumber, setPhoneNumber] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  const handleTabChange = (nextTab: AuthModalTab) => {
    setAuthModalTab(nextTab);
    setFormError(null);
    setFieldErrors({});
  };

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setFormError(null);
    setFieldErrors({});

    const trimmedEmail = email.trim();
    const trimmedName = fullName.trim();
    const trimmedPhone = phoneNumber.trim();

    if (authModalTab === 'register' && password.length < 8) {
      setFieldErrors({ password: 'Mật khẩu cần tối thiểu 8 ký tự.' });

      return;
    }

    setIsSubmitting(true);
    try {
      if (authModalTab === 'login') {
        await login({ email: trimmedEmail, password });
      } else {
        await register({
          email: trimmedEmail,
          password,
          fullName: trimmedName,
          phoneNumber: trimmedPhone || null,
        });
      }
    } catch (error: unknown) {
      setFieldErrors(getFieldErrorMap(error));
      if (isApiProblemError(error)) {
        setFormError(error.detail);
      } else {
        setFormError('Không thể xử lý yêu cầu lúc này. Vui lòng thử lại.');
      }
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="space-y-4">
      {authPromptMessage && (
        <div className="flex items-start gap-2.5 rounded-xl border border-route/25 bg-route-soft px-3.5 py-2.5 text-xs text-ink-primary">
          <Info className="h-4 w-4 text-route shrink-0 mt-0.5" aria-hidden="true" />
          <p className="leading-relaxed">{authPromptMessage}</p>
        </div>
      )}

      <Tabs items={AUTH_TABS} value={authModalTab} onChange={handleTabChange} fullWidth />

      <form onSubmit={(event) => void handleSubmit(event)} className="space-y-3.5">
        {authModalTab === 'register' && (
          <Input
            label="Họ và tên"
            type="text"
            autoComplete="name"
            required
            minLength={2}
            maxLength={120}
            placeholder="Nguyễn Văn An"
            value={fullName}
            onChange={(event) => setFullName(event.target.value)}
            error={fieldErrors.fullName}
            leftAddon={<User className="h-4 w-4" aria-hidden="true" />}
          />
        )}

        <Input
          label="Email"
          type="email"
          autoComplete="email"
          required
          placeholder="ban@example.com"
          value={email}
          onChange={(event) => setEmail(event.target.value)}
          error={fieldErrors.email}
          leftAddon={<Mail className="h-4 w-4" aria-hidden="true" />}
        />

        {authModalTab === 'register' && (
          <Input
            label="Số điện thoại (tùy chọn)"
            type="tel"
            inputMode="tel"
            autoComplete="tel"
            maxLength={20}
            placeholder="0912345678"
            value={phoneNumber}
            onChange={(event) => setPhoneNumber(event.target.value)}
            error={fieldErrors.phoneNumber}
            leftAddon={<Phone className="h-4 w-4" aria-hidden="true" />}
          />
        )}

        <Input
          label="Mật khẩu"
          type="password"
          autoComplete={authModalTab === 'login' ? 'current-password' : 'new-password'}
          required
          minLength={authModalTab === 'register' ? 8 : 1}
          maxLength={100}
          placeholder={
            authModalTab === 'register' ? 'Tối thiểu 8 ký tự' : 'Nhập mật khẩu của bạn'
          }
          value={password}
          onChange={(event) => setPassword(event.target.value)}
          error={fieldErrors.password}
          leftAddon={<Lock className="h-4 w-4" aria-hidden="true" />}
        />

        {formError && (
          <div
            role="alert"
            className="rounded-xl border border-status-danger/25 bg-status-danger-bg px-3.5 py-2.5 text-xs font-medium text-status-danger"
          >
            {formError}
          </div>
        )}

        <Button type="submit" fullWidth size="lg" isLoading={isSubmitting}>
          {authModalTab === 'login' ? 'Đăng nhập' : 'Tạo tài khoản'}
        </Button>
      </form>
    </div>
  );
}
