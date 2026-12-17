import { useCallback, useMemo, useState } from 'react';
import type { ReactNode } from 'react';

import { EMPTY_STATION_FILTERS } from '@/features/stations/api/stationQueryParams';
import { StationFilterContext } from '@/features/stations/context/stationFilterContext';
import type { StationFilterState } from '@/features/stations/types/station.types';

export interface StationFilterProviderProps {
  children: ReactNode;
}

export function StationFilterProvider({ children }: StationFilterProviderProps) {
  const [filters, setFilters] = useState<StationFilterState>(EMPTY_STATION_FILTERS);

  const resetFilters = useCallback(() => {
    setFilters(EMPTY_STATION_FILTERS);
  }, []);

  const value = useMemo(
    () => ({
      filters,
      setFilters,
      resetFilters,
    }),
    [filters, resetFilters],
  );

  return <StationFilterContext.Provider value={value}>{children}</StationFilterContext.Provider>;
}
