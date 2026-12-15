export { AdminGuard } from '@/features/auth/components/AdminGuard';
export { AuthModal } from '@/features/auth/components/AuthModal';
export { ProfileModal } from '@/features/auth/components/ProfileModal';
export { useAuth } from '@/features/auth/context/authContext';
export type {
  AuthContextValue,
  AuthModalTab,
  OpenAuthModalOptions,
  ProfileModalTab,
} from '@/features/auth/context/authContext';
export { AuthProvider } from '@/features/auth/context/AuthProvider';
export { useFavoriteStations } from '@/features/auth/hooks/useFavoriteStations';
export type { UseFavoriteStationsResult } from '@/features/auth/hooks/useFavoriteStations';
export { useUserVehicles } from '@/features/auth/hooks/useUserVehicles';
export type { UseUserVehiclesResult } from '@/features/auth/hooks/useUserVehicles';
export type {
  AuthResponse,
  ChangePasswordRequest,
  FavoriteStationResponse,
  LoginRequest,
  RegisterRequest,
  SaveFavoriteStationRequest,
  UpdateProfileRequest,
  UpsertUserVehicleRequest,
  UserProfileResponse,
  UserVehicleResponse,
} from '@/features/auth/types/auth.types';
