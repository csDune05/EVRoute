import {
  ArrowUpRight,
  CalendarCheck2,
  Clock,
  Loader2,
  Navigation,
  RefreshCw,
  Star,
  X,
  Zap,
} from 'lucide-react';
import { useNavigate } from 'react-router-dom';

import { useFavoriteStations } from '@/features/auth';
import { StationPhoto } from '@/features/stations/components/StationPhoto';
import { getStationPinCategory } from '@/features/stations/components/stationPinStyle';
import {
  useStationAvailability,
  useStationDetail,
} from '@/features/stations/hooks/useStationDetail';
import type { StationMapPin } from '@/features/stations/types/station.types';
import { summarizeStationAvailability } from '@/features/stations/utils/stationDetailHelpers';
import { AvailabilityBadge } from '@/shared/components/domain';
import { Button, ErrorBanner, Skeleton } from '@/shared/components/ui';
import { OpeningStatus, StationStatus } from '@/shared/constants/evEnums';
import {
  OPENING_STATUS_LABELS,
  SERVICE_TYPE_LABELS,
  STATION_STATUS_LABELS,
} from '@/shared/constants/labels';
import { buildStationDetailPath } from '@/shared/constants/routes';
import { cn } from '@/shared/lib/cn';
import { formatPowerKw, formatPrice } from '@/shared/lib/formatters';
import { useMapState } from '@/shared/map';

export interface StationPreviewSheetProps {
  stationId: string;
  initialPin: StationMapPin | null;
  isRoutingMode?: boolean;
  onClose: () => void;
}

const STATUS_DOT_STYLES: Record<StationStatus, string> = {
  ACTIVE: 'bg-status-ok',
  MAINTENANCE: 'bg-status-warn',
  TEMPORARILY_CLOSED: 'bg-status-warn',
  INACTIVE: 'bg-status-danger',
  UNKNOWN: 'bg-status-unknown',
};

const OPENING_TEXT_STYLES: Record<OpeningStatus, string> = {
  OPEN: 'text-status-ok',
  CLOSED: 'text-status-danger',
  UNKNOWN: 'ev-empty-value',
};

export function StationPreviewSheet({
  stationId,
  initialPin,
  isRoutingMode = false,
  onClose,
}: StationPreviewSheetProps) {
  const navigate = useNavigate();
  const { startDirectionsToStation } = useMapState();
  const { isFavorite, isToggling, toggleFavorite } = useFavoriteStations();

  const detailQuery = useStationDetail(stationId, true);
  const availabilityQuery = useStationAvailability(stationId, true);

  const detail = detailQuery.data ?? null;
  const stationName = detail?.name ?? initialPin?.name ?? 'Đang tải trạm sạc...';
  const status: StationStatus = detail?.status ?? initialPin?.status ?? StationStatus.UNKNOWN;
  const isBookable = Boolean(detail?.bookable ?? initialPin?.bookable);
  const serviceTypes = detail?.serviceTypes ?? initialPin?.serviceTypes ?? [];
  const openingStatus: OpeningStatus =
    detail?.openingStatus ?? initialPin?.openingStatus ?? OpeningStatus.UNKNOWN;
  const maxPowerKw = detail ? detail.maximumPowerKw : (initialPin?.maximumPowerKw ?? null);
  const firstPrice = detail?.referencePrices[0] ?? null;
  const operatorLabel =
    detail && detail.operators.length > 0
      ? detail.operators.map((op) => op.name).join(', ')
      : null;

  const pinCategory = getStationPinCategory({
    id: stationId,
    name: stationName,
    location: detail?.location ?? initialPin?.location ?? { latitude: 21.0285, longitude: 105.8048 },
    status,
    serviceTypes,
    maximumPowerKw: maxPowerKw,
    openingStatus,
  });

  const serviceSummary =
    serviceTypes.length > 0
      ? serviceTypes.map((type) => SERVICE_TYPE_LABELS[type]).join(' · ')
      : 'Trạm EV';

  const availabilitySummary = summarizeStationAvailability(availabilityQuery.data);
  const saved = isFavorite(stationId);
  const toggling = isToggling(stationId);

  const stationLocation = detail?.location ?? initialPin?.location ?? null;

  const handleQuickRoute = () => {
    if (!stationLocation) {
      return;
    }

    startDirectionsToStation({
      latitude: stationLocation.latitude,
      longitude: stationLocation.longitude,
      label: stationName,
      stationId,
    });
  };

  return (
    <div
      role="region"
      aria-label={`Thông tin trạm ${stationName}`}
      className={cn(
        'absolute left-3 right-3 lg:right-auto lg:bottom-5 lg:w-[404px]',
        isRoutingMode
          ? 'bottom-3 z-40 lg:left-[460px]'
          : 'bottom-[74px] z-30 lg:left-4',
        'pb-[env(safe-area-inset-bottom)] lg:pb-0',
      )}
    >
      <div className="rounded-2xl border border-border/90 bg-surface/98 p-3 shadow-xl backdrop-blur-md space-y-2.5">
        <div className="flex items-start gap-2.5">
          <StationPhoto
            imageUrl={detail?.imageUrl}
            stationName={stationName}
            category={pinCategory}
            compact
            previewable
            className="h-[72px] w-[72px] shrink-0 rounded-xl"
          />

          <div className="min-w-0 flex-1 space-y-1">
            <div className="flex items-start justify-between gap-1.5">
              <h3 className="ev-title-card line-clamp-2 pr-1">{stationName}</h3>

              <div className="flex items-center gap-0.5 shrink-0 -mr-1 -mt-0.5">
                <button
                  type="button"
                  disabled={toggling}
                  onClick={() => void toggleFavorite(stationId, stationName)}
                  aria-label={saved ? 'Bỏ khỏi trạm yêu thích' : 'Lưu vào trạm yêu thích'}
                  aria-pressed={saved}
                  className={cn(
                    'inline-flex h-8 w-8 items-center justify-center rounded-lg transition-colors cursor-pointer disabled:opacity-60',
                    saved
                      ? 'bg-status-warn-bg text-status-warn'
                      : 'text-ink-muted hover:bg-surface-subtle hover:text-status-warn',
                  )}
                >
                  {toggling ? (
                    <Loader2 className="h-4 w-4 animate-spin" aria-hidden="true" />
                  ) : (
                    <Star className={cn('h-4 w-4', saved && 'fill-current')} aria-hidden="true" />
                  )}
                </button>

                <button
                  type="button"
                  onClick={onClose}
                  aria-label="Đóng thẻ thông tin trạm"
                  className="inline-flex h-8 w-8 items-center justify-center rounded-lg text-ink-muted hover:bg-surface-subtle hover:text-ink-primary cursor-pointer"
                >
                  <X className="h-4 w-4" aria-hidden="true" />
                </button>
              </div>
            </div>

            {detailQuery.isLoading && !detail ? (
              <Skeleton className="h-3.5 w-4/5" />
            ) : detail ? (
              <p className="ev-meta line-clamp-1">{detail.address}</p>
            ) : null}

            <div className="flex items-center gap-1.5 ev-caption truncate">
              <span
                className={cn('h-1.5 w-1.5 shrink-0 rounded-full', STATUS_DOT_STYLES[status])}
                aria-hidden="true"
              />
              <span className="font-medium text-ink-primary shrink-0">
                {STATION_STATUS_LABELS[status]}
              </span>
              <span className="text-border-strong" aria-hidden="true">
                •
              </span>
              <span className="truncate">
                {operatorLabel ? `${operatorLabel} · ${serviceSummary}` : serviceSummary}
              </span>
            </div>
          </div>
        </div>

        {detailQuery.isError && (
          <ErrorBanner
            error={detailQuery.error}
            onRetry={() => {
              void detailQuery.refetch();
            }}
          />
        )}

        <div className="flex items-center justify-between gap-2">
          <div className="flex flex-wrap items-center gap-1.5 min-w-0">
            {availabilityQuery.isLoading ? (
              <Skeleton className="h-5 w-40 rounded-full" />
            ) : (
              <AvailabilityBadge
                state={availabilitySummary.state}
                freshness={availabilitySummary.freshness}
                availableCount={availabilitySummary.availableCount}
                totalCount={availabilitySummary.totalCount}
                size="sm"
              />
            )}

            {isBookable && (
              <span className="inline-flex items-center gap-1 rounded-full border border-brand/30 bg-brand-soft px-2 py-0.5 text-[11px] font-semibold text-brand">
                <CalendarCheck2 className="h-3 w-3 shrink-0" aria-hidden="true" />
                <span>Hỗ trợ đặt chỗ</span>
              </span>
            )}
          </div>

          <button
            type="button"
            onClick={() => {
              void availabilityQuery.refetch();
            }}
            disabled={availabilityQuery.isFetching}
            aria-label="Làm mới trạng thái chỗ trống"
            className="inline-flex h-7 items-center gap-1 rounded-lg px-2 ev-caption text-ink-secondary hover:bg-surface-subtle hover:text-ink-primary cursor-pointer disabled:opacity-60"
          >
            <RefreshCw
              className={cn('h-3 w-3', availabilityQuery.isFetching && 'animate-spin')}
              aria-hidden="true"
            />
            <span>Làm mới</span>
          </button>
        </div>

        <div className="grid grid-cols-3 divide-x divide-border rounded-xl border border-border/80 bg-canvas px-2.5 py-1.5">
          <div className="pr-2 min-w-0">
            <p className="ev-caption">Giờ mở</p>
            <p
              className={cn(
                'mt-0.5 flex items-center gap-1 ev-metric truncate',
                OPENING_TEXT_STYLES[openingStatus],
              )}
            >
              <Clock className="h-3 w-3 shrink-0" aria-hidden="true" />
              <span className="truncate">
                {openingStatus === OpeningStatus.OPEN
                  ? 'Đang mở'
                  : openingStatus === OpeningStatus.CLOSED
                    ? 'Đã đóng'
                    : OPENING_STATUS_LABELS[openingStatus]}
              </span>
            </p>
          </div>

          <div className="px-2 min-w-0">
            <p className="ev-caption">Công suất</p>
            <p
              className={cn(
                'mt-0.5 flex items-center gap-1 ev-metric truncate',
                maxPowerKw === null && 'ev-empty-value',
              )}
            >
              <Zap
                className={cn(
                  'h-3 w-3 shrink-0',
                  maxPowerKw !== null ? 'text-brand' : 'text-ink-muted',
                )}
                aria-hidden="true"
              />
              <span className="truncate">
                {maxPowerKw !== null ? formatPowerKw(maxPowerKw) : 'Chưa rõ'}
              </span>
            </p>
          </div>

          <div className="pl-2 min-w-0">
            <p className="ev-caption">Giá tham khảo</p>
            <p className={cn('mt-0.5 ev-metric truncate', !firstPrice && 'ev-empty-value')}>
              {firstPrice
                ? formatPrice(
                    firstPrice.money.amount,
                    firstPrice.priceType,
                    firstPrice.money.currency,
                  )
                : 'Chưa có giá'}
            </p>
          </div>
        </div>

        <div className="grid grid-cols-2 gap-2">
          <Button
            variant="route"
            size="sm"
            fullWidth
            leftIcon={<Navigation className="h-3.5 w-3.5" />}
            onClick={handleQuickRoute}
          >
            Chỉ đường
          </Button>

          <Button
            variant="secondary"
            size="sm"
            fullWidth
            rightIcon={<ArrowUpRight className="h-3.5 w-3.5" />}
            onClick={() => navigate(buildStationDetailPath(stationId))}
          >
            Xem chi tiết
          </Button>
        </div>
      </div>
    </div>
  );
}
