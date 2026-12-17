import { createContext, useContext } from 'react';

import type { StationFilterState } from '@/features/stations/types/station.types';

export interface StationFilterContextValue {
  filters: StationFilterState;
  setFilters: (
    updater: StationFilterState | ((prev: StationFilterState) => StationFilterState),
  ) => void;
  resetFilters: () => void;
}

export const StationFilterContext = createContext<StationFilterContextValue | null>(null);

export function useStationFilters(): StationFilterContextValue {
  const context = useContext(StationFilterContext);
  if (!context) {
    throw new Error('useStationFilters phải được sử dụng bên trong StationFilterProvider.');
  }

  return context;
}
