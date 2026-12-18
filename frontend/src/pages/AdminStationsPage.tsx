import {
  CalendarCheck2,
  MapPin,
  Pencil,
  Plus,
  PowerOff,
  RefreshCw,
  Search,
  SlidersHorizontal,
  Zap,
} from 'lucide-react';
import { useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';

import {
  AvailabilityPatchModal,
  DeactivateStationModal,
  StationFormModal,
} from '@/features/admin';
import { getStationPinCategory, StationPhoto, useStationSearch } from '@/features/stations';
import type { StationSummary } from '@/features/stations';
import { PowerBadge, ServiceTypeChips, StationStatusBadge } from '@/shared/components/domain';
import {
  Button,
  Card,
  EmptyState,
  ErrorBanner,
  Input,
  Pagination,
  Select,
  Skeleton,
} from '@/shared/components/ui';
import { StationServiceType, StationStatus } from '@/shared/constants/evEnums';
import { HANOI_STATION_FOCUS_ZOOM } from '@/shared/constants/hanoiMap';
import { SERVICE_TYPE_LABELS, STATION_STATUS_LABELS } from '@/shared/constants/labels';
import { ROUTE_PATHS } from '@/shared/constants/routes';
import { useDebouncedValue } from '@/shared/hooks/useDebouncedValue';
import { useMapState } from '@/shared/map';

const PAGE_SIZE = 12;

export function AdminStationsPage() {
  const navigate = useNavigate();
  const { setSelectedStationId, setIsNearbySheetOpen, exitRoutingMode, flyToPoint } = useMapState();

  const [searchInput, setSearchInput] = useState('');
  const [statusFilter, setStatusFilter] = useState<string>('');
  const [serviceTypeFilter, setServiceTypeFilter] = useState<string>('');
  const [bookableFilter, setBookableFilter] = useState<string>('');
  const [page, setPage] = useState(1);

  const [isFormOpen, setIsFormOpen] = useState(false);
  const [editingStationId, setEditingStationId] = useState<string | null>(null);
  const [availabilityStation, setAvailabilityStation] = useState<StationSummary | null>(null);
  const [deactivatingStation, setDeactivatingStation] = useState<StationSummary | null>(null);

  const debouncedSearch = useDebouncedValue(searchInput.trim(), 300);

  const queryParams = useMemo(
    () => ({
      q: debouncedSearch.length >= 2 ? debouncedSearch : undefined,
      statuses: statusFilter ? [statusFilter as StationStatus] : undefined,
      serviceTypes: serviceTypeFilter ? [serviceTypeFilter as StationServiceType] : undefined,
      bookable: bookableFilter === '' ? undefined : bookableFilter === 'true',
      page: page - 1,
      size: PAGE_SIZE,
      sort: 'name,asc' as const,
    }),
    [bookableFilter, debouncedSearch, page, serviceTypeFilter, statusFilter],
  );

  const stationsQuery = useStationSearch(queryParams, true);
  const items = stationsQuery.data?.items ?? [];
  const pageMeta = stationsQuery.data?.page;

  const statusOptions = useMemo(
    () => [
      { value: '', label: 'Mọi trạng thái' },
      { value: StationStatus.ACTIVE, label: STATION_STATUS_LABELS.ACTIVE },
      { value: StationStatus.MAINTENANCE, label: STATION_STATUS_LABELS.MAINTENANCE },
      { value: StationStatus.TEMPORARILY_CLOSED, label: STATION_STATUS_LABELS.TEMPORARILY_CLOSED },
      { value: StationStatus.INACTIVE, label: STATION_STATUS_LABELS.INACTIVE },
      { value: StationStatus.UNKNOWN, label: STATION_STATUS_LABELS.UNKNOWN },
    ],
    [],
  );

  const serviceOptions = useMemo(
    () => [
      { value: '', label: 'Mọi loại dịch vụ' },
      { value: StationServiceType.CAR_CHARGING, label: SERVICE_TYPE_LABELS.CAR_CHARGING },
      {
        value: StationServiceType.MOTORBIKE_CHARGING,
        label: SERVICE_TYPE_LABELS.MOTORBIKE_CHARGING,
      },
      { value: StationServiceType.BATTERY_SWAP, label: SERVICE_TYPE_LABELS.BATTERY_SWAP },
    ],
    [],
  );

  const bookableOptions = useMemo(
    () => [
      { value: '', label: 'Đặt chỗ: Tất cả' },
      { value: 'true', label: 'Có thể đặt chỗ' },
      { value: 'false', label: 'Chưa bật đặt chỗ' },
    ],
    [],
  );

  const handleOpenCreate = () => {
    setEditingStationId(null);
    setIsFormOpen(true);
  };

  const handleOpenEdit = (stationId: string) => {
    setEditingStationId(stationId);
    setIsFormOpen(true);
  };

  const handleJumpToMap = (station: StationSummary) => {
    exitRoutingMode();
    setIsNearbySheetOpen(false);
    setSelectedStationId(station.id);
    navigate(ROUTE_PATHS.EXPLORE);
    if (station.location) {
      window.setTimeout(() => {
        flyToPoint(station.location!, { zoom: HANOI_STATION_FOCUS_ZOOM });
      }, 150);
    }
  };

  return (
    <div className="mx-auto max-w-6xl space-y-5">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="ev-title-page">Quản lý trạm sạc</h1>
          <p className="mt-1 ev-body">
            Thêm mới, chỉnh sửa hồ sơ trạm, cập nhật chỗ trống trực tiếp và ngừng hoạt động trạm.
          </p>
        </div>

        <div className="flex items-center gap-2">
          <Button
            variant="secondary"
            size="sm"
            isLoading={stationsQuery.isFetching}
            leftIcon={<RefreshCw className="h-3.5 w-3.5" />}
            onClick={() => void stationsQuery.refetch()}
          >
            Làm mới
          </Button>
          <Button
            size="sm"
            leftIcon={<Plus className="h-4 w-4" />}
            onClick={handleOpenCreate}
          >
            Thêm trạm mới
          </Button>
        </div>
      </div>

      {/* Bộ lọc tìm kiếm */}
      <Card padding="sm" className="grid grid-cols-1 md:grid-cols-12 gap-2.5">
        <div className="md:col-span-5">
          <Input
            type="search"
            placeholder="Tìm theo tên trạm hoặc địa chỉ (tối thiểu 2 ký tự)..."
            value={searchInput}
            onChange={(event) => {
              setSearchInput(event.target.value);
              setPage(1);
            }}
            leftAddon={<Search className="h-4 w-4" aria-hidden="true" />}
          />
        </div>

        <div className="md:col-span-2">
          <Select
            ariaLabel="Lọc theo trạng thái trạm"
            size="sm"
            options={statusOptions}
            value={statusFilter}
            onValueChange={(next) => {
              setStatusFilter(next);
              setPage(1);
            }}
          />
        </div>

        <div className="md:col-span-3">
          <Select
            ariaLabel="Lọc theo loại dịch vụ"
            size="sm"
            options={serviceOptions}
            value={serviceTypeFilter}
            onValueChange={(next) => {
              setServiceTypeFilter(next);
              setPage(1);
            }}
          />
        </div>

        <div className="md:col-span-2">
          <Select
            ariaLabel="Lọc theo khả năng đặt chỗ"
            size="sm"
            options={bookableOptions}
            value={bookableFilter}
            onValueChange={(next) => {
              setBookableFilter(next);
              setPage(1);
            }}
          />
        </div>
      </Card>

      {stationsQuery.isError ? (
        <ErrorBanner
          error={stationsQuery.error}
          onRetry={() => {
            void stationsQuery.refetch();
          }}
        />
      ) : stationsQuery.isLoading ? (
        <div className="space-y-2.5">
          <Skeleton className="h-24 w-full rounded-2xl" />
          <Skeleton className="h-24 w-full rounded-2xl" />
          <Skeleton className="h-24 w-full rounded-2xl" />
        </div>
      ) : items.length === 0 ? (
        <EmptyState
          icon={<SlidersHorizontal className="h-5 w-5 text-ink-muted" aria-hidden="true" />}
          title="Không tìm thấy trạm sạc phù hợp"
          description="Hãy thử đổi từ khóa tìm kiếm hoặc xóa bộ lọc trạng thái / dịch vụ."
          action={
            <Button
              size="sm"
              variant="secondary"
              onClick={() => {
                setSearchInput('');
                setStatusFilter('');
                setServiceTypeFilter('');
                setBookableFilter('');
                setPage(1);
              }}
            >
              Xóa bộ lọc
            </Button>
          }
        />
      ) : (
        <>
          {/* Mobile Card List (< lg) */}
          <div className="space-y-3 lg:hidden">
            {items.map((station) => (
              <Card key={station.id} padding="sm" className="space-y-2.5">
                <div className="flex items-start justify-between gap-2.5">
                  <div className="flex items-start gap-2.5 min-w-0">
                    <StationPhoto
                      imageUrl={station.imageUrl}
                      stationName={station.name}
                      category={getStationPinCategory({
                        id: station.id,
                        name: station.name,
                        location: station.location ?? { latitude: 21.0285, longitude: 105.8048 },
                        status: station.status,
                        serviceTypes: station.serviceTypes,
                        maximumPowerKw: station.maximumPowerKw,
                        openingStatus: station.openingStatus,
                      })}
                      compact
                      className="h-11 w-11 shrink-0 rounded-xl"
                    />
                    <div className="min-w-0">
                      <p className="ev-title-card truncate">{station.name}</p>
                      <p className="ev-caption line-clamp-2 mt-0.5">{station.address}</p>
                    </div>
                  </div>
                  <StationStatusBadge status={station.status} size="sm" />
                </div>

                <div className="flex flex-wrap items-center gap-1.5">
                  <ServiceTypeChips serviceTypes={station.serviceTypes} size="sm" />
                  <PowerBadge powerKw={station.maximumPowerKw} size="sm" />
                  {station.bookable && (
                    <span className="inline-flex items-center gap-1 rounded-full border border-brand/30 bg-brand-soft px-2 py-0.5 text-[11px] font-semibold text-brand">
                      <CalendarCheck2 className="h-3 w-3 shrink-0" aria-hidden="true" />
                      <span>Đặt chỗ</span>
                    </span>
                  )}
                </div>

                {station.operators.length > 0 && (
                  <p className="ev-caption">
                    Hãng: {station.operators.map((op) => op.name).join(', ')}
                  </p>
                )}

                <div className="flex flex-wrap items-center gap-1.5 pt-2 border-t border-border/70">
                  <Button
                    size="sm"
                    variant="secondary"
                    leftIcon={<Zap className="h-3.5 w-3.5 text-brand" />}
                    onClick={() => setAvailabilityStation(station)}
                  >
                    Chỗ trống
                  </Button>
                  <Button
                    size="sm"
                    variant="secondary"
                    leftIcon={<Pencil className="h-3.5 w-3.5" />}
                    onClick={() => handleOpenEdit(station.id)}
                  >
                    Sửa
                  </Button>
                  {station.location && (
                    <Button
                      size="sm"
                      variant="ghost"
                      leftIcon={<MapPin className="h-3.5 w-3.5" />}
                      onClick={() => handleJumpToMap(station)}
                    >
                      Bản đồ
                    </Button>
                  )}
                  {station.status !== StationStatus.INACTIVE && (
                    <Button
                      size="sm"
                      variant="ghost"
                      leftIcon={<PowerOff className="h-3.5 w-3.5 text-status-danger" />}
                      onClick={() => setDeactivatingStation(station)}
                      className="text-status-danger hover:bg-status-danger-bg ml-auto"
                    >
                      Ngừng
                    </Button>
                  )}
                </div>
              </Card>
            ))}
          </div>

          {/* Desktop Table (>= lg) */}
          <Card padding="none" className="hidden lg:block overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse">
                <thead>
                  <tr className="border-b border-border bg-canvas text-[11px] font-semibold uppercase tracking-wide text-ink-muted">
                    <th className="px-4 py-3">Trạm sạc & Địa chỉ</th>
                    <th className="px-3 py-3">Dịch vụ & Công suất</th>
                    <th className="px-3 py-3">Trạng thái</th>
                    <th className="px-4 py-3 text-right">Thao tác</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-border/70">
                  {items.map((station) => (
                    <tr key={station.id} className="hover:bg-canvas/60 transition-colors">
                      <td className="px-4 py-3 max-w-md">
                        <div className="flex items-center gap-3">
                          <StationPhoto
                            imageUrl={station.imageUrl}
                            stationName={station.name}
                            category={getStationPinCategory({
                              id: station.id,
                              name: station.name,
                              location: station.location ?? {
                                latitude: 21.0285,
                                longitude: 105.8048,
                              },
                              status: station.status,
                              serviceTypes: station.serviceTypes,
                              maximumPowerKw: station.maximumPowerKw,
                              openingStatus: station.openingStatus,
                            })}
                            compact
                            className="h-11 w-11 shrink-0 rounded-xl"
                          />
                          <div className="min-w-0">
                            <p className="ev-title-card truncate">{station.name}</p>
                            <p className="ev-caption truncate mt-0.5">{station.address}</p>
                            {station.operators.length > 0 && (
                              <p className="ev-caption text-ink-muted mt-0.5">
                                {station.operators.map((op) => op.name).join(', ')}
                                {station.administrativeArea
                                  ? ` · ${station.administrativeArea.name}`
                                  : ''}
                              </p>
                            )}
                          </div>
                        </div>
                      </td>

                      <td className="px-3 py-3">
                        <div className="flex flex-wrap items-center gap-1.5">
                          <ServiceTypeChips serviceTypes={station.serviceTypes} size="sm" />
                          <PowerBadge powerKw={station.maximumPowerKw} size="sm" />
                        </div>
                      </td>

                      <td className="px-3 py-3 whitespace-nowrap">
                        <div className="flex flex-col items-start gap-1">
                          <StationStatusBadge status={station.status} size="sm" />
                          {station.bookable && (
                            <span className="inline-flex items-center gap-1 rounded-full border border-brand/30 bg-brand-soft px-2 py-0.5 text-[11px] font-semibold text-brand">
                              <CalendarCheck2 className="h-3 w-3 shrink-0" aria-hidden="true" />
                              <span>Đặt chỗ</span>
                            </span>
                          )}
                        </div>
                      </td>

                      <td className="px-4 py-3 whitespace-nowrap">
                        <div className="flex items-center justify-end gap-1.5">
                          <Button
                            size="sm"
                            variant="secondary"
                            leftIcon={<Zap className="h-3.5 w-3.5 text-brand" />}
                            onClick={() => setAvailabilityStation(station)}
                          >
                            Chỗ trống
                          </Button>
                          <Button
                            size="sm"
                            variant="secondary"
                            leftIcon={<Pencil className="h-3.5 w-3.5" />}
                            onClick={() => handleOpenEdit(station.id)}
                          >
                            Sửa
                          </Button>
                          {station.location && (
                            <Button
                              size="sm"
                              variant="ghost"
                              aria-label={`Xem ${station.name} trên bản đồ`}
                              onClick={() => handleJumpToMap(station)}
                            >
                              <MapPin className="h-4 w-4 text-route" aria-hidden="true" />
                            </Button>
                          )}
                          {station.status !== StationStatus.INACTIVE && (
                            <Button
                              size="sm"
                              variant="ghost"
                              aria-label={`Ngừng hoạt động ${station.name}`}
                              onClick={() => setDeactivatingStation(station)}
                              className="text-status-danger hover:bg-status-danger-bg"
                            >
                              <PowerOff className="h-4 w-4" aria-hidden="true" />
                            </Button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </Card>

          {pageMeta && (
            <Pagination
              page={page}
              totalPages={pageMeta.totalPages}
              totalElements={pageMeta.totalElements}
              onPageChange={setPage}
            />
          )}
        </>
      )}

      <StationFormModal
        isOpen={isFormOpen}
        editingStationId={editingStationId}
        onClose={() => {
          setIsFormOpen(false);
          setEditingStationId(null);
        }}
      />

      <AvailabilityPatchModal
        station={availabilityStation}
        onClose={() => setAvailabilityStation(null)}
      />

      <DeactivateStationModal
        station={deactivatingStation}
        onClose={() => setDeactivatingStation(null)}
      />
    </div>
  );
}
