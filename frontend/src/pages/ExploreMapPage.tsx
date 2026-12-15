import { useCallback, useEffect, useMemo, useRef, useState } from 'react';

import { useAuth, useFavoriteStations } from '@/features/auth';
import { RoutingWorkspace } from '@/features/routing';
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
  const { isNearbySheetOpen, setIsNearbySheetOpen, isRoutingMode } = useMapState();
  const { isAuthenticated } = useAuth();
  const { favoriteIds } = useFavoriteStations();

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

  const effectiveFilters = useMemo<StationFilterState>(
    () => ({
      ...filters,
      favoritesOnly: isAuthenticated && filters.favoritesOnly,
    }),
    [filters, isAuthenticated],
  );

  const mapPinsParams = useMemo(
    () => ({
      ...filterStateToQueryParams(effectiveFilters),
      bbox: activeBbox ?? undefined,
    }),
    [activeBbox, effectiveFilters],
  );

  const pinsQuery = useStationMapPins(mapPinsParams, Boolean(activeBbox));

  const visiblePins = useMemo(() => {
    const rawPins = pinsQuery.data?.items ?? [];
    if (!effectiveFilters.favoritesOnly) {
      return rawPins;
    }

    return rawPins.filter((pin) => favoriteIds.has(pin.id));
  }, [effectiveFilters.favoritesOnly, favoriteIds, pinsQuery.data?.items]);

  const totalElements = useMemo(() => {
    if (!pinsQuery.data) {
      return null;
    }

    return effectiveFilters.favoritesOnly ? visiblePins.length : pinsQuery.data.totalElements;
  }, [effectiveFilters.favoritesOnly, pinsQuery.data, visiblePins.length]);

  const handleResetFilters = () => {
    setFilters(EMPTY_STATION_FILTERS);
  };

  return (
    <div className="relative h-full w-full overflow-hidden">
      <EvMapCanvas
        pins={visiblePins}
        totalElements={totalElements}
        isPinsTruncated={
          effectiveFilters.favoritesOnly ? false : (pinsQuery.data?.truncated ?? false)
        }
        onViewportBboxNeeded={handleViewportBboxNeeded}
      />

      {isRoutingMode ? (
        <RoutingWorkspace />
      ) : (
        <>
          <MapSearchAndFilters
            filters={effectiveFilters}
            onFiltersChange={setFilters}
            onResetFilters={handleResetFilters}
            onOpenFilterModal={() => setIsFilterModalOpen(true)}
            pinsCount={pinsQuery.data ? visiblePins.length : null}
            pinsTotalElements={totalElements}
            isPinsTruncated={
              effectiveFilters.favoritesOnly ? false : (pinsQuery.data?.truncated ?? false)
            }
            isPinsFetching={pinsQuery.isFetching}
            pinsError={pinsQuery.isError ? pinsQuery.error : null}
            onRetryPins={() => {
              void pinsQuery.refetch();
            }}
          />

          <NearbyStationsSheet
            isOpen={isNearbySheetOpen}
            filters={effectiveFilters}
            onResetFilters={handleResetFilters}
            onClose={() => setIsNearbySheetOpen(false)}
          />

          <StationFilterModal
            isOpen={isFilterModalOpen}
            filters={effectiveFilters}
            onApply={setFilters}
            onClose={() => setIsFilterModalOpen(false)}
          />
        </>
      )}
    </div>
  );
}
