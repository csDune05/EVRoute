import { BatteryCharging, Clock, PlugZap, Tag, Zap } from 'lucide-react';

import type {
  ChargingAvailabilityItem,
  StationService,
  SwapAvailabilityItem,
} from '@/features/stations/types/station.types';
import { formatPriceTimeWindow } from '@/features/stations/utils/stationDetailHelpers';
import {
  AvailabilityBadge,
  PowerBadge,
  PriceDisplay,
  ServiceTypeChips,
} from '@/shared/components/domain';
import { Badge, Card } from '@/shared/components/ui';
import type { BadgeTone } from '@/shared/components/ui';
import type { ServiceStatus } from '@/shared/constants/evEnums';
import { CURRENT_TYPE_LABELS, SERVICE_STATUS_LABELS } from '@/shared/constants/labels';
import { formatDateTime, formatEnergyKwh } from '@/shared/lib/formatters';

export interface StationServicesSectionProps {
  services: StationService[];
  chargingAvailabilityMap: ReadonlyMap<string, ChargingAvailabilityItem>;
  swapAvailabilityMap: ReadonlyMap<string, SwapAvailabilityItem>;
}

const SERVICE_STATUS_TONE: Record<ServiceStatus, BadgeTone> = {
  OPERATIONAL: 'ok',
  DEGRADED: 'warn',
  MAINTENANCE: 'warn',
  OUT_OF_SERVICE: 'danger',
  UNKNOWN: 'unknown',
};

function formatCountRatio(
  part: number | null | undefined,
  total: number | null | undefined,
): string {
  if (part !== null && part !== undefined && total !== null && total !== undefined) {
    return `${part}/${total}`;
  }

  if (total !== null && total !== undefined) {
    return `${total}`;
  }

  if (part !== null && part !== undefined) {
    return `${part}`;
  }

  return 'Chưa rõ';
}

export function StationServicesSection({
  services,
  chargingAvailabilityMap,
  swapAvailabilityMap,
}: StationServicesSectionProps) {
  if (services.length === 0) {
    return (
      <Card>
        <p className="text-sm text-ink-secondary">
          Trạm chưa có thông tin chi tiết về dịch vụ sạc hoặc tủ đổi pin.
        </p>
      </Card>
    );
  }

  return (
    <div className="space-y-4">
      {services.map((service) => (
        <Card key={service.id} className="space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-2 border-b border-border pb-3">
            <div className="space-y-1">
              <div className="flex flex-wrap items-center gap-2">
                <h2 className="ev-title-section">{service.operator.name}</h2>
                <ServiceTypeChips serviceTypes={[service.serviceType]} />
              </div>
            </div>

            <Badge tone={SERVICE_STATUS_TONE[service.status]} size="sm" dot>
              {SERVICE_STATUS_LABELS[service.status]}
            </Badge>
          </div>

          {service.chargingCapabilities.length > 0 && (
            <div className="space-y-2.5">
              <h3 className="flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wide text-ink-secondary">
                <PlugZap className="h-3.5 w-3.5 text-brand" aria-hidden="true" />
                <span>Cấu hình cổng sạc ({service.chargingCapabilities.length})</span>
              </h3>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
                {service.chargingCapabilities.map((cap) => {
                  const live = chargingAvailabilityMap.get(cap.id);
                  const state = live?.state ?? cap.availabilityState;
                  const freshness = live?.freshness ?? cap.availabilityFreshness;
                  const availablePorts = live ? live.availablePortCount : cap.availablePortCount;
                  const operationalPorts = live
                    ? live.operationalPortCount
                    : cap.operationalPortCount;
                  const observedAt = live ? live.observedAt : cap.availabilityObservedAt;

                  return (
                    <div
                      key={cap.id}
                      className="rounded-xl border border-border bg-canvas p-3 space-y-2.5"
                    >
                      <div className="flex items-start justify-between gap-2">
                        <div className="min-w-0">
                          <p className="ev-title-card truncate">
                            {cap.connectorType?.displayName ?? 'Chưa rõ đầu nối'}
                          </p>
                          <div className="mt-0.5 flex flex-wrap items-center gap-1.5 ev-caption">
                            {cap.connectorType?.code && (
                              <span className="ev-code text-ink-secondary">
                                {cap.connectorType.code}
                              </span>
                            )}
                            <span>•</span>
                            <span>{CURRENT_TYPE_LABELS[cap.currentType]}</span>
                          </div>
                        </div>

                        <PowerBadge powerKw={cap.maxPowerKw} currentType={cap.currentType} />
                      </div>

                      <div className="flex flex-wrap items-center justify-between gap-2">
                        <AvailabilityBadge
                          state={state}
                          freshness={freshness}
                          availableCount={availablePorts}
                          totalCount={operationalPorts}
                          size="sm"
                        />

                        <span className="text-xs text-ink-secondary tabular-nums">
                          Cổng hoạt động:{' '}
                          <strong className="text-ink-primary">
                            {formatCountRatio(operationalPorts, cap.totalPortCount)}
                          </strong>
                        </span>
                      </div>

                      <div className="flex flex-wrap items-center justify-between gap-1 text-[11px] text-ink-muted border-t border-border/70 pt-2">
                        {cap.totalChargerCount !== null ? (
                          <span className="tabular-nums">
                            Số trụ: {formatCountRatio(cap.operationalChargerCount, cap.totalChargerCount)}
                          </span>
                        ) : (
                          <span>Số trụ: Chưa rõ</span>
                        )}

                        {observedAt && (
                          <span className="tabular-nums">Quan sát: {formatDateTime(observedAt)}</span>
                        )}
                      </div>
                    </div>
                  );
                })}
              </div>
            </div>
          )}

          {service.swapCapabilities.length > 0 && (
            <div className="space-y-2.5">
              <h3 className="flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wide text-ink-secondary">
                <BatteryCharging className="h-3.5 w-3.5 text-status-warn" aria-hidden="true" />
                <span>Tủ đổi pin ({service.swapCapabilities.length})</span>
              </h3>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
                {service.swapCapabilities.map((swap) => {
                  const live = swapAvailabilityMap.get(swap.id);
                  const state = live?.state ?? swap.availabilityState;
                  const freshness = live?.freshness ?? swap.availabilityFreshness;
                  const readyBatteries = live ? live.readyBatteryCount : swap.readyBatteryCount;
                  const operationalSlots = live
                    ? live.operationalSlotCount
                    : swap.operationalSlotCount;
                  const observedAt = live ? live.observedAt : swap.availabilityObservedAt;

                  return (
                    <div
                      key={swap.id}
                      className="rounded-xl border border-border bg-canvas p-3 space-y-2.5"
                    >
                      <div className="flex items-start justify-between gap-2">
                        <div className="min-w-0">
                          <p className="text-sm font-semibold text-ink-primary truncate">
                            {swap.compatibleBatteryType ?? 'Pin tương thích tiêu chuẩn'}
                          </p>
                          <p className="mt-0.5 text-xs text-ink-muted tabular-nums">
                            Dung lượng pin:{' '}
                            {swap.batteryCapacityKwh !== null
                              ? formatEnergyKwh(swap.batteryCapacityKwh)
                              : 'Chưa rõ'}
                          </p>
                        </div>

                        <span className="inline-flex items-center gap-1 rounded-full bg-status-warn-bg px-2 py-0.5 text-xs font-semibold tabular-nums text-status-warn">
                          <Zap className="h-3 w-3" aria-hidden="true" />
                          {formatCountRatio(operationalSlots, swap.totalSlotCount)} khay
                        </span>
                      </div>

                      <AvailabilityBadge
                        state={state}
                        freshness={freshness}
                        availableCount={readyBatteries}
                        totalCount={operationalSlots}
                        size="sm"
                      />

                      <div className="flex flex-wrap items-center justify-between gap-1 text-[11px] text-ink-muted border-t border-border/70 pt-2">
                        <span className="tabular-nums">
                          Số tủ: {formatCountRatio(swap.operationalCabinetCount, swap.totalCabinetCount)}
                        </span>
                        {observedAt && (
                          <span className="tabular-nums">Quan sát: {formatDateTime(observedAt)}</span>
                        )}
                      </div>
                    </div>
                  );
                })}
              </div>
            </div>
          )}

          <div className="space-y-2 border-t border-border pt-3">
            <h3 className="flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wide text-ink-secondary">
              <Tag className="h-3.5 w-3.5 text-route" aria-hidden="true" />
              <span>Bảng giá tham khảo</span>
            </h3>

            {service.prices.length === 0 ? (
              <p className="text-xs italic text-ink-muted">
                Chưa cập nhật bảng giá tham khảo cho dịch vụ này.
              </p>
            ) : (
              <div className="space-y-2">
                {service.prices.map((price) => (
                  <div
                    key={price.id}
                    className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-border/80 bg-canvas px-3 py-2"
                  >
                    <div className="min-w-0">
                      <p className="flex items-center gap-1.5 text-xs font-medium text-ink-primary">
                        <Clock className="h-3.5 w-3.5 text-ink-muted shrink-0" aria-hidden="true" />
                        <span>{formatPriceTimeWindow(price)}</span>
                      </p>
                      {price.description && (
                        <p className="mt-0.5 text-xs text-ink-muted">{price.description}</p>
                      )}
                    </div>

                    <PriceDisplay
                      amount={price.money.amount}
                      priceType={price.priceType}
                      currency={price.money.currency}
                      className="text-sm"
                    />
                  </div>
                ))}

                <p className="text-[11px] text-ink-muted">
                  Giá chỉ mang tính tham khảo và có thể thay đổi theo chính sách thực tế của nhà vận
                  hành.
                </p>
              </div>
            )}
          </div>
        </Card>
      ))}
    </div>
  );
}
