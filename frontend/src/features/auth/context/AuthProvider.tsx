import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import type { ReactNode } from 'react';

import {
  changeCurrentUserPassword,
  getCurrentUserProfile,
  loginUser,
  logoutAllSessions,
  logoutSession,
  refreshAuthToken,
  registerUser,
  updateCurrentUserProfile,
} from '@/features/auth/api/authApi';
import {
  AUTH_FAVORITES_QUERY_KEY,
  AUTH_ME_QUERY_KEY,
  AUTH_VEHICLES_QUERY_KEY,
  AuthContext,
} from '@/features/auth/context/authContext';
import type {
  AuthModalTab,
  OpenAuthModalOptions,
  ProfileModalTab,
} from '@/features/auth/context/authContext';
import type {
  AuthResponse,
  ChangePasswordRequest,
  LoginRequest,
  RegisterRequest,
  UpdateProfileRequest,
  UserProfileResponse,
} from '@/features/auth/types/auth.types';
import {
  clearStoredAuthSession,
  loadStoredAuthSession,
  saveAuthTokens,
  saveStoredUserProfile,
} from '@/features/auth/utils/authStorage';
import { registerAuthTokenProvider, registerTokenRefresher } from '@/shared/api/httpClient';
import { isApiProblemError } from '@/shared/api/problemDetails';
import { UserRole } from '@/shared/constants/evEnums';
import { useToast } from '@/shared/hooks/toastContext';

export interface AuthProviderProps {
  children: ReactNode;
}

export function AuthProvider({ children }: AuthProviderProps) {
  const queryClient = useQueryClient();
  const { pushToast } = useToast();

  const initialSession = useMemo(() => loadStoredAuthSession(), []);
  const [accessToken, setAccessToken] = useState<string | null>(initialSession.accessToken);
  const [cachedUser, setCachedUser] = useState<UserProfileResponse | null>(initialSession.user);

  const [isAuthModalOpen, setIsAuthModalOpen] = useState(false);
  const [authModalTab, setAuthModalTab] = useState<AuthModalTab>('login');
  const [authPromptMessage, setAuthPromptMessage] = useState<string | null>(null);
  const [isProfileModalOpen, setIsProfileModalOpen] = useState(false);
  const [profileModalTab, setProfileModalTab] = useState<ProfileModalTab>('info');

  const accessTokenRef = useRef<string | null>(initialSession.accessToken);
  const refreshTokenRef = useRef<string | null>(initialSession.refreshToken);

  const clearSessionState = useCallback(() => {
    accessTokenRef.current = null;
    refreshTokenRef.current = null;
    setAccessToken(null);
    setCachedUser(null);
    setIsProfileModalOpen(false);
    clearStoredAuthSession();
    queryClient.removeQueries({ queryKey: AUTH_ME_QUERY_KEY });
    queryClient.removeQueries({ queryKey: AUTH_FAVORITES_QUERY_KEY });
    queryClient.removeQueries({ queryKey: AUTH_VEHICLES_QUERY_KEY });
  }, [queryClient]);

  const applyAuthResponse = useCallback(
    (auth: AuthResponse): UserProfileResponse => {
      accessTokenRef.current = auth.accessToken;
      refreshTokenRef.current = auth.refreshToken;
      setAccessToken(auth.accessToken);
      setCachedUser(auth.user);
      saveAuthTokens(auth.accessToken, auth.refreshToken);
      saveStoredUserProfile(auth.user);
      queryClient.setQueryData(AUTH_ME_QUERY_KEY, auth.user);

      return auth.user;
    },
    [queryClient],
  );

  useEffect(() => {
    registerAuthTokenProvider(() => accessTokenRef.current);

    registerTokenRefresher(async () => {
      const currentRefresh = refreshTokenRef.current;
      if (!currentRefresh) {
        clearSessionState();

        return null;
      }

      try {
        const refreshed = await refreshAuthToken({ refreshToken: currentRefresh });
        applyAuthResponse(refreshed);

        return refreshed.accessToken;
      } catch {
        clearSessionState();
        pushToast({
          title: 'Phiên đăng nhập đã hết hạn',
          description: 'Vui lòng đăng nhập lại để tiếp tục sử dụng tính năng tài khoản.',
          tone: 'warn',
        });

        return null;
      }
    });

    return () => {
      registerAuthTokenProvider(null);
      registerTokenRefresher(null);
    };
  }, [applyAuthResponse, clearSessionState, pushToast]);

  const meQuery = useQuery({
    queryKey: AUTH_ME_QUERY_KEY,
    queryFn: async ({ signal }) => {
      try {
        const profile = await getCurrentUserProfile(signal);
        saveStoredUserProfile(profile);

        return profile;
      } catch (error: unknown) {
        if (isApiProblemError(error) && error.status === 401) {
          clearSessionState();
        }

        throw error;
      }
    },
    enabled: Boolean(accessToken),
    staleTime: 60_000,
    retry: false,
  });

  const user = accessToken ? (meQuery.data ?? cachedUser) : null;
  const isAuthenticated = Boolean(accessToken && user);
  const isAdmin = user?.role === UserRole.ADMIN;
  const isRestoringSession = Boolean(accessToken && !user && meQuery.isPending);

  const openAuthModal = useCallback((options?: OpenAuthModalOptions) => {
    setAuthModalTab(options?.tab ?? 'login');
    setAuthPromptMessage(options?.promptMessage ?? null);
    setIsAuthModalOpen(true);
  }, []);

  const closeAuthModal = useCallback(() => {
    setIsAuthModalOpen(false);
    setAuthPromptMessage(null);
  }, []);

  const openProfileModal = useCallback((tab: ProfileModalTab = 'info') => {
    setProfileModalTab(tab);
    setIsProfileModalOpen(true);
  }, []);

  const closeProfileModal = useCallback(() => {
    setIsProfileModalOpen(false);
  }, []);

  const login = useCallback(
    async (payload: LoginRequest): Promise<UserProfileResponse> => {
      const response = await loginUser(payload);
      const profile = applyAuthResponse(response);
      setIsAuthModalOpen(false);
      setAuthPromptMessage(null);
      pushToast({
        title: `Chào mừng ${profile.fullName}`,
        description: 'Bạn đã đăng nhập thành công vào EVRoute.',
        tone: 'ok',
      });

      return profile;
    },
    [applyAuthResponse, pushToast],
  );

  const register = useCallback(
    async (payload: RegisterRequest): Promise<UserProfileResponse> => {
      const response = await registerUser(payload);
      const profile = applyAuthResponse(response);
      setIsAuthModalOpen(false);
      setAuthPromptMessage(null);
      pushToast({
        title: 'Đăng ký tài khoản thành công',
        description: `Chào mừng ${profile.fullName} đến với EVRoute.`,
        tone: 'ok',
      });

      return profile;
    },
    [applyAuthResponse, pushToast],
  );

  const logout = useCallback(async (): Promise<void> => {
    const currentRefresh = refreshTokenRef.current;
    try {
      if (currentRefresh) {
        await logoutSession({ refreshToken: currentRefresh });
      }
    } catch {
      // Clear local session regardless of remote revocation status.
    } finally {
      clearSessionState();
      pushToast({
        title: 'Đã đăng xuất',
        description: 'Bạn đang sử dụng EVRoute ở chế độ Khách.',
        tone: 'info',
      });
    }
  }, [clearSessionState, pushToast]);

  const logoutAll = useCallback(async (): Promise<void> => {
    await logoutAllSessions();
    clearSessionState();
    pushToast({
      title: 'Đã đăng xuất mọi thiết bị',
      description: 'Tất cả phiên đăng nhập trên các thiết bị khác đã được thu hồi.',
      tone: 'ok',
    });
  }, [clearSessionState, pushToast]);

  const updateProfile = useCallback(
    async (payload: UpdateProfileRequest): Promise<UserProfileResponse> => {
      const updated = await updateCurrentUserProfile(payload);
      setCachedUser(updated);
      saveStoredUserProfile(updated);
      queryClient.setQueryData(AUTH_ME_QUERY_KEY, updated);
      pushToast({
        title: 'Đã cập nhật hồ sơ',
        description: 'Thông tin cá nhân của bạn đã được lưu.',
        tone: 'ok',
      });

      return updated;
    },
    [pushToast, queryClient],
  );

  const changePassword = useCallback(
    async (payload: ChangePasswordRequest): Promise<void> => {
      await changeCurrentUserPassword(payload);
      pushToast({
        title: 'Đổi mật khẩu thành công',
        description: 'Các phiên đăng nhập trên thiết bị khác đã được đăng xuất để bảo mật.',
        tone: 'ok',
      });
    },
    [pushToast],
  );

  const value = useMemo(
    () => ({
      user,
      isAuthenticated,
      isAdmin,
      isRestoringSession,
      isAuthModalOpen,
      authModalTab,
      authPromptMessage,
      isProfileModalOpen,
      profileModalTab,
      openAuthModal,
      closeAuthModal,
      setAuthModalTab,
      openProfileModal,
      closeProfileModal,
      setProfileModalTab,
      login,
      register,
      logout,
      logoutAll,
      updateProfile,
      changePassword,
    }),
    [
      user,
      isAuthenticated,
      isAdmin,
      isRestoringSession,
      isAuthModalOpen,
      authModalTab,
      authPromptMessage,
      isProfileModalOpen,
      profileModalTab,
      openAuthModal,
      closeAuthModal,
      openProfileModal,
      closeProfileModal,
      login,
      register,
      logout,
      logoutAll,
      updateProfile,
      changePassword,
    ],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
