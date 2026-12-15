export { AdminGuard } from '@/features/auth/components/AdminGuard';
export { AuthModal } from '@/features/auth/components/AuthModal';
export { ProfileModal } from '@/features/auth/components/ProfileModal';
export { useAuth } from '@/features/auth/context/authContext';
export type {
  AuthContextValue,
  AuthModalTab,
  OpenAuthModalOptions,
} from '@/features/auth/context/authContext';
export { AuthProvider } from '@/features/auth/context/AuthProvider';
export { useFavoriteStations } from '@/features/auth/hooks/useFavoriteStations';
export type { UseFavoriteStationsResult } from '@/features/auth/hooks/useFavoriteStations';
export type {
  AuthResponse,
  ChangePasswordRequest,
  FavoriteStationResponse,
  LoginRequest,
  RegisterRequest,
  SaveFavoriteStationRequest,
  UpdateProfileRequest,
  UserProfileResponse,
} from '@/features/auth/types/auth.types';
