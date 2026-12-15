import type { Map as LeafletMap } from 'leaflet';
import { createContext, useContext } from 'react';

import type { GeoPoint } from '@/shared/types/common.types';

export interface FlyToPointOptions {
  zoom?: number;
  /**
   * Pixel offset applied to the map center (e.g. positive offsetY shifts the
   * map center downward so the target pin appears clearly in the upper visible area).
   */
  offsetY?: number;
}

export interface MapStateContextValue {
  mapInstance: LeafletMap | null;
  setMapInstance: (map: LeafletMap | null) => void;
  userLocation: GeoPoint | null;
  setUserLocation: (point: GeoPoint | null) => void;
  isLocatingUser: boolean;
  requestAndFocusUserLocation: () => Promise<GeoPoint | null>;
  getViewportCenter: () => GeoPoint;
  selectedStationId: string | null;
  setSelectedStationId: (stationId: string | null) => void;
  isNearbySheetOpen: boolean;
  setIsNearbySheetOpen: (open: boolean) => void;
  isRoutingMode: boolean;
  setIsRoutingMode: (active: boolean) => void;
  flyToPoint: (point: GeoPoint, zoomOrOptions?: number | FlyToPointOptions) => void;
}

export const MapStateContext = createContext<MapStateContextValue | null>(null);

export function useMapState(): MapStateContextValue {
  const context = useContext(MapStateContext);
  if (!context) {
    throw new Error('useMapState phải được sử dụng bên trong MapProvider.');
  }

  return context;
}
