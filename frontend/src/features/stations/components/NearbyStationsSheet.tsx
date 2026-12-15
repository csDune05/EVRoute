import { Compass, MapPin, Navigation, X } from 'lucide-react';
import { useState } from 'react';

import { filterStateToQueryParams } from '@/features/stations/api/stationQueryParams';
import { useNearbyStations } from '@/features/stations/hooks/useNearbyStations';
import type {
  NearbyStationSummary,
  StationFilterState,
} from '@/features/stations/types/station.types';
import {
  OpeningStatusBadge,
  PowerBadge,
  PriceDisplay,
  ServiceTypeChips,
} from '@/shared/components/domain';
import {
  BottomSheet,
  Button,
  EmptyState,
  ErrorBanner,
  Pagination,
  Skeleton,
} from '@/shared/components/ui';
import type { BottomSheetStage } from '@/shared/components/ui';
import {
  DEFAULT_NEARBY_RADIUS_METERS,
  HANOI_STATION_FOCUS_ZOOM,
} from '@/shared/constants/hanoiMap';
import { cn } from '@/shared/lib/cn';
import { formatDistance } from '@/shared/lib/formatters';
import { useMapState } from '@/shared/map';

const RADIUS_OPTIONS = [2_000, 5_000, 10_000, 20_000] as const;

export interface NearbyStationsSheetProps {
  isOpen: boolean;
  filters: StationFilterState;
  onResetFilters: () => void;
  onClose: () => void;
}

export function NearbyStationsSheet({
  isOpen,
  filters,
  onResetFilters,
  onClose,
}: NearbyStationsSheetProps) {
  if (!isOpen) {
    return null;
  }

  return (
    <NearbyStationsSheetBody
      filters={filters}
      onResetFilters={onResetFilters}
      onClose={onClose}
    />
  );
}

interface NearbyStationsSheetBodyProps {
  filters: StationFilterState;
  onResetFilters: () => void;
  onClose: () => void;
}

function NearbyStationsSheetBody({
  filters,
  onResetFilters,
  onClose,
}: NearbyStationsSheetBodyProps) {
  const {
    userLocation,
    getViewportCenter,
    selectedStationId,
    setSelectedStationId,
    flyToPoint,
  } = useMapState();

  const [stage, setStage] = useState<BottomSheetStage>('half');
  const [radiusMeters, setRadiusMeters] = useState<number>(DEFAULT_NEARBY_RADIUS_METERS);
  const [fallbackOrigin] = useState(() => getViewportCenter());

  const filterKey = JSON.stringify(filters);
  const [pageState, setPageState] = useState<{ key: string; value: number }>({
    key: filterKey,
    value: 0,
  });

  const page = pageState.key === filterKey ? pageState.value : 0;
  const setPage = (nextPage: number) => setPageState({ key: filterKey, value: nextPage });

  const originPoint = userLocation ?? fallbackOrigin;

  const nearbyQuery = useNearbyStations(
    {
      ...filterStateToQueryParams(filters),
      latitude: originPoint.latitude,
      longitude: originPoint.longitude,
      radiusMeters,
      page,
      size: 15,
    },
    true,
  );

  const handleChangeRadius = (nextRadius: number) => {
    setRadiusMeters(nextRadius);
    setPage(0);
  };

  const handleSelectStation = (station: NearbyStationSummary) => {
    setSelectedStationId(station.id);
    flyToPoint(station.location, HANOI_STATION_FOCUS_ZOOM);
    setStage('peek');
  };

  const totalElements = nearbyQuery.data?.page.totalElements ?? 0;

  return (
    <BottomSheet
      stage={stage}
      onStageChange={setStage}
      className="lg:top-36"
      header={
        <div className="space-y-2.5">
          <div className="flex items-start justify-between gap-2">
            <div className="min-w-0">
              <h2 className="text-sm font-semibold text-ink-primary flex items-center gap-1.5">
                <Compass className="h-4 w-4 text-brand shrink-0" aria-hidden="true" />
                <span>
                  {userLocation ? 'Trạm sạc gần vị trí của bạn' : 'Trạm sạc quanh tâm bản đồ'}
                </span>
              </h2>
              <p className="mt-0.5 text-xs text-ink-muted tabular-nums">
                {nearbyQuery.isLoading
                  ? 'Đang tìm trạm trong bán kính...'
                  : `${totalElements.toLocaleString('vi-VN')} trạm trong bán kính ${formatDistance(radiusMeters)}`}
              </p>
            </div>

            <button
              type="button"
              onClick={onClose}
              aria-label="Đóng danh sách trạm gần đây"
              className="inline-flex h-10 w-10 shrink-0 items-center justify-center rounded-xl text-ink-muted hover:bg-surface-subtle hover:text-ink-primary cursor-pointer"
            >
              <X className="h-5 w-5" aria-hidden="true" />
            </button>
          </div>

          <div className="flex items-center gap-1.5 overflow-x-auto no-scrollbar">
            {RADIUS_OPTIONS.map((option) => (
              <button
                key={option}
                type="button"
                onClick={() => handleChangeRadius(option)}
                className={cn(
                  'inline-flex min-h-9 shrink-0 items-center rounded-full border px-3 text-xs font-semibold tabular-nums transition-colors cursor-pointer',
                  radiusMeters === option
                    ? 'border-brand bg-brand-soft text-brand'
                    : 'border-border bg-canvas text-ink-secondary hover:bg-surface-subtle',
                )}
              >
                {formatDistance(option)}
              </button>
            ))}
          </div>
        </div>
      }
    >
      {nearbyQuery.isLoading ? (
        <div className="space-y-3">
          <Skeleton className="h-28 w-full rounded-xl" />
          <Skeleton className="h-28 w-full rounded-xl" />
          <Skeleton className="h-28 w-full rounded-xl" />
        </div>
      ) : nearbyQuery.isError ? (
        <ErrorBanner
          error={nearbyQuery.error}
          onRetry={() => {
            void nearbyQuery.refetch();
          }}
        />
      ) : !nearbyQuery.data || nearbyQuery.data.items.length === 0 ? (
        <EmptyState
          icon={<MapPin className="h-6 w-6 text-ink-muted" aria-hidden="true" />}
          title="Chưa có trạm phù hợp trong bán kính này"
          description="Thử mở rộng bán kính tìm kiếm hoặc bỏ bớt bộ lọc hiện tại."
          action={
            <div className="flex flex-wrap justify-center gap-2">
              {radiusMeters < 20_000 && (
                <Button size="sm" onClick={() => handleChangeRadius(20_000)}>
                  Mở rộng 20 km
                </Button>
              )}
              <Button variant="secondary" size="sm" onClick={onResetFilters}>
                Đặt lại bộ lọc
              </Button>
            </div>
          }
        />
      ) : (
        <div className="space-y-2.5">
          {nearbyQuery.data.items.map((station) => {
            const firstPrice = station.referencePrices[0] ?? null;
            const isSelected = station.id === selectedStationId;

            return (
              <button
                key={station.id}
                type="button"
                onClick={() => handleSelectStation(station)}
                className={cn(
                  'w-full rounded-xl border p-3 text-left transition-colors cursor-pointer space-y-2',
                  isSelected
                    ? 'border-brand bg-brand-soft/40 shadow-xs'
                    : 'border-border bg-surface hover:bg-surface-subtle/60',
                )}
              >
                <div className="flex items-start justify-between gap-2">
                  <div className="min-w-0 flex-1">
                    <p className="text-sm font-semibold text-ink-primary line-clamp-1">
                      {station.name}
                    </p>
                    <p className="mt-0.5 text-xs text-ink-secondary line-clamp-1">
                      {station.address}
                    </p>
                  </div>

                  <span className="inline-flex shrink-0 items-center gap-1 rounded-full bg-route-soft px-2 py-0.5 text-xs font-semibold tabular-nums text-route">
                    <Navigation className="h-3 w-3" aria-hidden="true" />
                    {formatDistance(station.distanceMeters)}
                  </span>
                </div>

                <ServiceTypeChips serviceTypes={station.serviceTypes} />

                <div className="flex flex-wrap items-center justify-between gap-2 pt-1 border-t border-border/70">
                  <div className="flex flex-wrap items-center gap-1.5">
                    <OpeningStatusBadge status={station.openingStatus} />
                    <PowerBadge powerKw={station.maximumPowerKw} />
                  </div>

                  <PriceDisplay
                    amount={firstPrice?.money.amount ?? null}
                    priceType={firstPrice?.priceType ?? null}
                    currency={firstPrice?.money.currency ?? null}
                  />
                </div>
              </button>
            );
          })}

          {nearbyQuery.data.page.totalPages > 1 && (
            <div className="pt-2">
              <Pagination
                page={nearbyQuery.data.page.page + 1}
                totalPages={nearbyQuery.data.page.totalPages}
                totalElements={nearbyQuery.data.page.totalElements}
                onPageChange={(nextOneBasedPage) => setPage(Math.max(0, nextOneBasedPage - 1))}
              />
            </div>
          )}
        </div>
      )}
    </BottomSheet>
  );
}
