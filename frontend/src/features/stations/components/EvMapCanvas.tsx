import L from 'leaflet';
import { MapPin, X } from 'lucide-react';
import { useEffect, useMemo, useRef } from 'react';
import { MapContainer, Marker, Popup, TileLayer, useMap, useMapEvents } from 'react-leaflet';

import { MapControls } from '@/features/stations/components/MapControls';
import { StationPinsLayer } from '@/features/stations/components/StationPinsLayer';
import type { StationMapPin } from '@/features/stations/types/station.types';
import {
  OpeningStatusBadge,
  PowerBadge,
  ServiceTypeChips,
  StationStatusBadge,
} from '@/shared/components/domain';
import {
  HANOI_CENTER,
  HANOI_DEFAULT_ZOOM,
  HANOI_GPS_FOCUS_ZOOM,
  HANOI_MAX_ZOOM,
  HANOI_MIN_ZOOM,
  HANOI_STATION_FOCUS_ZOOM,
  MAP_TILE_ATTRIBUTION,
  MAP_TILE_URL,
} from '@/shared/constants/hanoiMap';
import { cn } from '@/shared/lib/cn';
import {
  formatCoords,
  geoPointToLatLng,
  latLngToGeoPoint,
  leafletBoundsToBboxParam,
} from '@/shared/lib/geo';
import { useMapState } from '@/shared/map';

const USER_LOCATION_ICON = L.divIcon({
  className: 'ev-user-location-marker',
  html: '<div class="ev-gps-dot-wrapper"><span class="ev-gps-pulse-ring"></span><span class="ev-gps-dot-core"></span></div>',
  iconSize: [20, 20],
  iconAnchor: [10, 10],
});

interface MapControllerProps {
  onBoundsChange: (bbox: string) => void;
}

function MapController({ onBoundsChange }: MapControllerProps) {
  const map = useMap();
  const {
    setMapInstance,
    setUserLocation,
    setViewportCenter,
    setSelectedStationId,
  } = useMapState();
  const hasAttemptedInitialGpsRef = useRef(false);

  useEffect(() => {
    setMapInstance(map);
    onBoundsChange(leafletBoundsToBboxParam(map.getBounds()));
    const center = map.getCenter();
    setViewportCenter(latLngToGeoPoint(center.lat, center.lng));

    return () => {
      setMapInstance(null);
    };
  }, [map, onBoundsChange, setMapInstance, setViewportCenter]);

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
          duration: 1.2,
        });
      },
      () => {
        // Keep default Hanoi center silently if permission is denied or unavailable.
      },
      {
        enableHighAccuracy: true,
        timeout: 6_000,
        maximumAge: 60_000,
      },
    );
  }, [map, setUserLocation]);

  useMapEvents({
    moveend: () => {
      onBoundsChange(leafletBoundsToBboxParam(map.getBounds()));
      const center = map.getCenter();
      setViewportCenter(latLngToGeoPoint(center.lat, center.lng));
    },
    zoomend: () => {
      onBoundsChange(leafletBoundsToBboxParam(map.getBounds()));
      const center = map.getCenter();
      setViewportCenter(latLngToGeoPoint(center.lat, center.lng));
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
  onBoundsChange: (bbox: string) => void;
}

export function EvMapCanvas({ pins, totalElements, onBoundsChange }: EvMapCanvasProps) {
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

  const handleSelectPin = (pin: StationMapPin) => {
    setSelectedStationId(pin.id);
    const currentZoom = mapInstance?.getZoom() ?? HANOI_DEFAULT_ZOOM;
    const targetZoom = Math.max(currentZoom, HANOI_STATION_FOCUS_ZOOM - 1);
    flyToPoint(pin.location, targetZoom);
  };

  return (
    <div className="relative isolate h-full w-full overflow-hidden">
      <MapContainer
        center={geoPointToLatLng(HANOI_CENTER)}
        zoom={HANOI_DEFAULT_ZOOM}
        minZoom={HANOI_MIN_ZOOM}
        maxZoom={HANOI_MAX_ZOOM}
        preferCanvas
        zoomControl={false}
        className="h-full w-full z-0"
      >
        <TileLayer url={MAP_TILE_URL} attribution={MAP_TILE_ATTRIBUTION} />

        <MapController onBoundsChange={onBoundsChange} />

        {userLocation && (
          <Marker position={geoPointToLatLng(userLocation)} icon={USER_LOCATION_ICON}>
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

      {selectedPin && !isNearbySheetOpen && (
        <div
          className={cn(
            'absolute left-3 right-16 bottom-20 lg:left-4 lg:right-auto lg:bottom-6 lg:w-96 z-20',
            'pb-[env(safe-area-inset-bottom)] lg:pb-0',
          )}
        >
          <div className="rounded-2xl border border-border/80 bg-surface/95 p-3.5 shadow-xl backdrop-blur-md space-y-2.5">
            <div className="flex items-start justify-between gap-2">
              <div className="flex items-start gap-2.5 min-w-0">
                <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-brand-soft text-brand mt-0.5">
                  <MapPin className="h-4.5 w-4.5" aria-hidden="true" />
                </span>
                <div className="min-w-0">
                  <h3 className="text-sm font-semibold text-ink-primary leading-snug line-clamp-2">
                    {selectedPin.name}
                  </h3>
                  <p className="mt-0.5 text-[11px] font-mono tabular-nums text-ink-muted">
                    {formatCoords(selectedPin.location)}
                  </p>
                </div>
              </div>

              <button
                type="button"
                onClick={() => setSelectedStationId(null)}
                aria-label="Đóng thẻ trạm đang chọn"
                className="inline-flex h-9 w-9 shrink-0 items-center justify-center rounded-xl text-ink-muted hover:bg-surface-subtle hover:text-ink-primary cursor-pointer"
              >
                <X className="h-4 w-4" aria-hidden="true" />
              </button>
            </div>

            <ServiceTypeChips serviceTypes={selectedPin.serviceTypes} />

            <div className="flex flex-wrap items-center gap-1.5">
              <StationStatusBadge status={selectedPin.status} />
              <OpeningStatusBadge status={selectedPin.openingStatus} />
              <PowerBadge powerKw={selectedPin.maximumPowerKw} />
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
