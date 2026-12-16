import type { Map as LeafletMap } from 'leaflet';
import { useCallback, useMemo, useRef, useState } from 'react';
import type { ReactNode } from 'react';

import {
  HANOI_CENTER,
  HANOI_GPS_FOCUS_ZOOM,
  HANOI_STATION_FOCUS_ZOOM,
} from '@/shared/constants/hanoiMap';
import { useToast } from '@/shared/hooks/toastContext';
import { useGeolocation } from '@/shared/hooks/useGeolocation';
import { geoPointToLatLng, latLngToGeoPoint } from '@/shared/lib/geo';
import { MapStateContext } from '@/shared/map/mapContext';
import type {
  ActiveRouteOverlay,
  AiStationHighlightState,
  FlyToPointOptions,
  MapLocationPoint,
  MapPickTarget,
  RoutingModeTab,
} from '@/shared/map/mapContext';
import type { GeoPoint } from '@/shared/types/common.types';

export interface MapProviderProps {
  children: ReactNode;
}

export function MapProvider({ children }: MapProviderProps) {
  const { pushToast } = useToast();
  const { requestPosition, isLocating } = useGeolocation();

  const [mapInstance, setMapInstanceState] = useState<LeafletMap | null>(null);
  const [userLocation, setUserLocationState] = useState<GeoPoint | null>(null);
  const [selectedStationId, setSelectedStationId] = useState<string | null>(null);
  const [isNearbySheetOpen, setIsNearbySheetOpen] = useState(false);
  const [isRoutingMode, setIsRoutingMode] = useState(false);
  const [routingTab, setRoutingTab] = useState<RoutingModeTab>('point-to-point');
  const [routingOrigin, setRoutingOrigin] = useState<MapLocationPoint | null>(null);
  const [routingDestination, setRoutingDestination] = useState<MapLocationPoint | null>(null);
  const [mapPickTarget, setMapPickTarget] = useState<MapPickTarget>(null);
  const [routeOverlay, setRouteOverlay] = useState<ActiveRouteOverlay | null>(null);
  const [selectedRankedStationId, setSelectedRankedStationId] = useState<string | null>(null);
  const [aiHighlight, setAiHighlight] = useState<AiStationHighlightState | null>(null);

  const mapRef = useRef<LeafletMap | null>(null);
  const userLocationRef = useRef<GeoPoint | null>(null);

  const setMapInstance = useCallback((map: LeafletMap | null) => {
    mapRef.current = map;
    setMapInstanceState(map);
  }, []);

  const setUserLocation = useCallback((point: GeoPoint | null) => {
    userLocationRef.current = point;
    setUserLocationState(point);
  }, []);

  const getViewportCenter = useCallback((): GeoPoint => {
    const map = mapRef.current;
    if (!map) {
      return HANOI_CENTER;
    }

    const center = map.getCenter();

    return latLngToGeoPoint(center.lat, center.lng);
  }, []);

  const flyToPoint = useCallback(
    (point: GeoPoint, zoomOrOptions?: number | FlyToPointOptions) => {
      const map = mapRef.current;
      if (!map) {
        return;
      }

      const zoom =
        typeof zoomOrOptions === 'number'
          ? zoomOrOptions
          : (zoomOrOptions?.zoom ?? HANOI_STATION_FOCUS_ZOOM);
      const offsetY = typeof zoomOrOptions === 'object' ? (zoomOrOptions.offsetY ?? 0) : 0;

      const rawLatLng = geoPointToLatLng(point);
      const targetLatLng: [number, number] =
        offsetY !== 0
          ? (() => {
              const projected = map.project(rawLatLng, zoom);
              const shifted = map.unproject([projected.x, projected.y + offsetY], zoom);

              return [shifted.lat, shifted.lng];
            })()
          : rawLatLng;

      const currentZoom = map.getZoom();

      if (currentZoom === zoom) {
        map.panTo(targetLatLng, {
          animate: true,
          duration: 0.75,
          easeLinearity: 0.25,
        });

        return;
      }

      map.flyTo(targetLatLng, zoom, {
        animate: true,
        duration: 0.9,
        easeLinearity: 0.25,
      });
    },
    [],
  );

  const requestAndFocusUserLocation = useCallback(async (): Promise<GeoPoint | null> => {
    const knownLocation = userLocationRef.current;

    if (knownLocation) {
      flyToPoint(knownLocation, HANOI_GPS_FOCUS_ZOOM);

      if (typeof navigator !== 'undefined' && navigator.geolocation) {
        navigator.geolocation.getCurrentPosition(
          (pos) => {
            const refreshed = latLngToGeoPoint(pos.coords.latitude, pos.coords.longitude);
            setUserLocation(refreshed);
          },
          () => {
            // Silent background refresh failure keeps last known position.
          },
          { enableHighAccuracy: false, timeout: 4_000, maximumAge: 60_000 },
        );
      }

      return knownLocation;
    }

    const point = await requestPosition();
    if (point) {
      setUserLocation(point);
      flyToPoint(point, HANOI_GPS_FOCUS_ZOOM);

      return point;
    }

    pushToast({
      title: 'Không thể xác định vị trí GPS',
      description:
        'Bạn có thể cấp quyền định vị trên trình duyệt hoặc tự kéo bản đồ tới khu vực cần tìm.',
      tone: 'warn',
    });

    return null;
  }, [flyToPoint, pushToast, requestPosition, setUserLocation]);

  const startDirectionsToStation = useCallback(
    (destination: MapLocationPoint) => {
      const currentGps = userLocationRef.current;
      const defaultOrigin: MapLocationPoint = currentGps
        ? { ...currentGps, label: 'Vị trí hiện tại của bạn' }
        : { ...HANOI_CENTER, label: 'Trung tâm Hà Nội' };

      setSelectedStationId(null);
      setIsNearbySheetOpen(false);
      setMapPickTarget(null);
      setSelectedRankedStationId(null);
      setRoutingOrigin((prev) => prev ?? defaultOrigin);
      setRoutingDestination(destination);
      setRoutingTab('point-to-point');
      setIsRoutingMode(true);
    },
    [],
  );

  const openRoutingWorkspace = useCallback(
    (tab: RoutingModeTab = 'point-to-point') => {
      const currentGps = userLocationRef.current;
      const fallbackOrigin: MapLocationPoint = currentGps
        ? { ...currentGps, label: 'Vị trí hiện tại của bạn' }
        : { ...getViewportCenter(), label: 'Tâm bản đồ hiện tại' };

      setSelectedStationId(null);
      setIsNearbySheetOpen(false);
      setMapPickTarget(null);
      setRoutingOrigin((prev) => prev ?? fallbackOrigin);
      setRoutingTab(tab);
      setIsRoutingMode(true);
    },
    [getViewportCenter],
  );

  const exitRoutingMode = useCallback(() => {
    setIsRoutingMode(false);
    setMapPickTarget(null);
    setRouteOverlay(null);
    setSelectedRankedStationId(null);
  }, []);

  const setAiHighlightFilterOnly = useCallback((filterOnly: boolean) => {
    setAiHighlight((prev) => (prev ? { ...prev, filterOnly } : null));
  }, []);

  const clearAiHighlight = useCallback(() => {
    setAiHighlight(null);
  }, []);

  const value = useMemo(
    () => ({
      mapInstance,
      setMapInstance,
      userLocation,
      setUserLocation,
      isLocatingUser: isLocating,
      requestAndFocusUserLocation,
      getViewportCenter,
      selectedStationId,
      setSelectedStationId,
      isNearbySheetOpen,
      setIsNearbySheetOpen,
      isRoutingMode,
      setIsRoutingMode,
      routingTab,
      setRoutingTab,
      routingOrigin,
      setRoutingOrigin,
      routingDestination,
      setRoutingDestination,
      mapPickTarget,
      setMapPickTarget,
      routeOverlay,
      setRouteOverlay,
      selectedRankedStationId,
      setSelectedRankedStationId,
      aiHighlight,
      setAiHighlight,
      setAiHighlightFilterOnly,
      clearAiHighlight,
      startDirectionsToStation,
      openRoutingWorkspace,
      exitRoutingMode,
      flyToPoint,
    }),
    [
      mapInstance,
      setMapInstance,
      userLocation,
      setUserLocation,
      isLocating,
      requestAndFocusUserLocation,
      getViewportCenter,
      selectedStationId,
      isNearbySheetOpen,
      isRoutingMode,
      routingTab,
      routingOrigin,
      routingDestination,
      mapPickTarget,
      routeOverlay,
      selectedRankedStationId,
      aiHighlight,
      setAiHighlightFilterOnly,
      clearAiHighlight,
      startDirectionsToStation,
      openRoutingWorkspace,
      exitRoutingMode,
      flyToPoint,
    ],
  );

  return <MapStateContext.Provider value={value}>{children}</MapStateContext.Provider>;
}
