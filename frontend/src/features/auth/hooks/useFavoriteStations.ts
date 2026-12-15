import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useCallback, useMemo, useState } from 'react';

import {
  listMyFavoriteStations,
  removeFavoriteStation,
  saveFavoriteStation,
} from '@/features/auth/api/authApi';
import { AUTH_FAVORITES_QUERY_KEY, useAuth } from '@/features/auth/context/authContext';
import type { FavoriteStationResponse } from '@/features/auth/types/auth.types';
import { isApiProblemError } from '@/shared/api/problemDetails';
import { useToast } from '@/shared/hooks/toastContext';

export interface UseFavoriteStationsResult {
  favorites: FavoriteStationResponse[];
  favoriteIds: ReadonlySet<string>;
  isLoading: boolean;
  isError: boolean;
  error: unknown;
  refetch: () => Promise<unknown>;
  isFavorite: (stationId: string) => boolean;
  isToggling: (stationId: string) => boolean;
  toggleFavorite: (stationId: string, stationName?: string) => Promise<boolean>;
  removeFavorite: (stationId: string, stationName?: string) => Promise<void>;
}

export function useFavoriteStations(): UseFavoriteStationsResult {
  const { isAuthenticated, openAuthModal } = useAuth();
  const { pushToast } = useToast();
  const queryClient = useQueryClient();
  const [pendingStationId, setPendingStationId] = useState<string | null>(null);

  const favoritesQuery = useQuery({
    queryKey: AUTH_FAVORITES_QUERY_KEY,
    queryFn: ({ signal }) => listMyFavoriteStations(signal),
    enabled: isAuthenticated,
    staleTime: 60_000,
  });

  const favorites = useMemo(
    () => (isAuthenticated ? (favoritesQuery.data ?? []) : []),
    [favoritesQuery.data, isAuthenticated],
  );

  const favoriteIds = useMemo(
    () => new Set(favorites.map((item) => item.stationId)),
    [favorites],
  );

  const saveMutation = useMutation({
    mutationFn: ({ stationId, note }: { stationId: string; note?: string | null }) =>
      saveFavoriteStation(stationId, note ? { note } : {}),
    onSuccess: (saved) => {
      queryClient.setQueryData<FavoriteStationResponse[]>(AUTH_FAVORITES_QUERY_KEY, (prev = []) => {
        const filtered = prev.filter((item) => item.stationId !== saved.stationId);

        return [saved, ...filtered];
      });
      void queryClient.invalidateQueries({ queryKey: AUTH_FAVORITES_QUERY_KEY });
    },
  });

  const removeMutation = useMutation({
    mutationFn: (stationId: string) => removeFavoriteStation(stationId),
    onSuccess: (_data, stationId) => {
      queryClient.setQueryData<FavoriteStationResponse[]>(AUTH_FAVORITES_QUERY_KEY, (prev = []) =>
        prev.filter((item) => item.stationId !== stationId),
      );
      void queryClient.invalidateQueries({ queryKey: AUTH_FAVORITES_QUERY_KEY });
    },
  });

  const isFavorite = useCallback(
    (stationId: string) => favoriteIds.has(stationId),
    [favoriteIds],
  );

  const isToggling = useCallback(
    (stationId: string) => pendingStationId === stationId,
    [pendingStationId],
  );

  const toggleFavorite = useCallback(
    async (stationId: string, stationName?: string): Promise<boolean> => {
      if (!isAuthenticated) {
        pushToast({
          title: 'Cần tài khoản để lưu trạm yêu thích',
          description: 'Vui lòng đăng nhập hoặc đăng ký tài khoản EVRoute để sử dụng tính năng này.',
          tone: 'warn',
        });
        openAuthModal({
          tab: 'login',
          promptMessage:
            'Đăng nhập hoặc tạo tài khoản EVRoute để lưu trạm sạc yêu thích và xem lại nhanh trên mọi thiết bị.',
        });

        return false;
      }

      const currentlyFavorite = favoriteIds.has(stationId);
      setPendingStationId(stationId);

      try {
        if (currentlyFavorite) {
          await removeMutation.mutateAsync(stationId);
          pushToast({
            title: 'Đã bỏ khỏi trạm yêu thích',
            description: stationName ? `Đã gỡ "${stationName}" khỏi danh sách yêu thích.` : undefined,
            tone: 'info',
          });

          return false;
        }

        await saveMutation.mutateAsync({
          stationId,
          note: stationName ? stationName.slice(0, 200) : null,
        });
        pushToast({
          title: 'Đã lưu vào trạm yêu thích',
          description: stationName ? `Đã thêm "${stationName}" vào danh sách yêu thích.` : undefined,
          tone: 'ok',
        });

        return true;
      } catch (error: unknown) {
        pushToast({
          title: 'Không thể cập nhật trạm yêu thích',
          description: isApiProblemError(error)
            ? error.detail
            : 'Vui lòng thử lại sau ít phút.',
          tone: 'danger',
        });

        return currentlyFavorite;
      } finally {
        setPendingStationId((current) => (current === stationId ? null : current));
      }
    },
    [favoriteIds, isAuthenticated, openAuthModal, pushToast, removeMutation, saveMutation],
  );

  const removeFavorite = useCallback(
    async (stationId: string, stationName?: string): Promise<void> => {
      if (!isAuthenticated) {
        return;
      }

      setPendingStationId(stationId);
      try {
        await removeMutation.mutateAsync(stationId);
        pushToast({
          title: 'Đã bỏ khỏi trạm yêu thích',
          description: stationName ? `Đã gỡ "${stationName}" khỏi danh sách yêu thích.` : undefined,
          tone: 'info',
        });
      } catch (error: unknown) {
        pushToast({
          title: 'Không thể gỡ trạm yêu thích',
          description: isApiProblemError(error) ? error.detail : 'Vui lòng thử lại sau ít phút.',
          tone: 'danger',
        });
      } finally {
        setPendingStationId((current) => (current === stationId ? null : current));
      }
    },
    [isAuthenticated, pushToast, removeMutation],
  );

  return {
    favorites,
    favoriteIds,
    isLoading: isAuthenticated && favoritesQuery.isLoading,
    isError: isAuthenticated && favoritesQuery.isError,
    error: favoritesQuery.error,
    refetch: () => favoritesQuery.refetch(),
    isFavorite,
    isToggling,
    toggleFavorite,
    removeFavorite,
  };
}
