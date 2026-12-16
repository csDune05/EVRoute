import { useCallback, useEffect, useMemo, useRef, useState } from 'react';

import { AssistantDrawer, AssistantFloatingTrigger } from '@/features/assistant';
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
import { isPointInBox } from '@/features/stations/utils/mapViewportBounds';
import type { GeoBoundingBox } from '@/features/stations/utils/mapViewportBounds';
import { MAP_BOUNDS_DEBOUNCE_MS } from '@/shared/constants/hanoiMap';
import { useMapState } from '@/shared/map';

export function ExploreMapPage() {
  const {
    isNearbySheetOpen,
    setIsNearbySheetOpen,
    isRoutingMode,
    selectedStationId,
    aiHighlight,
  } = useMapState();
  const { isAuthenticated } = useAuth();
  const { favoriteIds } = useFavoriteStations();

  const [filters, setFilters] = useState<StationFilterState>(EMPTY_STATION_FILTERS);
  const [activeBbox, setActiveBbox] = useState<string | null>(null);
  const [viewportBox, setViewportBox] = useState<GeoBoundingBox | null>(null);
  const [isFilterModalOpen, setIsFilterModalOpen] = useState(false);
  const [isAssistantOpen, setIsAssistantOpen] = useState(false);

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
    let filtered = rawPins;

    if (effectiveFilters.favoritesOnly) {
      filtered = filtered.filter((pin) => favoriteIds.has(pin.id));
    }

    if (aiHighlight && aiHighlight.filterOnly && aiHighlight.stations.length > 0) {
      const allowedIds = new Set(aiHighlight.stations.map((station) => station.stationId));
      filtered = filtered.filter((pin) => allowedIds.has(pin.id));
    }

    return filtered;
  }, [aiHighlight, effectiveFilters.favoritesOnly, favoriteIds, pinsQuery.data?.items]);

  const isPinsTruncated =
    effectiveFilters.favoritesOnly || Boolean(aiHighlight?.filterOnly)
      ? false
      : (pinsQuery.data?.truncated ?? false);

  const inViewportPinsCount = useMemo(() => {
    if (!pinsQuery.data) {
      return null;
    }

    if (!viewportBox) {
      return visiblePins.length;
    }

    let count = 0;
    for (const pin of visiblePins) {
      if (isPointInBox(pin.location, viewportBox)) {
        count += 1;
      }
    }

    return count;
  }, [pinsQuery.data, viewportBox, visiblePins]);

  const totalElements = useMemo(() => {
    if (!pinsQuery.data) {
      return null;
    }

    if (isPinsTruncated) {
      return pinsQuery.data.totalElements;
    }

    return inViewportPinsCount ?? visiblePins.length;
  }, [inViewportPinsCount, isPinsTruncated, pinsQuery.data, visiblePins.length]);

  const handleResetFilters = () => {
    setFilters(EMPTY_STATION_FILTERS);
  };

  return (
    <div className="relative h-full w-full overflow-hidden">
      <EvMapCanvas
        pins={visiblePins}
        totalElements={totalElements}
        isPinsTruncated={isPinsTruncated}
        onViewportBboxNeeded={handleViewportBboxNeeded}
        onViewportBoxChanged={setViewportBox}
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
            pinsCount={inViewportPinsCount}
            pinsTotalElements={totalElements}
            isPinsTruncated={isPinsTruncated}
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

      <AssistantFloatingTrigger
        isOpen={isAssistantOpen}
        isRoutingMode={isRoutingMode}
        hideOnMobile={Boolean(selectedStationId) || isNearbySheetOpen}
        onClick={() => setIsAssistantOpen(true)}
      />

      <AssistantDrawer
        isOpen={isAssistantOpen}
        activeBbox={activeBbox}
        onApplyStationFilters={setFilters}
        onClose={() => setIsAssistantOpen(false)}
      />
    </div>
  );
}
