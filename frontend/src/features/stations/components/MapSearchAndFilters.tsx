import {
  BatteryCharging,
  Bike,
  CalendarCheck2,
  Car,
  Clock,
  Loader2,
  MapPin,
  Search,
  SlidersHorizontal,
  Star,
  Tag,
  X,
  Zap,
} from 'lucide-react';
import { useEffect, useMemo, useRef, useState } from 'react';

import { useAuth, useFavoriteStations } from '@/features/auth';
import {
  countActiveStationFilters,
  filterStateToQueryParams,
} from '@/features/stations/api/stationQueryParams';
import { useStationSearch } from '@/features/stations/hooks/useStationSearch';
import type { StationFilterState, StationSummary } from '@/features/stations/types/station.types';
import { OpeningStatusBadge, PowerBadge, ServiceTypeChips } from '@/shared/components/domain';
import { EmptyState, ErrorBanner, Skeleton } from '@/shared/components/ui';
import { ChargingCurrentType, StationServiceType } from '@/shared/constants/evEnums';
import { HANOI_STATION_FOCUS_ZOOM, SEARCH_DEBOUNCE_MS } from '@/shared/constants/hanoiMap';
import { useToast } from '@/shared/hooks/toastContext';
import { useDebouncedValue } from '@/shared/hooks/useDebouncedValue';
import { cn } from '@/shared/lib/cn';
import { useMapState } from '@/shared/map';

export interface MapSearchAndFiltersProps {
  filters: StationFilterState;
  onFiltersChange: (next: StationFilterState) => void;
  onResetFilters: () => void;
  onOpenFilterModal: () => void;
  pinsCount: number | null;
  pinsTotalElements: number | null;
  isPinsTruncated: boolean;
  isPinsFetching: boolean;
  pinsError: unknown;
  onRetryPins: () => void;
}

export function MapSearchAndFilters({
  filters,
  onFiltersChange,
  onResetFilters,
  onOpenFilterModal,
  pinsCount,
  pinsTotalElements,
  isPinsTruncated,
  isPinsFetching,
  pinsError,
  onRetryPins,
}: MapSearchAndFiltersProps) {
  const { flyToPoint, mapInstance, setSelectedStationId, setIsNearbySheetOpen } = useMapState();
  const { isAuthenticated, openAuthModal } = useAuth();
  const { favorites, favoriteIds } = useFavoriteStations();
  const { pushToast } = useToast();

  const [keyword, setKeyword] = useState('');
  const [isDropdownOpen, setIsDropdownOpen] = useState(false);
  const containerRef = useRef<HTMLDivElement | null>(null);

  const debouncedKeyword = useDebouncedValue(keyword.trim(), SEARCH_DEBOUNCE_MS);
  const activeFilterCount = countActiveStationFilters(filters);

  const searchQuery = useStationSearch(
    {
      ...filterStateToQueryParams(filters),
      q: debouncedKeyword,
      page: 0,
      size: filters.favoritesOnly ? 50 : 8,
    },
    isDropdownOpen && debouncedKeyword.length >= 2,
  );

  const displayedSearchItems = useMemo(() => {
    const items = searchQuery.data?.items ?? [];
    if (isAuthenticated && filters.favoritesOnly) {
      return items.filter((item) => favoriteIds.has(item.id)).slice(0, 8);
    }

    return items;
  }, [favoriteIds, filters.favoritesOnly, isAuthenticated, searchQuery.data?.items]);

  useEffect(() => {
    const handleOutsideClick = (event: MouseEvent) => {
      if (containerRef.current && !containerRef.current.contains(event.target as Node)) {
        setIsDropdownOpen(false);
      }
    };

    document.addEventListener('mousedown', handleOutsideClick);

    return () => {
      document.removeEventListener('mousedown', handleOutsideClick);
    };
  }, []);

  const toggleServiceType = (serviceType: StationServiceType) => {
    const exists = filters.serviceTypes.includes(serviceType);
    onFiltersChange({
      ...filters,
      serviceTypes: exists
        ? filters.serviceTypes.filter((item) => item !== serviceType)
        : [...filters.serviceTypes, serviceType],
    });
  };

  const toggleDcFast = () => {
    const isDcActive = filters.currentTypes.includes(ChargingCurrentType.DC);
    onFiltersChange({
      ...filters,
      currentTypes: isDcActive
        ? filters.currentTypes.filter((item) => item !== ChargingCurrentType.DC)
        : [...filters.currentTypes, ChargingCurrentType.DC],
    });
  };

  const toggleHighPower = () => {
    onFiltersChange({
      ...filters,
      minPowerKw: filters.minPowerKw === 60 ? null : 60,
    });
  };

  const toggleOpenNow = () => {
    onFiltersChange({
      ...filters,
      openNow: !filters.openNow,
    });
  };

  const toggleHasPrice = () => {
    onFiltersChange({
      ...filters,
      hasPrice: !filters.hasPrice,
    });
  };

  const toggleBookableOnly = () => {
    onFiltersChange({
      ...filters,
      bookableOnly: !filters.bookableOnly,
    });
  };

  const toggleFavoritesOnly = () => {
    if (!isAuthenticated) {
      pushToast({
        title: 'Cần tài khoản để lọc trạm yêu thích',
        description: 'Vui lòng đăng nhập để xem và lọc các trạm sạc bạn đã lưu.',
        tone: 'warn',
      });
      openAuthModal({
        tab: 'login',
        promptMessage: 'Đăng nhập vào tài khoản EVRoute để lọc các trạm sạc yêu thích của bạn.',
      });

      return;
    }

    onFiltersChange({
      ...filters,
      favoritesOnly: !filters.favoritesOnly,
    });
  };

  const handleSelectStation = (station: StationSummary) => {
    setKeyword(station.name);
    setIsDropdownOpen(false);
    setIsNearbySheetOpen(false);
    setSelectedStationId(station.id);
    if (station.location) {
      const containerWidth = mapInstance?.getSize().x ?? 0;
      const isMobileViewport = containerWidth > 0 && containerWidth < 1024;
      flyToPoint(station.location, {
        zoom: HANOI_STATION_FOCUS_ZOOM,
        offsetY: isMobileViewport ? 95 : 0,
      });
    }
  };

  const isCarActive = filters.serviceTypes.includes(StationServiceType.CAR_CHARGING);
  const isMotorbikeActive = filters.serviceTypes.includes(StationServiceType.MOTORBIKE_CHARGING);
  const isSwapActive = filters.serviceTypes.includes(StationServiceType.BATTERY_SWAP);
  const isDcActive = filters.currentTypes.includes(ChargingCurrentType.DC);
  const isHighPowerActive = filters.minPowerKw === 60;

  return (
    <div
      ref={containerRef}
      className="pointer-events-none absolute top-3 inset-x-3 z-20 lg:left-4 lg:right-auto lg:w-[440px]"
    >
      <div className="pointer-events-auto relative">
        <div
          className={cn(
            'flex items-center gap-2 rounded-2xl border border-border/80 bg-surface/95 px-3 py-1.5 shadow-lg backdrop-blur-md transition-all',
            'focus-within:border-brand focus-within:ring-2 focus-within:ring-brand/25',
          )}
        >
          <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-brand-soft text-brand">
            <Search className="h-4.5 w-4.5" aria-hidden="true" />
          </span>

          <input
            type="text"
            value={keyword}
            onFocus={() => setIsDropdownOpen(true)}
            onChange={(event) => {
              setKeyword(event.target.value);
              setIsDropdownOpen(true);
            }}
            placeholder="Tìm tên trạm sạc, địa chỉ tại Hà Nội..."
            aria-label="Tìm kiếm trạm sạc hoặc địa chỉ tại Hà Nội"
            className="min-h-10 w-full bg-transparent text-[13.5px] lg:text-sm font-normal text-ink-primary placeholder:text-ink-muted focus:outline-none"
          />

          {keyword && (
            <button
              type="button"
              onClick={() => {
                setKeyword('');
                setIsDropdownOpen(false);
              }}
              aria-label="Xóa từ khóa tìm kiếm"
              className="inline-flex h-9 w-9 shrink-0 items-center justify-center rounded-xl text-ink-muted hover:bg-surface-subtle hover:text-ink-primary cursor-pointer"
            >
              <X className="h-4 w-4" aria-hidden="true" />
            </button>
          )}

          <button
            type="button"
            onClick={onOpenFilterModal}
            aria-label="Mở bộ lọc nâng cao"
            className={cn(
              'relative inline-flex h-10 min-w-10 shrink-0 items-center justify-center gap-1.5 rounded-xl border px-2.5 text-xs font-semibold transition-colors cursor-pointer',
              activeFilterCount > 0
                ? 'border-brand bg-brand-soft text-brand'
                : 'border-border bg-canvas text-ink-secondary hover:bg-surface-subtle hover:text-ink-primary',
            )}
          >
            <SlidersHorizontal className="h-4 w-4" aria-hidden="true" />
            <span className="hidden sm:inline">Lọc</span>
            {activeFilterCount > 0 && (
              <span className="inline-flex h-5 min-w-5 items-center justify-center rounded-full bg-brand px-1 text-[10px] font-bold tabular-nums text-white">
                {activeFilterCount}
              </span>
            )}
          </button>
        </div>

        {isDropdownOpen && keyword.trim().length > 0 && (
          <div className="mt-2 max-h-80 overflow-y-auto rounded-2xl border border-border bg-surface/98 shadow-xl backdrop-blur-md">
            {keyword.trim().length < 2 ? (
              <p className="px-4 py-3 text-xs text-ink-muted">
                Nhập tối thiểu 2 ký tự để tìm trạm sạc theo tên hoặc địa chỉ.
              </p>
            ) : searchQuery.isLoading ? (
              <div className="space-y-2 p-3">
                <Skeleton className="h-14 w-full" />
                <Skeleton className="h-14 w-full" />
                <Skeleton className="h-14 w-full" />
              </div>
            ) : searchQuery.isError ? (
              <div className="p-3">
                <ErrorBanner
                  error={searchQuery.error}
                  onRetry={() => {
                    void searchQuery.refetch();
                  }}
                />
              </div>
            ) : searchQuery.data && displayedSearchItems.length === 0 ? (
              <EmptyState
                icon={<Search className="h-5 w-5 text-ink-muted" aria-hidden="true" />}
                title="Không tìm thấy trạm sạc phù hợp"
                description="Hãy thử từ khóa ngắn hơn (không cần dấu tiếng Việt) hoặc bỏ bớt bộ lọc."
                className="border-none py-6"
              />
            ) : (
              <ul className="divide-y divide-border/70">
                {displayedSearchItems.map((station) => (
                  <li key={station.id}>
                    <button
                      type="button"
                      onClick={() => handleSelectStation(station)}
                      className="flex w-full items-start gap-3 px-4 py-3 text-left transition-colors hover:bg-surface-subtle/80 cursor-pointer"
                    >
                      <span className="mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-xl bg-brand-soft text-brand">
                        <MapPin className="h-4 w-4" aria-hidden="true" />
                      </span>

                      <div className="min-w-0 flex-1 space-y-1">
                        <p className="ev-title-card truncate">{station.name}</p>
                        <p className="ev-meta truncate">{station.address}</p>
                        <div className="flex flex-wrap items-center gap-1.5 pt-0.5">
                          <ServiceTypeChips serviceTypes={station.serviceTypes} />
                          <PowerBadge powerKw={station.maximumPowerKw} />
                          <OpeningStatusBadge status={station.openingStatus} />
                        </div>
                      </div>
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </div>
        )}
      </div>

      <div
        role="region"
        aria-label="Bộ lọc nhanh trạm sạc"
        className="pointer-events-auto mt-2 flex items-center gap-1.5 overflow-x-auto no-scrollbar pb-1"
      >
        <QuickFilterChip
          isActive={isAuthenticated && filters.favoritesOnly}
          accent="warn"
          icon={
            <Star
              className={cn(
                'h-3.5 w-3.5',
                isAuthenticated && filters.favoritesOnly && 'fill-current',
              )}
              aria-hidden="true"
            />
          }
          label={
            isAuthenticated && favorites.length > 0
              ? `Yêu thích (${favorites.length})`
              : 'Yêu thích'
          }
          onClick={toggleFavoritesOnly}
        />
        <QuickFilterChip
          isActive={filters.bookableOnly}
          icon={<CalendarCheck2 className="h-3.5 w-3.5" aria-hidden="true" />}
          label="Có thể đặt chỗ"
          onClick={toggleBookableOnly}
        />
        <QuickFilterChip
          isActive={isCarActive}
          icon={<Car className="h-3.5 w-3.5" aria-hidden="true" />}
          label="Ô tô"
          onClick={() => toggleServiceType(StationServiceType.CAR_CHARGING)}
        />
        <QuickFilterChip
          isActive={isMotorbikeActive}
          icon={<Bike className="h-3.5 w-3.5" aria-hidden="true" />}
          label="Xe máy"
          onClick={() => toggleServiceType(StationServiceType.MOTORBIKE_CHARGING)}
        />
        <QuickFilterChip
          isActive={isSwapActive}
          icon={<BatteryCharging className="h-3.5 w-3.5" aria-hidden="true" />}
          label="Đổi pin"
          onClick={() => toggleServiceType(StationServiceType.BATTERY_SWAP)}
        />
        <QuickFilterChip
          isActive={isDcActive}
          icon={<Zap className="h-3.5 w-3.5" aria-hidden="true" />}
          label="Sạc nhanh DC"
          onClick={toggleDcFast}
        />
        <QuickFilterChip
          isActive={isHighPowerActive}
          icon={<Zap className="h-3.5 w-3.5" aria-hidden="true" />}
          label="≥ 60 kW"
          onClick={toggleHighPower}
        />
        <QuickFilterChip
          isActive={filters.openNow}
          icon={<Clock className="h-3.5 w-3.5" aria-hidden="true" />}
          label="Đang mở"
          onClick={toggleOpenNow}
        />
        <QuickFilterChip
          isActive={filters.hasPrice}
          icon={<Tag className="h-3.5 w-3.5" aria-hidden="true" />}
          label="Có giá"
          onClick={toggleHasPrice}
        />

        {activeFilterCount > 0 && (
          <button
            type="button"
            onClick={onResetFilters}
            className="inline-flex min-h-11 lg:min-h-9 shrink-0 items-center gap-1 rounded-full border border-status-danger/30 bg-status-danger-bg px-3 text-xs font-semibold text-status-danger shadow-xs transition-colors hover:opacity-90 cursor-pointer whitespace-nowrap"
          >
            <X className="h-3.5 w-3.5" aria-hidden="true" />
            <span>Xóa lọc</span>
          </button>
        )}
      </div>

      {pinsError ? (
        <div className="pointer-events-auto mt-2">
          <ErrorBanner error={pinsError} onRetry={onRetryPins} />
        </div>
      ) : (
        <div className="mt-1.5 flex items-center gap-2">
          <div className="pointer-events-auto inline-flex items-center gap-1.5 rounded-full border border-border/80 bg-surface/92 px-3 py-1 text-[11px] font-medium text-ink-secondary shadow-xs backdrop-blur-sm">
            {isPinsFetching ? (
              <>
                <Loader2 className="h-3 w-3 animate-spin text-brand" aria-hidden="true" />
                <span>Đang cập nhật trạm trong khu vực...</span>
              </>
            ) : pinsTotalElements !== null ? (
              <span className="tabular-nums">
                {isAuthenticated && filters.favoritesOnly
                  ? `${pinsTotalElements.toLocaleString('vi-VN')} trạm yêu thích trong khu vực`
                  : isPinsTruncated && pinsCount !== null
                    ? `Hiển thị ${pinsCount.toLocaleString('vi-VN')} / ${pinsTotalElements.toLocaleString('vi-VN')} trạm · Phóng to để xem thêm`
                    : `${pinsTotalElements.toLocaleString('vi-VN')} trạm trong khu vực`}
              </span>
            ) : (
              <span>Bản đồ trạm sạc Hà Nội</span>
            )}
          </div>
        </div>
      )}
    </div>
  );
}

interface QuickFilterChipProps {
  isActive: boolean;
  accent?: 'brand' | 'warn';
  icon: React.ReactNode;
  label: string;
  onClick: () => void;
}

function QuickFilterChip({
  isActive,
  accent = 'brand',
  icon,
  label,
  onClick,
}: QuickFilterChipProps) {
  const activeStyle =
    accent === 'warn'
      ? 'border-status-warn bg-status-warn text-white'
      : 'border-brand bg-brand text-white';

  return (
    <button
      type="button"
      onClick={onClick}
      aria-pressed={isActive}
      className={cn(
        'inline-flex min-h-10 lg:min-h-9 shrink-0 items-center gap-1.5 rounded-full border px-3 text-xs font-medium shadow-sm transition-colors cursor-pointer whitespace-nowrap',
        'focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brand/30',
        isActive
          ? `${activeStyle} font-semibold`
          : 'border-border/80 bg-surface/95 text-ink-primary hover:bg-surface-subtle',
      )}
    >
      {icon}
      <span>{label}</span>
    </button>
  );
}
