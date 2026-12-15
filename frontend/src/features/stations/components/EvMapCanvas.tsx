import L from 'leaflet';
import { useCallback, useEffect, useMemo, useRef } from 'react';
import { MapContainer, Marker, Popup, TileLayer, useMap, useMapEvents } from 'react-leaflet';

import { MapControls } from '@/features/stations/components/MapControls';
import { StationPinsLayer } from '@/features/stations/components/StationPinsLayer';
import { StationPreviewSheet } from '@/features/stations/components/StationPreviewSheet';
import type { StationMapPin } from '@/features/stations/types/station.types';
import {
  expandAndClampViewportBox,
  formatBoxToBboxParam,
  isBoxContainedIn,
  latLngBoundsToBox,
} from '@/features/stations/utils/mapViewportBounds';
import type { GeoBoundingBox } from '@/features/stations/utils/mapViewportBounds';
import {
  HANOI_CENTER,
  HANOI_DEFAULT_ZOOM,
  HANOI_GPS_FOCUS_ZOOM,
  HANOI_MAX_ZOOM,
  HANOI_MIN_ZOOM,
  HANOI_STATION_FOCUS_ZOOM,
  MAP_TILE_ATTRIBUTION,
  MAP_TILE_MAX_NATIVE_ZOOM,
  MAP_TILE_URL,
} from '@/shared/constants/hanoiMap';
import { geoPointToLatLng, latLngToGeoPoint } from '@/shared/lib/geo';
import { useMapState } from '@/shared/map';

const USER_LOCATION_ICON = L.divIcon({
  className: 'ev-user-location-marker',
  html: '<div class="ev-gps-dot-wrapper"><span class="ev-gps-pulse-ring"></span><span class="ev-gps-dot-core"><span class="ev-gps-dot-center"></span></span></div>',
  iconSize: [28, 28],
  iconAnchor: [14, 14],
});

interface MapControllerProps {
  isPinsTruncated: boolean;
  onViewportBboxNeeded: (bbox: string, immediate?: boolean) => void;
}

function MapController({ isPinsTruncated, onViewportBboxNeeded }: MapControllerProps) {
  const map = useMap();
  const { setMapInstance, setUserLocation, setSelectedStationId } = useMapState();
  const hasAttemptedInitialGpsRef = useRef(false);
  const coveredBoxRef = useRef<GeoBoundingBox | null>(null);
  const isTruncatedRef = useRef(isPinsTruncated);

  useEffect(() => {
    isTruncatedRef.current = isPinsTruncated;
  }, [isPinsTruncated]);

  const syncViewportBounds = useCallback(
    (forceImmediate = false) => {
      const currentBox = latLngBoundsToBox(map.getBounds());
      const coveredBox = coveredBoxRef.current;

      // Skip redundant fetches when panning inside the already-fetched buffered Hanoi box.
      if (!forceImmediate && coveredBox && !isTruncatedRef.current && isBoxContainedIn(currentBox, coveredBox)) {
        return;
      }

      const nextBufferedBox = expandAndClampViewportBox(currentBox);
      coveredBoxRef.current = nextBufferedBox;
      onViewportBboxNeeded(formatBoxToBboxParam(nextBufferedBox), forceImmediate);
    },
    [map, onViewportBboxNeeded],
  );

  useEffect(() => {
    setMapInstance(map);
    syncViewportBounds(true);

    return () => {
      setMapInstance(null);
    };
  }, [map, setMapInstance, syncViewportBounds]);

  useEffect(() => {
    if (hasAttemptedInitialGpsRef.current) {
      return;
    }

    hasAttemptedInitialGpsRef.current = true;
    if (typeof navigator === 'undefined' || !navigator.geolocation) {
      return;
    }

    navigator.geolocation.getCurrentPosition(
      (position) => {
        const point = latLngToGeoPoint(position.coords.latitude, position.coords.longitude);
        setUserLocation(point);
        map.flyTo(geoPointToLatLng(point), HANOI_GPS_FOCUS_ZOOM, {
          animate: true,
          duration: 0.9,
          easeLinearity: 0.25,
        });
      },
      () => {
        // Keep default Hanoi center silently if permission is denied or unavailable.
      },
      {
        enableHighAccuracy: false,
        timeout: 4_500,
        maximumAge: 120_000,
      },
    );
  }, [map, setUserLocation]);

  useMapEvents({
    moveend: () => {
      syncViewportBounds(false);
    },
    zoomend: () => {
      syncViewportBounds(false);
    },
    click: () => {
      setSelectedStationId(null);
    },
  });

  return null;
}

export interface EvMapCanvasProps {
  pins: StationMapPin[];
  totalElements: number | null;
  isPinsTruncated: boolean;
  onViewportBboxNeeded: (bbox: string, immediate?: boolean) => void;
}

export function EvMapCanvas({
  pins,
  totalElements,
  isPinsTruncated,
  onViewportBboxNeeded,
}: EvMapCanvasProps) {
  const {
    userLocation,
    isLocatingUser,
    requestAndFocusUserLocation,
    selectedStationId,
    setSelectedStationId,
    isNearbySheetOpen,
    setIsNearbySheetOpen,
    flyToPoint,
    mapInstance,
  } = useMapState();

  const selectedPin = useMemo(
    () => pins.find((pin) => pin.id === selectedStationId) ?? null,
    [pins, selectedStationId],
  );

  const handleSelectPin = useCallback(
    (pin: StationMapPin) => {
      setSelectedStationId(pin.id);
      const currentZoom = mapInstance?.getZoom() ?? HANOI_DEFAULT_ZOOM;
      const targetZoom = Math.min(HANOI_MAX_ZOOM, Math.max(currentZoom, HANOI_STATION_FOCUS_ZOOM - 1));
      const containerWidth = mapInstance?.getSize().x ?? 0;
      const isMobileViewport = containerWidth > 0 && containerWidth < 1024;
      // Shift center downward on mobile so the selected pin always rests cleanly above the bottom card.
      flyToPoint(pin.location, {
        zoom: targetZoom,
        offsetY: isMobileViewport ? 95 : 0,
      });
    },
    [flyToPoint, mapInstance, setSelectedStationId],
  );

  return (
    <div className="relative isolate h-full w-full overflow-hidden">
      <MapContainer
        center={geoPointToLatLng(HANOI_CENTER)}
        zoom={HANOI_DEFAULT_ZOOM}
        minZoom={HANOI_MIN_ZOOM}
        maxZoom={HANOI_MAX_ZOOM}
        preferCanvas
        zoomControl={false}
        wheelPxPerZoomLevel={110}
        inertiaDeceleration={2600}
        className="h-full w-full z-0"
      >
        <TileLayer
          url={MAP_TILE_URL}
          attribution={MAP_TILE_ATTRIBUTION}
          maxNativeZoom={MAP_TILE_MAX_NATIVE_ZOOM}
          maxZoom={HANOI_MAX_ZOOM}
          keepBuffer={4}
          updateWhenZooming={false}
        />

        <MapController
          isPinsTruncated={isPinsTruncated}
          onViewportBboxNeeded={onViewportBboxNeeded}
        />

        {userLocation && (
          <Marker
            position={geoPointToLatLng(userLocation)}
            icon={USER_LOCATION_ICON}
            zIndexOffset={1000}
          >
            <Popup>
              <span className="text-xs font-semibold text-ink-primary">Vị trí của bạn</span>
            </Popup>
          </Marker>
        )}

        <StationPinsLayer
          pins={pins}
          selectedStationId={selectedStationId}
          onSelectPin={handleSelectPin}
        />
      </MapContainer>

      <MapControls
        stationCount={totalElements}
        isLocatingUser={isLocatingUser}
        isNearbySheetOpen={isNearbySheetOpen}
        onLocateMe={() => void requestAndFocusUserLocation()}
        onToggleNearbySheet={() => setIsNearbySheetOpen(!isNearbySheetOpen)}
      />

      {selectedStationId && !isNearbySheetOpen && (
        <StationPreviewSheet
          stationId={selectedStationId}
          initialPin={selectedPin}
          onClose={() => setSelectedStationId(null)}
        />
      )}
    </div>
  );
}
