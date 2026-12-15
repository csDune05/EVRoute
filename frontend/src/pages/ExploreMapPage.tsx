import { useCallback, useMemo, useState } from 'react';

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
import { useDebouncedValue } from '@/shared/hooks/useDebouncedValue';
import { useMapState } from '@/shared/map';

export function ExploreMapPage() {
  const { isNearbySheetOpen, setIsNearbySheetOpen, setViewportBbox } = useMapState();
  const [filters, setFilters] = useState<StationFilterState>(EMPTY_STATION_FILTERS);
  const [rawBbox, setRawBbox] = useState<string | null>(null);
  const [isFilterModalOpen, setIsFilterModalOpen] = useState(false);

  const debouncedBbox = useDebouncedValue(rawBbox, MAP_BOUNDS_DEBOUNCE_MS);

  const handleBoundsChange = useCallback(
    (nextBbox: string) => {
      setRawBbox(nextBbox);
      setViewportBbox(nextBbox);
    },
    [setViewportBbox],
  );

  const mapPinsParams = useMemo(
    () => ({
      ...filterStateToQueryParams(filters),
      bbox: debouncedBbox ?? undefined,
    }),
    [debouncedBbox, filters],
  );

  const pinsQuery = useStationMapPins(mapPinsParams, Boolean(debouncedBbox));

  const handleResetFilters = () => {
    setFilters(EMPTY_STATION_FILTERS);
  };

  return (
    <div className="relative h-full w-full overflow-hidden">
      <EvMapCanvas
        pins={pinsQuery.data?.items ?? []}
        totalElements={pinsQuery.data?.totalElements ?? null}
        onBoundsChange={handleBoundsChange}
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
