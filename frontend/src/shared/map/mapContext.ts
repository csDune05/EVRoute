import type { Map as LeafletMap } from 'leaflet';
import { createContext, useContext } from 'react';

import type { GeoJsonLineString, GeoPoint } from '@/shared/types/common.types';

export type RoutingModeTab = 'point-to-point' | 'best-station' | 'trip-planner';

export type MapPickTarget = 'ORIGIN' | 'DESTINATION' | null;

export interface MapLocationPoint extends GeoPoint {
  label: string;
  stationId?: string;
}

export interface SecondaryRouteLine {
  id: string;
  rank: number;
  geometry: GeoJsonLineString;
}

export interface RankedRouteMarker {
  id: string;
  rank: number;
  name: string;
  location: GeoPoint;
  isSelected: boolean;
}

export interface TripRouteLegOverlay {
  legIndex: number;
  geometry: GeoJsonLineString;
}

export interface ChargingStopRouteMarker {
  stopOrder: number;
  stationId: string;
  name: string;
  location: GeoPoint;
  arrivalSocPercent: number;
  targetSocPercent: number;
  estimatedChargingSeconds: number;
}

export interface ActiveRouteOverlay {
  origin: MapLocationPoint | null;
  destination: MapLocationPoint | null;
  primaryLine: GeoJsonLineString | null;
  secondaryLines: SecondaryRouteLine[];
  rankedMarkers: RankedRouteMarker[];
  tripLegs?: TripRouteLegOverlay[];
  chargingStopMarkers?: ChargingStopRouteMarker[];
  fitVersion: number;
}

export interface AiHighlightedStation {
  rank: number;
  stationId: string;
  name: string;
  address?: string | null;
  location: GeoPoint;
  maximumPowerKw?: number | null;
  openingStatus?: string | null;
  availabilityState?: string | null;
  totalAvailablePorts?: number | null;
  distanceMeters?: number | null;
  badgeText?: string | null;
}

export interface AiStationHighlightState {
  reason: string;
  title: string;
  stations: AiHighlightedStation[];
  filterOnly: boolean;
  fitVersion: number;
}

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
  routingTab: RoutingModeTab;
  setRoutingTab: (tab: RoutingModeTab) => void;
  routingOrigin: MapLocationPoint | null;
  setRoutingOrigin: (point: MapLocationPoint | null) => void;
  routingDestination: MapLocationPoint | null;
  setRoutingDestination: (point: MapLocationPoint | null) => void;
  mapPickTarget: MapPickTarget;
  setMapPickTarget: (target: MapPickTarget) => void;
  routeOverlay: ActiveRouteOverlay | null;
  setRouteOverlay: (overlay: ActiveRouteOverlay | null) => void;
  selectedRankedStationId: string | null;
  setSelectedRankedStationId: (stationId: string | null) => void;
  aiHighlight: AiStationHighlightState | null;
  setAiHighlight: (highlight: AiStationHighlightState | null) => void;
  setAiHighlightFilterOnly: (filterOnly: boolean) => void;
  clearAiHighlight: () => void;
  startDirectionsToStation: (destination: MapLocationPoint) => void;
  openRoutingWorkspace: (tab?: RoutingModeTab) => void;
  exitRoutingMode: () => void;
  flyToPoint: (point: GeoPoint, zoomOrOptions?: number | FlyToPointOptions) => void;
}

let routeFitSequence = 0;

export function nextRouteFitVersion(): number {
  routeFitSequence += 1;

  return routeFitSequence;
}

export const MapStateContext = createContext<MapStateContextValue | null>(null);

export function useMapState(): MapStateContextValue {
  const context = useContext(MapStateContext);
  if (!context) {
    throw new Error('useMapState phải được sử dụng bên trong MapProvider.');
  }

  return context;
}
