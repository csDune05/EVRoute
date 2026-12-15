import { AlertTriangle } from 'lucide-react';

import { useAdminStationMutations } from '@/features/admin/hooks/useAdminStations';
import type { StationSummary } from '@/features/stations';
import { Button, Modal } from '@/shared/components/ui';

export interface DeactivateStationModalProps {
  station: StationSummary | null;
  onClose: () => void;
}

export function DeactivateStationModal({ station, onClose }: DeactivateStationModalProps) {
  const { deactivateMutation } = useAdminStationMutations();

  const handleConfirm = async () => {
    if (!station) {
      return;
    }

    try {
      await deactivateMutation.mutateAsync(station.id);
      onClose();
    } catch {
      // Error toast is already displayed by mutation onError.
    }
  };

  return (
    <Modal
      isOpen={Boolean(station)}
      onClose={onClose}
      title="Xác nhận ngừng hoạt động trạm"
      size="sm"
    >
      {station && (
        <div className="space-y-4">
          <div className="flex items-start gap-3 rounded-xl border border-status-warn/30 bg-status-warn-bg/60 p-3">
            <AlertTriangle
              className="h-5 w-5 shrink-0 text-status-warn mt-0.5"
              aria-hidden="true"
            />
            <div className="space-y-1 text-xs text-ink-secondary leading-relaxed">
              <p className="font-semibold text-ink-primary">{station.name}</p>
              <p>
                Thao tác này sẽ chuyển trạng thái trạm sang{' '}
                <strong className="text-ink-primary">Ngừng hoạt động (INACTIVE)</strong> và tự động
                loại trạm khỏi danh sách gợi ý định tuyến. Dữ liệu lịch sử vẫn được giữ an toàn.
              </p>
            </div>
          </div>

          <div className="flex items-center justify-end gap-2">
            <Button type="button" variant="secondary" size="sm" onClick={onClose}>
              Hủy
            </Button>
            <Button
              type="button"
              variant="danger"
              size="sm"
              isLoading={deactivateMutation.isPending}
              onClick={() => void handleConfirm()}
            >
              Ngừng hoạt động trạm
            </Button>
          </div>
        </div>
      )}
    </Modal>
  );
}
