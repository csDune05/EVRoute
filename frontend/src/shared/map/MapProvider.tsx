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
import { geoPointToLatLng } from '@/shared/lib/geo';
import { MapStateContext } from '@/shared/map/mapContext';
import type { GeoPoint } from '@/shared/types/common.types';

export interface MapProviderProps {
  children: ReactNode;
}

export function MapProvider({ children }: MapProviderProps) {
  const { pushToast } = useToast();
  const { requestPosition, isLocating } = useGeolocation();

  const [mapInstance, setMapInstanceState] = useState<LeafletMap | null>(null);
  const [userLocation, setUserLocation] = useState<GeoPoint | null>(null);
  const [viewportBbox, setViewportBbox] = useState<string | null>(null);
  const [viewportCenter, setViewportCenter] = useState<GeoPoint>(HANOI_CENTER);
  const [selectedStationId, setSelectedStationId] = useState<string | null>(null);
  const [isNearbySheetOpen, setIsNearbySheetOpen] = useState(false);
  const [isRoutingMode, setIsRoutingMode] = useState(false);

  const mapRef = useRef<LeafletMap | null>(null);

  const setMapInstance = useCallback((map: LeafletMap | null) => {
    mapRef.current = map;
    setMapInstanceState(map);
  }, []);

  const flyToPoint = useCallback((point: GeoPoint, zoom = HANOI_STATION_FOCUS_ZOOM) => {
    const map = mapRef.current;
    if (!map) {
      return;
    }

    map.flyTo(geoPointToLatLng(point), zoom, {
      animate: true,
      duration: 1.1,
    });
  }, []);

  const requestAndFocusUserLocation = useCallback(async (): Promise<GeoPoint | null> => {
    const point = await requestPosition();
    if (point) {
      setUserLocation(point);
      flyToPoint(point, HANOI_GPS_FOCUS_ZOOM);

      return point;
    }

    pushToast({
      title: 'Không thể xác định vị trí GPS',
      description: 'Bạn có thể cấp quyền định vị trên trình duyệt hoặc tự kéo bản đồ tới khu vực cần tìm.',
      tone: 'warn',
    });

    return null;
  }, [flyToPoint, pushToast, requestPosition]);

  const value = useMemo(
    () => ({
      mapInstance,
      setMapInstance,
      userLocation,
      setUserLocation,
      isLocatingUser: isLocating,
      requestAndFocusUserLocation,
      viewportBbox,
      setViewportBbox,
      viewportCenter,
      setViewportCenter,
      selectedStationId,
      setSelectedStationId,
      isNearbySheetOpen,
      setIsNearbySheetOpen,
      isRoutingMode,
      setIsRoutingMode,
      flyToPoint,
    }),
    [
      mapInstance,
      setMapInstance,
      userLocation,
      isLocating,
      requestAndFocusUserLocation,
      viewportBbox,
      viewportCenter,
      selectedStationId,
      isNearbySheetOpen,
      isRoutingMode,
      flyToPoint,
    ],
  );

  return <MapStateContext.Provider value={value}>{children}</MapStateContext.Provider>;
}
