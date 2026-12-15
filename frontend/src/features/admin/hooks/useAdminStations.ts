import { useMutation, useQueryClient } from '@tanstack/react-query';

import {
  createAdminStation,
  deactivateAdminStation,
  deleteAdminStationImage,
  patchAdminStationAvailability,
  updateAdminStation,
  uploadAdminStationImage,
} from '@/features/admin/api/adminStationsApi';
import type {
  StationWriteRequest,
  UpdateStationAvailabilityRequest,
} from '@/features/admin/types/admin.types';
import { isApiProblemError } from '@/shared/api/problemDetails';
import { useToast } from '@/shared/hooks/toastContext';

export function useAdminStationMutations() {
  const queryClient = useQueryClient();
  const { pushToast } = useToast();

  const invalidateStationQueries = () => {
    void queryClient.invalidateQueries({ queryKey: ['stations'] });
    void queryClient.invalidateQueries({ queryKey: ['statistics'] });
  };

  const createMutation = useMutation({
    mutationFn: (payload: StationWriteRequest) => createAdminStation(payload),
    onSuccess: (created) => {
      invalidateStationQueries();
      pushToast({
        title: 'Đã tạo trạm sạc mới',
        description: `${created.name} đã được thêm vào hệ thống và đồng bộ định tuyến.`,
        tone: 'ok',
      });
    },
    onError: (error: unknown) => {
      pushToast({
        title: 'Không thể tạo trạm sạc',
        description: isApiProblemError(error) ? error.detail : 'Vui lòng kiểm tra lại dữ liệu nhập.',
        tone: 'danger',
      });
    },
  });

  const updateMutation = useMutation({
    mutationFn: ({ stationId, payload }: { stationId: string; payload: StationWriteRequest }) =>
      updateAdminStation(stationId, payload),
    onSuccess: (updated) => {
      invalidateStationQueries();
      pushToast({
        title: 'Đã cập nhật hồ sơ trạm',
        description: `Thay đổi tại ${updated.name} đã được lưu.`,
        tone: 'ok',
      });
    },
    onError: (error: unknown) => {
      pushToast({
        title: 'Không thể cập nhật trạm',
        description: isApiProblemError(error) ? error.detail : 'Vui lòng thử lại sau.',
        tone: 'danger',
      });
    },
  });

  const deactivateMutation = useMutation({
    mutationFn: (stationId: string) => deactivateAdminStation(stationId),
    onSuccess: () => {
      invalidateStationQueries();
      pushToast({
        title: 'Đã ngừng hoạt động trạm',
        description: 'Trạng thái trạm đã chuyển sang Ngừng hoạt động (INACTIVE).',
        tone: 'info',
      });
    },
    onError: (error: unknown) => {
      pushToast({
        title: 'Không thể ngừng hoạt động trạm',
        description: isApiProblemError(error) ? error.detail : 'Vui lòng thử lại sau.',
        tone: 'danger',
      });
    },
  });

  const patchAvailabilityMutation = useMutation({
    mutationFn: ({
      stationId,
      payload,
    }: {
      stationId: string;
      payload: UpdateStationAvailabilityRequest;
    }) => patchAdminStationAvailability(stationId, payload),
    onSuccess: () => {
      invalidateStationQueries();
      pushToast({
        title: 'Đã cập nhật chỗ trống trực tiếp',
        description: 'Trạng thái khả dụng mới đã được ghi nhận và phát sự kiện đồng bộ.',
        tone: 'ok',
      });
    },
    onError: (error: unknown) => {
      pushToast({
        title: 'Không thể cập nhật khả dụng',
        description: isApiProblemError(error) ? error.detail : 'Vui lòng kiểm tra số lượng nhập.',
        tone: 'danger',
      });
    },
  });

  const uploadImageMutation = useMutation({
    mutationFn: ({ stationId, file }: { stationId: string; file: File }) =>
      uploadAdminStationImage(stationId, file),
    onSuccess: () => {
      invalidateStationQueries();
    },
    onError: (error: unknown) => {
      pushToast({
        title: 'Không thể tải ảnh trạm lên MinIO',
        description: isApiProblemError(error)
          ? error.detail
          : 'Vui lòng kiểm tra định dạng ảnh (JPEG/PNG/WEBP, tối đa 5 MB) và thử lại.',
        tone: 'warn',
      });
    },
  });

  const deleteImageMutation = useMutation({
    mutationFn: (stationId: string) => deleteAdminStationImage(stationId),
    onSuccess: () => {
      invalidateStationQueries();
    },
    onError: (error: unknown) => {
      pushToast({
        title: 'Không thể xóa ảnh trạm',
        description: isApiProblemError(error) ? error.detail : 'Vui lòng thử lại sau.',
        tone: 'warn',
      });
    },
  });

  return {
    createMutation,
    updateMutation,
    deactivateMutation,
    patchAvailabilityMutation,
    uploadImageMutation,
    deleteImageMutation,
  };
}
