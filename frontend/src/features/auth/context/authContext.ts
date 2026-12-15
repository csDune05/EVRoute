import { createContext, useContext } from 'react';

import type {
  ChangePasswordRequest,
  LoginRequest,
  RegisterRequest,
  UpdateProfileRequest,
  UserProfileResponse,
} from '@/features/auth/types/auth.types';

export type AuthModalTab = 'login' | 'register';
export type ProfileModalTab = 'info' | 'vehicles' | 'favorites' | 'security';

export const AUTH_ME_QUERY_KEY = ['auth', 'me'] as const;
export const AUTH_FAVORITES_QUERY_KEY = ['auth', 'favorites'] as const;
export const AUTH_VEHICLES_QUERY_KEY = ['auth', 'vehicles'] as const;

export interface OpenAuthModalOptions {
  tab?: AuthModalTab;
  promptMessage?: string | null;
}

export interface AuthContextValue {
  user: UserProfileResponse | null;
  isAuthenticated: boolean;
  isAdmin: boolean;
  isRestoringSession: boolean;
  isAuthModalOpen: boolean;
  authModalTab: AuthModalTab;
  authPromptMessage: string | null;
  isProfileModalOpen: boolean;
  profileModalTab: ProfileModalTab;
  openAuthModal: (options?: OpenAuthModalOptions) => void;
  closeAuthModal: () => void;
  setAuthModalTab: (tab: AuthModalTab) => void;
  openProfileModal: (tab?: ProfileModalTab) => void;
  closeProfileModal: () => void;
  setProfileModalTab: (tab: ProfileModalTab) => void;
  login: (payload: LoginRequest) => Promise<UserProfileResponse>;
  register: (payload: RegisterRequest) => Promise<UserProfileResponse>;
  logout: () => Promise<void>;
  logoutAll: () => Promise<void>;
  updateProfile: (payload: UpdateProfileRequest) => Promise<UserProfileResponse>;
  changePassword: (payload: ChangePasswordRequest) => Promise<void>;
}

export const AuthContext = createContext<AuthContextValue | null>(null);

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth phải được sử dụng bên trong AuthProvider.');
  }

  return context;
}
