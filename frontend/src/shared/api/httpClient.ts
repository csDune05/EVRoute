import axios from 'axios';
import type { InternalAxiosRequestConfig } from 'axios';

import { toApiProblemError } from '@/shared/api/problemDetails';
import { generateTraceId } from '@/shared/lib/traceId';

const DEFAULT_GATEWAY_URL = 'http://localhost:8080';
const REQUEST_TIMEOUT_MS = 15_000;

export const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || DEFAULT_GATEWAY_URL).replace(
  /\/+$/,
  '',
);

export const API_PREFIX = {
  CHARGING: '/charging-infrastructure/api/v1',
  ROUTING: '/routing/api/v1',
  IAM: '/iam/api/v1',
  ASSISTANT: '/assistant/api/v1',
} as const;

const AUTH_REFRESH_EXCLUDED_PATHS = [
  `${API_PREFIX.IAM}/auth/login`,
  `${API_PREFIX.IAM}/auth/register`,
  `${API_PREFIX.IAM}/auth/refresh`,
  `${API_PREFIX.IAM}/auth/logout`,
];

interface RetryableAxiosRequestConfig extends InternalAxiosRequestConfig {
  _retry?: boolean;
}

type AuthTokenProvider = () => string | null;
type TokenRefresher = () => Promise<string | null>;

let authTokenProvider: AuthTokenProvider | null = null;
let tokenRefresher: TokenRefresher | null = null;
let refreshInFlight: Promise<string | null> | null = null;

export function registerAuthTokenProvider(provider: AuthTokenProvider | null): void {
  authTokenProvider = provider;
}

export function registerTokenRefresher(refresher: TokenRefresher | null): void {
  tokenRefresher = refresher;
  refreshInFlight = null;
}

function isAuthRefreshExcluded(url?: string): boolean {
  if (!url) {
    return false;
  }

  return AUTH_REFRESH_EXCLUDED_PATHS.some((path) => url.includes(path));
}

async function runSingleFlightRefresh(): Promise<string | null> {
  if (!tokenRefresher) {
    return null;
  }

  if (!refreshInFlight) {
    refreshInFlight = tokenRefresher().finally(() => {
      refreshInFlight = null;
    });
  }

  return refreshInFlight;
}

export const httpClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: REQUEST_TIMEOUT_MS,
  headers: {
    Accept: 'application/json',
  },
});

httpClient.interceptors.request.use((config) => {
  const traceId = generateTraceId();
  config.headers.set('X-Trace-Id', traceId);

  const token = authTokenProvider?.();
  if (token && !config.headers.get('Authorization')) {
    config.headers.set('Authorization', `Bearer ${token}`);
  }

  return config;
});

httpClient.interceptors.response.use(
  (response) => response,
  async (error: unknown) => {
    if (axios.isAxiosError(error)) {
      const originalRequest = error.config as RetryableAxiosRequestConfig | undefined;
      const status = error.response?.status;

      if (
        status === 401 &&
        originalRequest &&
        !originalRequest._retry &&
        !isAuthRefreshExcluded(originalRequest.url) &&
        tokenRefresher
      ) {
        originalRequest._retry = true;
        const freshAccessToken = await runSingleFlightRefresh();

        if (freshAccessToken) {
          originalRequest.headers.set('Authorization', `Bearer ${freshAccessToken}`);

          return httpClient(originalRequest);
        }
      }
    }

    const fallbackTraceId =
      axios.isAxiosError(error) && typeof error.config?.headers?.get === 'function'
        ? String(error.config.headers.get('X-Trace-Id') ?? generateTraceId())
        : generateTraceId();

    return Promise.reject(toApiProblemError(error, fallbackTraceId));
  },
);
