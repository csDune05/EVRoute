import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useCallback, useMemo } from 'react';

import {
  createMyVehicle,
  deleteMyVehicle,
  listMyVehicles,
  updateMyVehicle,
} from '@/features/auth/api/authApi';
import { AUTH_VEHICLES_QUERY_KEY, useAuth } from '@/features/auth/context/authContext';
import type {
  UpsertUserVehicleRequest,
  UserVehicleResponse,
} from '@/features/auth/types/auth.types';
import { isApiProblemError } from '@/shared/api/problemDetails';
import { useToast } from '@/shared/hooks/toastContext';

export interface UseUserVehiclesResult {
  vehicles: UserVehicleResponse[];
  defaultVehicle: UserVehicleResponse | null;
  isLoading: boolean;
  isError: boolean;
  error: unknown;
  isSaving: boolean;
  deletingId: string | null;
  settingDefaultId: string | null;
  refetch: () => Promise<unknown>;
  createVehicle: (payload: UpsertUserVehicleRequest) => Promise<UserVehicleResponse>;
  updateVehicle: (
    vehicleId: string,
    payload: UpsertUserVehicleRequest,
  ) => Promise<UserVehicleResponse>;
  deleteVehicle: (vehicleId: string) => Promise<void>;
  setDefaultVehicle: (vehicle: UserVehicleResponse) => Promise<UserVehicleResponse>;
}

export function useUserVehicles(): UseUserVehiclesResult {
  const { isAuthenticated } = useAuth();
  const { pushToast } = useToast();
  const queryClient = useQueryClient();

  const vehiclesQuery = useQuery({
    queryKey: AUTH_VEHICLES_QUERY_KEY,
    queryFn: ({ signal }) => listMyVehicles(signal),
    enabled: isAuthenticated,
    staleTime: 60_000,
    retry: false,
  });

  const vehicles = useMemo(() => {
    const raw = vehiclesQuery.data ?? [];

    return [...raw].sort((a, b) => {
      if (a.isDefault !== b.isDefault) {
        return a.isDefault ? -1 : 1;
      }

      return b.updatedAt.localeCompare(a.updatedAt);
    });
  }, [vehiclesQuery.data]);

  const defaultVehicle = useMemo(
    () => vehicles.find((item) => item.isDefault) ?? vehicles[0] ?? null,
    [vehicles],
  );

  const createMutation = useMutation({
    mutationFn: (payload: UpsertUserVehicleRequest) => createMyVehicle(payload),
    onSuccess: (created) => {
      void queryClient.invalidateQueries({ queryKey: AUTH_VEHICLES_QUERY_KEY });
      pushToast({
        title: 'Đã thêm xe cá nhân',
        description: `${created.nickname} đã sẵn sàng để lập hành trình theo pin.`,
        tone: 'ok',
      });
    },
    onError: (error: unknown) => {
      pushToast({
        title: 'Không thể thêm xe cá nhân',
        description: isApiProblemError(error) ? error.detail : 'Vui lòng kiểm tra lại thông số xe.',
        tone: 'danger',
      });
    },
  });

  const updateMutation = useMutation({
    mutationFn: ({
      vehicleId,
      payload,
    }: {
      vehicleId: string;
      payload: UpsertUserVehicleRequest;
    }) => updateMyVehicle(vehicleId, payload),
    onSuccess: (updated) => {
      void queryClient.invalidateQueries({ queryKey: AUTH_VEHICLES_QUERY_KEY });
      pushToast({
        title: 'Đã cập nhật thông số xe',
        description: `Thông tin ${updated.nickname} đã được lưu.`,
        tone: 'ok',
      });
    },
    onError: (error: unknown) => {
      pushToast({
        title: 'Không thể cập nhật xe',
        description: isApiProblemError(error) ? error.detail : 'Vui lòng thử lại sau.',
        tone: 'danger',
      });
    },
  });

  const defaultMutation = useMutation({
    mutationFn: (vehicle: UserVehicleResponse) =>
      updateMyVehicle(vehicle.id, {
        nickname: vehicle.nickname,
        vehicleProfileCode: vehicle.vehicleProfileCode,
        batteryCapacityKwh: vehicle.batteryCapacityKwh,
        consumptionKwhPer100km: vehicle.consumptionKwhPer100km,
        preferredConnectorCode: vehicle.preferredConnectorCode,
        isDefault: true,
      }),
    onSuccess: (updated) => {
      void queryClient.invalidateQueries({ queryKey: AUTH_VEHICLES_QUERY_KEY });
      pushToast({
        title: 'Đã đặt xe mặc định',
        description: `${updated.nickname} sẽ được chọn sẵn khi lập hành trình pin.`,
        tone: 'ok',
      });
    },
    onError: (error: unknown) => {
      pushToast({
        title: 'Không thể đặt xe mặc định',
        description: isApiProblemError(error) ? error.detail : 'Vui lòng thử lại sau.',
        tone: 'danger',
      });
    },
  });

  const deleteMutation = useMutation({
    mutationFn: (vehicleId: string) => deleteMyVehicle(vehicleId),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: AUTH_VEHICLES_QUERY_KEY });
      pushToast({
        title: 'Đã xóa xe cá nhân',
        tone: 'info',
      });
    },
    onError: (error: unknown) => {
      pushToast({
        title: 'Không thể xóa xe',
        description: isApiProblemError(error) ? error.detail : 'Vui lòng thử lại sau.',
        tone: 'danger',
      });
    },
  });

  const createVehicle = useCallback(
    (payload: UpsertUserVehicleRequest) => createMutation.mutateAsync(payload),
    [createMutation],
  );

  const updateVehicle = useCallback(
    (vehicleId: string, payload: UpsertUserVehicleRequest) =>
      updateMutation.mutateAsync({ vehicleId, payload }),
    [updateMutation],
  );

  const deleteVehicle = useCallback(
    (vehicleId: string) => deleteMutation.mutateAsync(vehicleId),
    [deleteMutation],
  );

  const setDefaultVehicle = useCallback(
    (vehicle: UserVehicleResponse) => defaultMutation.mutateAsync(vehicle),
    [defaultMutation],
  );

  return {
    vehicles,
    defaultVehicle,
    isLoading: vehiclesQuery.isLoading,
    isError: vehiclesQuery.isError,
    error: vehiclesQuery.error,
    isSaving: createMutation.isPending || updateMutation.isPending,
    deletingId: deleteMutation.isPending ? (deleteMutation.variables ?? null) : null,
    settingDefaultId: defaultMutation.isPending ? (defaultMutation.variables?.id ?? null) : null,
    refetch: vehiclesQuery.refetch,
    createVehicle,
    updateVehicle,
    deleteVehicle,
    setDefaultVehicle,
  };
}
