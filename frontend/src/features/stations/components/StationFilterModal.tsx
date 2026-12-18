import { Search } from 'lucide-react';
import { useMemo, useState } from 'react';

import { useAuth } from '@/features/auth';
import { EMPTY_STATION_FILTERS } from '@/features/stations/api/stationQueryParams';
import {
  useAdministrativeAreas,
  useConnectorTypes,
  useOperators,
} from '@/features/stations/hooks/useReferenceData';
import type { StationFilterState } from '@/features/stations/types/station.types';
import { Button, ErrorBanner, Input, Modal, Skeleton, Switch } from '@/shared/components/ui';
import { ChargingCurrentType, StationServiceType } from '@/shared/constants/evEnums';
import { CURRENT_TYPE_LABELS, SERVICE_TYPE_LABELS } from '@/shared/constants/labels';
import { useToast } from '@/shared/hooks/toastContext';
import { cn } from '@/shared/lib/cn';

export interface StationFilterModalProps {
  isOpen: boolean;
  filters: StationFilterState;
  onApply: (next: StationFilterState) => void;
  onClose: () => void;
}

const POWER_PRESETS: ReadonlyArray<{ label: string; value: number | null }> = [
  { label: 'Bất kỳ', value: null },
  { label: '≥ 11 kW', value: 11 },
  { label: '≥ 30 kW', value: 30 },
  { label: '≥ 60 kW', value: 60 },
  { label: '≥ 120 kW', value: 120 },
];

const SERVICE_TYPE_OPTIONS: StationServiceType[] = [
  StationServiceType.CAR_CHARGING,
  StationServiceType.MOTORBIKE_CHARGING,
  StationServiceType.BATTERY_SWAP,
];

const CURRENT_TYPE_OPTIONS: ChargingCurrentType[] = [
  ChargingCurrentType.DC,
  ChargingCurrentType.AC,
];

export function StationFilterModal({
  isOpen,
  filters,
  onApply,
  onClose,
}: StationFilterModalProps) {
  if (!isOpen) {
    return null;
  }

  return <StationFilterModalContent filters={filters} onApply={onApply} onClose={onClose} />;
}

interface StationFilterModalContentProps {
  filters: StationFilterState;
  onApply: (next: StationFilterState) => void;
  onClose: () => void;
}

function StationFilterModalContent({
  filters,
  onApply,
  onClose,
}: StationFilterModalContentProps) {
  const { isAuthenticated, openAuthModal } = useAuth();
  const { pushToast } = useToast();
  const [draft, setDraft] = useState<StationFilterState>(filters);
  const [operatorSearch, setOperatorSearch] = useState('');

  const operatorsQuery = useOperators(true);
  const connectorTypesQuery = useConnectorTypes(true);
  const areasQuery = useAdministrativeAreas(true);

  const filteredOperators = useMemo(() => {
    const items = operatorsQuery.data ?? [];
    const normalized = operatorSearch.trim().toLowerCase();
    if (!normalized) {
      return items;
    }

    return items.filter((op) => op.name.toLowerCase().includes(normalized));
  }, [operatorSearch, operatorsQuery.data]);

  const toggleItem = <T,>(list: T[], item: T): T[] =>
    list.includes(item) ? list.filter((entry) => entry !== item) : [...list, item];

  const handleReset = () => {
    setDraft(EMPTY_STATION_FILTERS);
  };

  const handleApply = () => {
    onApply(draft);
    onClose();
  };

  return (
    <Modal
      isOpen
      onClose={onClose}
      title="Bộ lọc trạm sạc"
      description="Kết hợp các tiêu chí dịch vụ, đầu nối, nhà vận hành và công suất"
      size="lg"
      footer={
        <>
          <Button variant="secondary" size="md" onClick={handleReset}>
            Đặt lại
          </Button>
          <Button variant="primary" size="md" onClick={handleApply}>
            Áp dụng bộ lọc
          </Button>
        </>
      }
    >
      <div className="space-y-5">
        <section className="space-y-2">
          <h3 className="text-xs font-semibold uppercase tracking-wide text-ink-secondary">
            Loại dịch vụ
          </h3>
          <div className="flex flex-wrap gap-2">
            {SERVICE_TYPE_OPTIONS.map((serviceType) => {
              const isSelected = draft.serviceTypes.includes(serviceType);

              return (
                <FilterOptionPill
                  key={serviceType}
                  label={SERVICE_TYPE_LABELS[serviceType]}
                  isSelected={isSelected}
                  onClick={() =>
                    setDraft((prev) => ({
                      ...prev,
                      serviceTypes: toggleItem(prev.serviceTypes, serviceType),
                    }))
                  }
                />
              );
            })}
          </div>
        </section>

        <section className="space-y-2">
          <h3 className="text-xs font-semibold uppercase tracking-wide text-ink-secondary">
            Dòng điện & Công suất tối thiểu
          </h3>
          <div className="flex flex-wrap gap-2">
            {CURRENT_TYPE_OPTIONS.map((currentType) => {
              const isSelected = draft.currentTypes.includes(currentType);

              return (
                <FilterOptionPill
                  key={currentType}
                  label={CURRENT_TYPE_LABELS[currentType]}
                  isSelected={isSelected}
                  onClick={() =>
                    setDraft((prev) => ({
                      ...prev,
                      currentTypes: toggleItem(prev.currentTypes, currentType),
                    }))
                  }
                />
              );
            })}
          </div>

          <div className="flex flex-wrap gap-2 pt-1">
            {POWER_PRESETS.map((preset) => (
              <FilterOptionPill
                key={preset.label}
                label={preset.label}
                isSelected={draft.minPowerKw === preset.value}
                onClick={() => setDraft((prev) => ({ ...prev, minPowerKw: preset.value }))}
              />
            ))}
          </div>
        </section>

        <section className="space-y-2">
          <h3 className="text-xs font-semibold uppercase tracking-wide text-ink-secondary">
            Loại đầu nối sạc
          </h3>
          {connectorTypesQuery.isLoading ? (
            <div className="flex flex-wrap gap-2">
              <Skeleton className="h-9 w-24 rounded-full" />
              <Skeleton className="h-9 w-28 rounded-full" />
              <Skeleton className="h-9 w-20 rounded-full" />
            </div>
          ) : connectorTypesQuery.isError ? (
            <ErrorBanner
              error={connectorTypesQuery.error}
              onRetry={() => {
                void connectorTypesQuery.refetch();
              }}
            />
          ) : (
            <div className="flex flex-wrap gap-2">
              {(connectorTypesQuery.data ?? []).map((connector) => (
                <FilterOptionPill
                  key={connector.code}
                  label={connector.displayName}
                  isSelected={draft.connectorTypeCodes.includes(connector.code)}
                  onClick={() =>
                    setDraft((prev) => ({
                      ...prev,
                      connectorTypeCodes: toggleItem(prev.connectorTypeCodes, connector.code),
                    }))
                  }
                />
              ))}
            </div>
          )}
        </section>

        <section className="space-y-2.5">
          <h3 className="text-xs font-semibold uppercase tracking-wide text-ink-secondary">
            Nhà vận hành
          </h3>

          <Input
            value={operatorSearch}
            onChange={(event) => setOperatorSearch(event.target.value)}
            placeholder="Tìm nhanh nhà vận hành (VinFast, EBOOST, EVOne...)"
            aria-label="Lọc danh sách nhà vận hành"
            leftAddon={<Search className="h-4 w-4" aria-hidden="true" />}
          />

          {operatorsQuery.isLoading ? (
            <div className="flex flex-wrap gap-2">
              <Skeleton className="h-9 w-24 rounded-full" />
              <Skeleton className="h-9 w-28 rounded-full" />
              <Skeleton className="h-9 w-24 rounded-full" />
            </div>
          ) : operatorsQuery.isError ? (
            <ErrorBanner
              error={operatorsQuery.error}
              onRetry={() => {
                void operatorsQuery.refetch();
              }}
            />
          ) : (
            <div className="flex max-h-36 flex-wrap gap-2 overflow-y-auto pr-1">
              {filteredOperators.map((operator) => (
                <FilterOptionPill
                  key={operator.id}
                  label={operator.name}
                  isSelected={draft.operatorIds.includes(operator.id)}
                  onClick={() =>
                    setDraft((prev) => ({
                      ...prev,
                      operatorIds: toggleItem(prev.operatorIds, operator.id),
                    }))
                  }
                />
              ))}
            </div>
          )}
        </section>

        <section className="space-y-2">
          <h3 className="text-xs font-semibold uppercase tracking-wide text-ink-secondary">
            Quận / Huyện Hà Nội
          </h3>
          {areasQuery.isLoading ? (
            <div className="flex flex-wrap gap-2">
              <Skeleton className="h-9 w-24 rounded-full" />
              <Skeleton className="h-9 w-24 rounded-full" />
            </div>
          ) : areasQuery.isError ? (
            <ErrorBanner
              error={areasQuery.error}
              onRetry={() => {
                void areasQuery.refetch();
              }}
            />
          ) : (
            <div className="flex max-h-36 flex-wrap gap-2 overflow-y-auto pr-1">
              {(areasQuery.data ?? []).map((area) => (
                <FilterOptionPill
                  key={area.id}
                  label={area.name}
                  isSelected={draft.administrativeAreaIds.includes(area.id)}
                  onClick={() =>
                    setDraft((prev) => ({
                      ...prev,
                      administrativeAreaIds: toggleItem(prev.administrativeAreaIds, area.id),
                    }))
                  }
                />
              ))}
            </div>
          )}
        </section>

        <section className="space-y-3 rounded-2xl border border-border bg-canvas p-3.5">
          <Switch
            checked={draft.openNow}
            onChange={(checked) =>
              setDraft((prev) => ({
                ...prev,
                openNow: checked,
                includeUnknownOpeningHours: checked ? prev.includeUnknownOpeningHours : false,
              }))
            }
            label="Chỉ hiển thị trạm đang mở cửa"
            description="Lọc theo lịch hoạt động hiện tại theo múi giờ Việt Nam"
          />

          {draft.openNow && (
            <Switch
              checked={draft.includeUnknownOpeningHours}
              onChange={(checked) =>
                setDraft((prev) => ({ ...prev, includeUnknownOpeningHours: checked }))
              }
              label="Bao gồm trạm chưa rõ giờ hoạt động"
            />
          )}

          <Switch
            checked={draft.hasPrice}
            onChange={(checked) => setDraft((prev) => ({ ...prev, hasPrice: checked }))}
            label="Chỉ hiển thị trạm có bảng giá tham khảo"
          />

          <Switch
            checked={draft.bookableOnly}
            onChange={(checked) => setDraft((prev) => ({ ...prev, bookableOnly: checked }))}
            label="Chỉ hiển thị trạm hỗ trợ đặt chỗ"
            description="Lọc các trạm cho phép đặt giữ cổng sạc trực tuyến"
          />

          <Switch
            checked={isAuthenticated && draft.favoritesOnly}
            onChange={(checked) => {
              if (checked && !isAuthenticated) {
                pushToast({
                  title: 'Cần tài khoản để lọc trạm yêu thích',
                  description: 'Vui lòng đăng nhập để xem và lọc các trạm bạn đã lưu.',
                  tone: 'warn',
                });
                openAuthModal({
                  tab: 'login',
                  promptMessage: 'Đăng nhập để lọc danh sách trạm sạc yêu thích của bạn.',
                });

                return;
              }

              setDraft((prev) => ({ ...prev, favoritesOnly: checked }));
            }}
            label="Chỉ hiển thị trạm yêu thích"
            description="Lọc các trạm bạn đã đánh dấu ngôi sao trong tài khoản"
          />
        </section>
      </div>
    </Modal>
  );
}

interface FilterOptionPillProps {
  label: string;
  isSelected: boolean;
  onClick: () => void;
}

function FilterOptionPill({ label, isSelected, onClick }: FilterOptionPillProps) {
  return (
    <button
      type="button"
      onClick={onClick}
      aria-pressed={isSelected}
      className={cn(
        'inline-flex min-h-10 lg:min-h-9 items-center rounded-full border px-3 text-xs font-medium transition-colors cursor-pointer',
        'focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brand/30',
        isSelected
          ? 'border-brand bg-brand-soft text-brand font-semibold'
          : 'border-border bg-surface text-ink-secondary hover:bg-surface-subtle hover:text-ink-primary',
      )}
    >
      {label}
    </button>
  );
}
