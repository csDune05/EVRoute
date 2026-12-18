import {
  ArrowLeft,
  Building2,
  CalendarCheck2,
  Globe,
  Loader2,
  Map,
  MapPin,
  Navigation,
  Phone,
  RefreshCw,
  Star,
} from 'lucide-react';
import { useMemo } from 'react';
import { useNavigate, useParams } from 'react-router-dom';

import { useFavoriteStations } from '@/features/auth';
import {
  getStationPinCategory,
  indexChargingAvailability,
  indexSwapAvailability,
  OpeningHoursCard,
  StationPhoto,
  StationServicesSection,
  summarizeStationAvailability,
  useStationAvailability,
  useStationDetail,
} from '@/features/stations';
import {
  AvailabilityBadge,
  OpeningStatusBadge,
  PowerBadge,
  PriceDisplay,
  ServiceTypeChips,
  StationStatusBadge,
} from '@/shared/components/domain';
import { PageHeader } from '@/shared/components/layout';
import { Button, Card, EmptyState, ErrorBanner, Skeleton } from '@/shared/components/ui';
import { HANOI_STATION_FOCUS_ZOOM } from '@/shared/constants/hanoiMap';
import { ROUTE_PATHS } from '@/shared/constants/routes';
import { useToast } from '@/shared/hooks/toastContext';
import { cn } from '@/shared/lib/cn';
import { formatDateTime } from '@/shared/lib/formatters';
import { formatCoords } from '@/shared/lib/geo';
import { useMapState } from '@/shared/map';

export function StationDetailPage() {
  const { stationId } = useParams<{ stationId: string }>();
  const navigate = useNavigate();
  const { pushToast } = useToast();
  const {
    isRoutingMode,
    routingTab,
    setSelectedStationId,
    setIsNearbySheetOpen,
    exitRoutingMode,
    flyToPoint,
    startDirectionsToStation,
  } = useMapState();
  const { isFavorite, isToggling, toggleFavorite } = useFavoriteStations();

  const detailQuery = useStationDetail(stationId, Boolean(stationId));
  const availabilityQuery = useStationAvailability(stationId, Boolean(stationId));

  const detail = detailQuery.data ?? null;
  const availability = availabilityQuery.data ?? null;

  const availabilitySummary = useMemo(
    () => summarizeStationAvailability(availability),
    [availability],
  );
  const chargingAvailabilityMap = useMemo(
    () => indexChargingAvailability(availability),
    [availability],
  );
  const swapAvailabilityMap = useMemo(() => indexSwapAvailability(availability), [availability]);

  const saved = stationId ? isFavorite(stationId) : false;
  const toggling = stationId ? isToggling(stationId) : false;

  const handleViewOnMap = () => {
    if (!detail) {
      return;
    }

    exitRoutingMode();
    setIsNearbySheetOpen(false);
    setSelectedStationId(detail.id);
    navigate(ROUTE_PATHS.EXPLORE);
    if (detail.location) {
      const isMobileViewport = typeof window !== 'undefined' && window.innerWidth < 1024;
      window.setTimeout(() => {
        flyToPoint(detail.location!, {
          zoom: HANOI_STATION_FOCUS_ZOOM,
          offsetY: isMobileViewport ? 95 : 0,
        });
      }, 120);
    }
  };

  const handleQuickRoute = () => {
    if (!detail || !detail.location) {
      return;
    }

    startDirectionsToStation({
      latitude: detail.location.latitude,
      longitude: detail.location.longitude,
      label: detail.name,
      stationId: detail.id,
    });
    navigate(ROUTE_PATHS.EXPLORE);
  };

  const handleRefreshAvailability = async () => {
    const result = await availabilityQuery.refetch();
    if (!result.isError) {
      pushToast({
        title: 'Đã làm mới trạng thái khả dụng',
        description: 'Số liệu quan sát gần nhất từ trạm đã được cập nhật.',
        tone: 'ok',
      });
    }
  };

  if (!stationId) {
    return (
      <div className="p-4 lg:p-6 max-w-4xl mx-auto">
        <EmptyState
          icon={<MapPin className="h-6 w-6 text-ink-muted" aria-hidden="true" />}
          title="Không xác định được mã trạm sạc"
          action={
            <Button size="sm" onClick={() => navigate(ROUTE_PATHS.EXPLORE)}>
              Quay lại bản đồ
            </Button>
          }
        />
      </div>
    );
  }

  return (
    <div className="flex flex-col min-h-full">
      <PageHeader
        title={detail?.name ?? 'Chi tiết trạm sạc'}
        subtitle={detail?.address ?? 'Đang tải thông tin hạ tầng sạc...'}
        actions={
          <Button
            variant="secondary"
            size="sm"
            onClick={() => navigate(ROUTE_PATHS.EXPLORE)}
            leftIcon={<ArrowLeft className="h-4 w-4" />}
          >
            {isRoutingMode && routingTab === 'best-station'
              ? 'Quay lại danh sách tối ưu'
              : isRoutingMode && routingTab === 'trip-planner'
                ? 'Quay lại kế hoạch hành trình'
                : 'Quay lại bản đồ'}
          </Button>
        }
      />

      <div className="mx-auto w-full max-w-6xl p-4 lg:p-6 space-y-5">
        {detailQuery.isLoading ? (
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
            <div className="lg:col-span-8 space-y-4">
              <Skeleton className="h-64 w-full rounded-2xl" />
              <Skeleton className="h-48 w-full rounded-2xl" />
            </div>
            <div className="lg:col-span-4 space-y-4">
              <Skeleton className="h-72 w-full rounded-2xl" />
            </div>
          </div>
        ) : detailQuery.isError ? (
          <ErrorBanner
            error={detailQuery.error}
            onRetry={() => {
              void detailQuery.refetch();
            }}
          />
        ) : !detail ? (
          <EmptyState
            icon={<MapPin className="h-6 w-6 text-ink-muted" aria-hidden="true" />}
            title="Không tìm thấy trạm sạc"
            description="Trạm có thể đã thay đổi mã định danh hoặc không còn khả dụng."
            action={
              <Button size="sm" onClick={() => navigate(ROUTE_PATHS.EXPLORE)}>
                Quay lại bản đồ
              </Button>
            }
          />
        ) : (
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
            <div className="lg:col-span-8 space-y-5">
              <Card padding="none" className="overflow-hidden">
                <div className="relative">
                  <StationPhoto
                    imageUrl={detail.imageUrl}
                    stationName={detail.name}
                    category={getStationPinCategory({
                      id: detail.id,
                      name: detail.name,
                      location: detail.location ?? { latitude: 21.0285, longitude: 105.8048 },
                      status: detail.status,
                      serviceTypes: detail.serviceTypes,
                      maximumPowerKw: detail.maximumPowerKw,
                      openingStatus: detail.openingStatus,
                    })}
                    operatorLabel={
                      detail.operators.length > 0
                        ? detail.operators.map((op) => op.name).join(', ')
                        : null
                    }
                    previewable
                    className="h-48 sm:h-60 w-full"
                  />

                  <div className="absolute top-3 left-3 flex flex-wrap items-center gap-1.5">
                    <StationStatusBadge status={detail.status} size="md" className="shadow-xs" />
                    <OpeningStatusBadge status={detail.openingStatus} className="shadow-xs" />
                    {detail.bookable && (
                      <span className="inline-flex items-center gap-1 rounded-full border border-brand/30 bg-surface/95 px-2.5 py-1 text-xs font-semibold text-brand shadow-xs backdrop-blur-sm">
                        <CalendarCheck2 className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
                        <span>Hỗ trợ đặt chỗ</span>
                      </span>
                    )}
                  </div>
                </div>

                <div className="p-4 sm:p-5 space-y-4">
                  <div className="flex flex-col sm:flex-row sm:items-start sm:justify-between gap-3">
                    <div className="space-y-1.5 min-w-0">
                      <h2 className="ev-title-section leading-snug">{detail.name}</h2>
                      <p className="flex items-start gap-1.5 ev-body">
                        <MapPin
                          className="mt-0.5 h-4 w-4 shrink-0 text-ink-muted"
                          aria-hidden="true"
                        />
                        <span>{detail.address}</span>
                      </p>
                    </div>

                    <button
                      type="button"
                      disabled={toggling}
                      onClick={() => void toggleFavorite(detail.id, detail.name)}
                      aria-label={saved ? 'Bỏ khỏi trạm yêu thích' : 'Lưu vào trạm yêu thích'}
                      aria-pressed={saved}
                      className={cn(
                        'inline-flex min-h-11 shrink-0 items-center justify-center gap-2 rounded-xl border px-3.5 text-sm font-semibold transition-colors cursor-pointer disabled:opacity-60',
                        saved
                          ? 'border-status-warn/40 bg-status-warn-bg text-status-warn'
                          : 'border-border-strong bg-surface text-ink-primary hover:bg-surface-subtle',
                      )}
                    >
                      {toggling ? (
                        <Loader2 className="h-4 w-4 animate-spin" aria-hidden="true" />
                      ) : (
                        <Star
                          className={cn('h-4 w-4', saved && 'fill-current')}
                          aria-hidden="true"
                        />
                      )}
                      <span>{saved ? 'Đã lưu yêu thích' : 'Lưu yêu thích'}</span>
                    </button>
                  </div>

                  <div className="flex flex-wrap items-center gap-2">
                    <ServiceTypeChips serviceTypes={detail.serviceTypes} />
                    <PowerBadge powerKw={detail.maximumPowerKw} />
                    {detail.referencePrices[0] && (
                      <span className="inline-flex items-center rounded-full border border-border bg-canvas px-2.5 py-0.5 text-xs">
                        <PriceDisplay
                          amount={detail.referencePrices[0].money.amount}
                          priceType={detail.referencePrices[0].priceType}
                          currency={detail.referencePrices[0].money.currency}
                        />
                      </span>
                    )}
                  </div>

                  <div className="flex flex-wrap items-center justify-between gap-2.5 rounded-xl border border-border bg-canvas p-3">
                    <div className="space-y-1">
                      <p className="text-[11px] font-medium text-ink-muted">
                        Trạng thái khả dụng trực tiếp
                      </p>
                      {availabilityQuery.isLoading ? (
                        <Skeleton className="h-6 w-44 rounded-full" />
                      ) : availabilityQuery.isError ? (
                        <p className="text-xs text-status-danger">
                          Không thể tải trạng thái khả dụng lúc này.
                        </p>
                      ) : (
                        <div className="flex flex-wrap items-center gap-2">
                          <AvailabilityBadge
                            state={availabilitySummary.state}
                            freshness={availabilitySummary.freshness}
                            availableCount={availabilitySummary.availableCount}
                            totalCount={availabilitySummary.totalCount}
                            size="md"
                          />
                          {availabilitySummary.latestObservedAt && (
                            <span className="text-xs text-ink-muted tabular-nums">
                              Quan sát lúc {formatDateTime(availabilitySummary.latestObservedAt)}
                            </span>
                          )}
                        </div>
                      )}
                    </div>

                    <Button
                      variant="secondary"
                      size="sm"
                      isLoading={availabilityQuery.isFetching}
                      leftIcon={<RefreshCw className="h-3.5 w-3.5" />}
                      onClick={() => void handleRefreshAvailability()}
                    >
                      Làm mới
                    </Button>
                  </div>

                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
                    <Button
                      variant="route"
                      size="md"
                      fullWidth
                      leftIcon={<Navigation className="h-4 w-4" />}
                      onClick={handleQuickRoute}
                    >
                      Chỉ đường tới trạm
                    </Button>

                    <Button
                      variant="secondary"
                      size="md"
                      fullWidth
                      leftIcon={<Map className="h-4 w-4" />}
                      onClick={handleViewOnMap}
                    >
                      Xem trên bản đồ
                    </Button>
                  </div>
                </div>
              </Card>

              <StationServicesSection
                services={detail.services}
                chargingAvailabilityMap={chargingAvailabilityMap}
                swapAvailabilityMap={swapAvailabilityMap}
              />
            </div>

            <div className="lg:col-span-4 space-y-5">
              <OpeningHoursCard
                openingStatus={detail.openingStatus}
                openingHoursKnown={detail.openingHoursKnown}
                openingHours={detail.openingHours}
              />

              <Card className="space-y-3">
                <h2 className="text-sm font-semibold text-ink-primary">Thông tin chung</h2>

                <dl className="space-y-2.5 text-xs">
                  <div className="flex items-start justify-between gap-3">
                    <dt className="flex items-center gap-1.5 text-ink-muted shrink-0">
                      <Building2 className="h-3.5 w-3.5" aria-hidden="true" />
                      <span>Nhà vận hành</span>
                    </dt>
                    <dd className="text-right font-medium text-ink-primary">
                      {detail.operators.length > 0
                        ? detail.operators.map((op) => op.name).join(', ')
                        : 'Chưa rõ'}
                    </dd>
                  </div>

                  <div className="flex items-start justify-between gap-3">
                    <dt className="flex items-center gap-1.5 text-ink-muted shrink-0">
                      <MapPin className="h-3.5 w-3.5" aria-hidden="true" />
                      <span>Khu vực</span>
                    </dt>
                    <dd className="text-right font-medium text-ink-primary">
                      {detail.administrativeArea
                        ? `${detail.administrativeArea.name}, ${detail.administrativeArea.cityName}`
                        : 'Hà Nội'}
                    </dd>
                  </div>

                  <div className="flex items-start justify-between gap-3">
                    <dt className="flex items-center gap-1.5 text-ink-muted shrink-0">
                      <Phone className="h-3.5 w-3.5" aria-hidden="true" />
                      <span>Liên hệ</span>
                    </dt>
                    <dd className="text-right font-medium text-ink-primary tabular-nums">
                      {detail.phoneNumber ? (
                        <a
                          href={`tel:${detail.phoneNumber}`}
                          className="text-route hover:underline"
                        >
                          {detail.phoneNumber}
                        </a>
                      ) : (
                        <span className="text-ink-muted font-normal">Chưa cập nhật</span>
                      )}
                    </dd>
                  </div>

                  <div className="flex items-start justify-between gap-3">
                    <dt className="flex items-center gap-1.5 text-ink-muted shrink-0">
                      <Globe className="h-3.5 w-3.5" aria-hidden="true" />
                      <span>Tọa độ GPS</span>
                    </dt>
                    <dd className="text-right font-mono tabular-nums text-ink-secondary">
                      {formatCoords(detail.location)}
                    </dd>
                  </div>

                  <div className="border-t border-border pt-2.5 flex items-center justify-between gap-2 text-[11px] text-ink-muted">
                    <span>Cập nhật gần nhất</span>
                    <span className="tabular-nums">{formatDateTime(detail.updatedAt)}</span>
                  </div>
                </dl>
              </Card>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
