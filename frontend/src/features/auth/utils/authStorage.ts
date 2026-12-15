import type { UserProfileResponse } from '@/features/auth/types/auth.types';

const ACCESS_TOKEN_KEY = 'evroute_access_token';
const REFRESH_TOKEN_KEY = 'evroute_refresh_token';
const USER_PROFILE_KEY = 'evroute_user_profile';

export interface StoredAuthSession {
  accessToken: string | null;
  refreshToken: string | null;
  user: UserProfileResponse | null;
}

function getStorage(): Storage | null {
  if (typeof window === 'undefined') {
    return null;
  }

  try {
    return window.localStorage;
  } catch {
    return null;
  }
}

export function loadStoredAuthSession(): StoredAuthSession {
  const storage = getStorage();
  if (!storage) {
    return { accessToken: null, refreshToken: null, user: null };
  }

  try {
    const accessToken = storage.getItem(ACCESS_TOKEN_KEY);
    const refreshToken = storage.getItem(REFRESH_TOKEN_KEY);
    const rawUser = storage.getItem(USER_PROFILE_KEY);
    const user = rawUser ? (JSON.parse(rawUser) as UserProfileResponse) : null;

    return { accessToken, refreshToken, user };
  } catch {
    return { accessToken: null, refreshToken: null, user: null };
  }
}

export function saveAuthTokens(accessToken: string, refreshToken: string): void {
  const storage = getStorage();
  if (!storage) {
    return;
  }

  try {
    storage.setItem(ACCESS_TOKEN_KEY, accessToken);
    storage.setItem(REFRESH_TOKEN_KEY, refreshToken);
  } catch {
    // Ignore storage quota or private-mode errors safely.
  }
}

export function saveStoredUserProfile(user: UserProfileResponse): void {
  const storage = getStorage();
  if (!storage) {
    return;
  }

  try {
    storage.setItem(USER_PROFILE_KEY, JSON.stringify(user));
  } catch {
    // Ignore storage quota or private-mode errors safely.
  }
}

export function clearStoredAuthSession(): void {
  const storage = getStorage();
  if (!storage) {
    return;
  }

  try {
    storage.removeItem(ACCESS_TOKEN_KEY);
    storage.removeItem(REFRESH_TOKEN_KEY);
    storage.removeItem(USER_PROFILE_KEY);
  } catch {
    // Ignore storage errors safely.
  }
}
