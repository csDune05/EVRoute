import { BatteryCharging, Zap } from 'lucide-react';
import { useState } from 'react';
import type { FormEvent } from 'react';

import { useAdminStationMutations } from '@/features/admin/hooks/useAdminStations';
import type {
  ChargingAvailabilityPatchItem,
  SwapAvailabilityPatchItem,
} from '@/features/admin/types/admin.types';
import {
  parseNullableNonNegativeInt,
  validateAvailabilityCounts,
} from '@/features/admin/utils/adminStationMapper';
import { useStationAvailability } from '@/features/stations';
import type { StationAvailability, StationSummary } from '@/features/stations';
import { isApiProblemError } from '@/shared/api/problemDetails';
import { AvailabilityBadge } from '@/shared/components/domain';
import { Button, EmptyState, ErrorBanner, Modal, Skeleton } from '@/shared/components/ui';
import { SERVICE_TYPE_LABELS } from '@/shared/constants/labels';
import { formatDateTime, formatPowerKw } from '@/shared/lib/formatters';

export interface AvailabilityPatchModalProps {
  station: StationSummary | null;
  onClose: () => void;
}

export function AvailabilityPatchModal({ station, onClose }: AvailabilityPatchModalProps) {
  const availabilityQuery = useStationAvailability(station?.id, Boolean(station));

  return (
    <Modal
      isOpen={Boolean(station)}
      onClose={onClose}
      title={station ? `Cập nhật chỗ trống · ${station.name}` : 'Cập nhật chỗ trống'}
      size="lg"
    >
      {!station ? null : availabilityQuery.isLoading ? (
        <div className="space-y-3">
          <Skeleton className="h-24 w-full rounded-xl" />
          <Skeleton className="h-24 w-full rounded-xl" />
        </div>
      ) : availabilityQuery.isError ? (
        <ErrorBanner
          error={availabilityQuery.error}
          onRetry={() => {
            void availabilityQuery.refetch();
          }}
        />
      ) : availabilityQuery.data ? (
        <AvailabilityPatchFormBody
          key={`${station.id}-${availabilityQuery.data.generatedAt}`}
          station={station}
          availability={availabilityQuery.data}
          onClose={onClose}
        />
      ) : null}
    </Modal>
  );
}

interface AvailabilityPatchFormBodyProps {
  station: StationSummary;
  availability: StationAvailability;
  onClose: () => void;
}

interface ChargingDraftItem {
  capabilityId: string;
  label: string;
  operationalPortCount: string;
  availablePortCount: string;
  observedAt: string | null;
}

interface SwapDraftItem {
  capabilityId: string;
  label: string;
  operationalSlotCount: string;
  readyBatteryCount: string;
  observedAt: string | null;
}

function buildInitialChargingDrafts(availability: StationAvailability): ChargingDraftItem[] {
  const rows: ChargingDraftItem[] = [];
  for (const service of availability.services) {
    for (const item of service.charging) {
      const connector = item.connectorTypeCode ?? 'Chưa rõ đầu nối';
      const power = item.maxPowerKw !== null ? ` · ${formatPowerKw(item.maxPowerKw)}` : '';
      rows.push({
        capabilityId: item.capabilityId,
        label: `${SERVICE_TYPE_LABELS[service.serviceType]} · ${connector}${power}`,
        operationalPortCount:
          item.operationalPortCount !== null ? String(item.operationalPortCount) : '',
        availablePortCount:
          item.availablePortCount !== null ? String(item.availablePortCount) : '',
        observedAt: item.observedAt,
      });
    }
  }

  return rows;
}

function buildInitialSwapDrafts(availability: StationAvailability): SwapDraftItem[] {
  const rows: SwapDraftItem[] = [];
  for (const service of availability.services) {
    for (const item of service.batterySwap) {
      rows.push({
        capabilityId: item.capabilityId,
        label: `${SERVICE_TYPE_LABELS[service.serviceType]} · ${item.compatibleBatteryType ?? 'Tủ đổi pin'}`,
        operationalSlotCount:
          item.operationalSlotCount !== null ? String(item.operationalSlotCount) : '',
        readyBatteryCount: item.readyBatteryCount !== null ? String(item.readyBatteryCount) : '',
        observedAt: item.observedAt,
      });
    }
  }

  return rows;
}

function AvailabilityPatchFormBody({
  station,
  availability,
  onClose,
}: AvailabilityPatchFormBodyProps) {
  const { patchAvailabilityMutation } = useAdminStationMutations();

  const [chargingRows, setChargingRows] = useState<ChargingDraftItem[]>(() =>
    buildInitialChargingDrafts(availability),
  );
  const [swapRows, setSwapRows] = useState<SwapDraftItem[]>(() =>
    buildInitialSwapDrafts(availability),
  );
  const [formError, setFormError] = useState<string | null>(null);

  const hasAnyCapability = chargingRows.length > 0 || swapRows.length > 0;

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setFormError(null);

    const chargingPayload: ChargingAvailabilityPatchItem[] = [];
    for (const row of chargingRows) {
      const operational = parseNullableNonNegativeInt(row.operationalPortCount);
      const available = parseNullableNonNegativeInt(row.availablePortCount);
      const err = validateAvailabilityCounts(available, operational);
      if (err) {
        setFormError(`${row.label}: ${err}`);

        return;
      }

      chargingPayload.push({
        capabilityId: row.capabilityId,
        operationalPortCount: operational,
        availablePortCount: available,
      });
    }

    const swapPayload: SwapAvailabilityPatchItem[] = [];
    for (const row of swapRows) {
      const operational = parseNullableNonNegativeInt(row.operationalSlotCount);
      const ready = parseNullableNonNegativeInt(row.readyBatteryCount);
      const err = validateAvailabilityCounts(ready, operational);
      if (err) {
        setFormError(`${row.label}: ${err}`);

        return;
      }

      swapPayload.push({
        capabilityId: row.capabilityId,
        operationalSlotCount: operational,
        readyBatteryCount: ready,
      });
    }

    try {
      await patchAvailabilityMutation.mutateAsync({
        stationId: station.id,
        payload: {
          charging: chargingPayload.length > 0 ? chargingPayload : undefined,
          batterySwap: swapPayload.length > 0 ? swapPayload : undefined,
        },
      });
      onClose();
    } catch (error: unknown) {
      setFormError(
        isApiProblemError(error) ? error.detail : 'Không thể cập nhật trạng thái khả dụng lúc này.',
      );
    }
  };

  if (!hasAnyCapability) {
    return (
      <EmptyState
        icon={<Zap className="h-5 w-5 text-ink-muted" aria-hidden="true" />}
        title="Trạm chưa khai báo nhóm cổng sạc / tủ đổi pin"
        description="Vui lòng chỉnh sửa hồ sơ trạm để bổ sung ít nhất 1 năng lực sạc hoặc tủ đổi pin trước khi cập nhật chỗ trống."
        action={
          <Button size="sm" variant="secondary" onClick={onClose}>
            Đóng
          </Button>
        }
        className="py-6"
      />
    );
  }

  return (
    <form onSubmit={(event) => void handleSubmit(event)} className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-border bg-canvas px-3 py-2.5">
        <div className="min-w-0">
          <p className="ev-caption">Trạng thái khả dụng hiện tại</p>
          <p className="ev-caption tabular-nums mt-0.5">
            Đọc lúc {formatDateTime(availability.generatedAt)}
          </p>
        </div>
        <AvailabilityBadge state={availability.state} size="sm" />
      </div>

      {chargingRows.length > 0 && (
        <div className="space-y-2.5">
          <p className="ev-label flex items-center gap-1.5">
            <Zap className="h-3.5 w-3.5 text-brand" aria-hidden="true" />
            <span>Năng lực sạc ({chargingRows.length})</span>
          </p>

          {chargingRows.map((row, idx) => (
            <div
              key={row.capabilityId}
              className="rounded-xl border border-border bg-canvas p-3 space-y-2.5"
            >
              <div className="flex items-center justify-between gap-2">
                <p className="ev-title-card truncate">{row.label}</p>
                {row.observedAt && (
                  <span className="ev-caption shrink-0 tabular-nums">
                    {formatDateTime(row.observedAt)}
                  </span>
                )}
              </div>

              <div className="grid grid-cols-2 gap-2.5">
                <label className="space-y-1">
                  <span className="ev-caption font-semibold text-ink-secondary block">
                    Cổng đang vận hành
                  </span>
                  <input
                    type="number"
                    min={0}
                    step={1}
                    placeholder="Bỏ trống nếu chưa rõ"
                    value={row.operationalPortCount}
                    onChange={(event) => {
                      const nextValue = event.target.value;
                      setChargingRows((prev) =>
                        prev.map((item, i) =>
                          i === idx ? { ...item, operationalPortCount: nextValue } : item,
                        ),
                      );
                    }}
                    className="h-9 w-full rounded-xl border border-border bg-surface px-2.5 text-[13.5px] font-semibold text-ink-primary tabular-nums focus:border-brand focus:outline-none focus:ring-2 focus:ring-brand/20"
                  />
                </label>

                <label className="space-y-1">
                  <span className="ev-caption font-semibold text-ink-secondary block">
                    Cổng đang trống
                  </span>
                  <input
                    type="number"
                    min={0}
                    step={1}
                    placeholder="Bỏ trống nếu chưa rõ"
                    value={row.availablePortCount}
                    onChange={(event) => {
                      const nextValue = event.target.value;
                      setChargingRows((prev) =>
                        prev.map((item, i) =>
                          i === idx ? { ...item, availablePortCount: nextValue } : item,
                        ),
                      );
                    }}
                    className="h-9 w-full rounded-xl border border-border bg-surface px-2.5 text-[13.5px] font-semibold text-brand tabular-nums focus:border-brand focus:outline-none focus:ring-2 focus:ring-brand/20"
                  />
                </label>
              </div>
            </div>
          ))}
        </div>
      )}

      {swapRows.length > 0 && (
        <div className="space-y-2.5">
          <p className="ev-label flex items-center gap-1.5">
            <BatteryCharging className="h-3.5 w-3.5 text-route" aria-hidden="true" />
            <span>Tủ đổi pin ({swapRows.length})</span>
          </p>

          {swapRows.map((row, idx) => (
            <div
              key={row.capabilityId}
              className="rounded-xl border border-border bg-canvas p-3 space-y-2.5"
            >
              <p className="ev-title-card truncate">{row.label}</p>

              <div className="grid grid-cols-2 gap-2.5">
                <label className="space-y-1">
                  <span className="ev-caption font-semibold text-ink-secondary block">
                    Ngăn tủ vận hành
                  </span>
                  <input
                    type="number"
                    min={0}
                    step={1}
                    placeholder="Bỏ trống nếu chưa rõ"
                    value={row.operationalSlotCount}
                    onChange={(event) => {
                      const nextValue = event.target.value;
                      setSwapRows((prev) =>
                        prev.map((item, i) =>
                          i === idx ? { ...item, operationalSlotCount: nextValue } : item,
                        ),
                      );
                    }}
                    className="h-9 w-full rounded-xl border border-border bg-surface px-2.5 text-[13.5px] font-semibold text-ink-primary tabular-nums focus:border-brand focus:outline-none focus:ring-2 focus:ring-brand/20"
                  />
                </label>

                <label className="space-y-1">
                  <span className="ev-caption font-semibold text-ink-secondary block">
                    Pin đầy sẵn sàng
                  </span>
                  <input
                    type="number"
                    min={0}
                    step={1}
                    placeholder="Bỏ trống nếu chưa rõ"
                    value={row.readyBatteryCount}
                    onChange={(event) => {
                      const nextValue = event.target.value;
                      setSwapRows((prev) =>
                        prev.map((item, i) =>
                          i === idx ? { ...item, readyBatteryCount: nextValue } : item,
                        ),
                      );
                    }}
                    className="h-9 w-full rounded-xl border border-border bg-surface px-2.5 text-[13.5px] font-semibold text-brand tabular-nums focus:border-brand focus:outline-none focus:ring-2 focus:ring-brand/20"
                  />
                </label>
              </div>
            </div>
          ))}
        </div>
      )}

      {formError && (
        <div
          role="alert"
          className="rounded-xl border border-status-danger/25 bg-status-danger-bg px-3.5 py-2.5 text-xs font-medium text-status-danger"
        >
          {formError}
        </div>
      )}

      <div className="flex items-center justify-end gap-2 pt-2 border-t border-border">
        <Button type="button" variant="secondary" size="md" onClick={onClose}>
          Hủy
        </Button>
        <Button type="submit" size="md" isLoading={patchAvailabilityMutation.isPending}>
          Lưu chỗ trống mới
        </Button>
      </div>
    </form>
  );
}
