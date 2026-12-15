import { useCallback, useEffect, useMemo, useRef, useState } from 'react';

import {
  EMPTY_STATION_FILTERS,
  EvMapCanvas,
  filterStateToQueryParams,
  MapSearchAndFilters,
  NearbyStationsSheet,
  StationFilterModal,
  useStationMapPins,
} from '@/features/stations';
import type { StationFilterState } from '@/features/stations';
import { MAP_BOUNDS_DEBOUNCE_MS } from '@/shared/constants/hanoiMap';
import { useMapState } from '@/shared/map';

export function ExploreMapPage() {
  const { isNearbySheetOpen, setIsNearbySheetOpen } = useMapState();
  const [filters, setFilters] = useState<StationFilterState>(EMPTY_STATION_FILTERS);
  const [activeBbox, setActiveBbox] = useState<string | null>(null);
  const [isFilterModalOpen, setIsFilterModalOpen] = useState(false);

  const bboxTimerRef = useRef<number | null>(null);

  useEffect(() => {
    return () => {
      if (bboxTimerRef.current !== null) {
        window.clearTimeout(bboxTimerRef.current);
      }
    };
  }, []);

  const handleViewportBboxNeeded = useCallback((nextBbox: string, immediate = false) => {
    if (bboxTimerRef.current !== null) {
      window.clearTimeout(bboxTimerRef.current);
      bboxTimerRef.current = null;
    }

    if (immediate) {
      setActiveBbox(nextBbox);

      return;
    }

    bboxTimerRef.current = window.setTimeout(() => {
      setActiveBbox(nextBbox);
      bboxTimerRef.current = null;
    }, MAP_BOUNDS_DEBOUNCE_MS);
  }, []);

  const mapPinsParams = useMemo(
    () => ({
      ...filterStateToQueryParams(filters),
      bbox: activeBbox ?? undefined,
    }),
    [activeBbox, filters],
  );

  const pinsQuery = useStationMapPins(mapPinsParams, Boolean(activeBbox));

  const handleResetFilters = () => {
    setFilters(EMPTY_STATION_FILTERS);
  };

  return (
    <div className="relative h-full w-full overflow-hidden">
      <EvMapCanvas
        pins={pinsQuery.data?.items ?? []}
        totalElements={pinsQuery.data?.totalElements ?? null}
        isPinsTruncated={pinsQuery.data?.truncated ?? false}
        onViewportBboxNeeded={handleViewportBboxNeeded}
      />

      <MapSearchAndFilters
        filters={filters}
        onFiltersChange={setFilters}
        onResetFilters={handleResetFilters}
        onOpenFilterModal={() => setIsFilterModalOpen(true)}
        pinsCount={pinsQuery.data?.items.length ?? null}
        pinsTotalElements={pinsQuery.data?.totalElements ?? null}
        isPinsTruncated={pinsQuery.data?.truncated ?? false}
        isPinsFetching={pinsQuery.isFetching}
        pinsError={pinsQuery.isError ? pinsQuery.error : null}
        onRetryPins={() => {
          void pinsQuery.refetch();
        }}
      />

      <NearbyStationsSheet
        isOpen={isNearbySheetOpen}
        filters={filters}
        onResetFilters={handleResetFilters}
        onClose={() => setIsNearbySheetOpen(false)}
      />

      <StationFilterModal
        isOpen={isFilterModalOpen}
        filters={filters}
        onApply={setFilters}
        onClose={() => setIsFilterModalOpen(false)}
      />
    </div>
  );
}
