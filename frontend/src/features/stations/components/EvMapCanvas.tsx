import L from 'leaflet';
import { Crosshair, Filter, Sparkles, X } from 'lucide-react';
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
import { AiHighlightLayer } from '@/shared/components/map/AiHighlightLayer';
import { RouteMapLayer } from '@/shared/components/map/RouteMapLayer';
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
import { cn } from '@/shared/lib/cn';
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
  onViewportBoxChanged?: (box: GeoBoundingBox) => void;
}

function MapController({
  isPinsTruncated,
  onViewportBboxNeeded,
  onViewportBoxChanged,
}: MapControllerProps) {
  const map = useMap();
  const {
    setMapInstance,
    setUserLocation,
    setSelectedStationId,
    mapPickTarget,
    setMapPickTarget,
    setRoutingOrigin,
    setRoutingDestination,
  } = useMapState();

  const hasAttemptedInitialGpsRef = useRef(false);
  const coveredBoxRef = useRef<GeoBoundingBox | null>(null);
  const isTruncatedRef = useRef(isPinsTruncated);

  useEffect(() => {
    isTruncatedRef.current = isPinsTruncated;
  }, [isPinsTruncated]);

  const syncViewportBounds = useCallback(
    (forceImmediate = false) => {
      const currentBox = latLngBoundsToBox(map.getBounds());
      onViewportBoxChanged?.(currentBox);

      const coveredBox = coveredBoxRef.current;

      if (
        !forceImmediate &&
        coveredBox &&
        !isTruncatedRef.current &&
        isBoxContainedIn(currentBox, coveredBox)
      ) {
        return;
      }

      const nextBufferedBox = expandAndClampViewportBox(currentBox);
      coveredBoxRef.current = nextBufferedBox;
      onViewportBboxNeeded(formatBoxToBboxParam(nextBufferedBox), forceImmediate);
    },
    [map, onViewportBboxNeeded, onViewportBoxChanged],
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
    click: (event) => {
      if (mapPickTarget) {
        const picked = latLngToGeoPoint(event.latlng.lat, event.latlng.lng);
        const location = {
          ...picked,
          label: `Điểm đã chọn (${picked.latitude.toFixed(4)}, ${picked.longitude.toFixed(4)})`,
        };

        if (mapPickTarget === 'ORIGIN') {
          setRoutingOrigin(location);
        } else {
          setRoutingDestination(location);
        }

        setMapPickTarget(null);

        return;
      }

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
  onViewportBoxChanged?: (box: GeoBoundingBox) => void;
}

export function EvMapCanvas({
  pins,
  totalElements,
  isPinsTruncated,
  onViewportBboxNeeded,
  onViewportBoxChanged,
}: EvMapCanvasProps) {
  const {
    userLocation,
    isLocatingUser,
    requestAndFocusUserLocation,
    selectedStationId,
    setSelectedStationId,
    isNearbySheetOpen,
    setIsNearbySheetOpen,
    isRoutingMode,
    mapPickTarget,
    setMapPickTarget,
    setRoutingOrigin,
    setRoutingDestination,
    flyToPoint,
    mapInstance,
    aiHighlight,
    setAiHighlightFilterOnly,
    clearAiHighlight,
  } = useMapState();

  const selectedPin = useMemo(
    () => pins.find((pin) => pin.id === selectedStationId) ?? null,
    [pins, selectedStationId],
  );

  const handleSelectPin = useCallback(
    (pin: StationMapPin) => {
      if (mapPickTarget) {
        const picked = {
          latitude: pin.location.latitude,
          longitude: pin.location.longitude,
          label: pin.name,
          stationId: pin.id,
        };
        if (mapPickTarget === 'ORIGIN') {
          setRoutingOrigin(picked);
        } else {
          setRoutingDestination(picked);
        }
        setMapPickTarget(null);

        return;
      }

      setSelectedStationId(pin.id);

      if (isRoutingMode) {
        return;
      }

      const currentZoom = mapInstance?.getZoom() ?? HANOI_DEFAULT_ZOOM;
      const targetZoom = Math.min(
        HANOI_MAX_ZOOM,
        Math.max(currentZoom, HANOI_STATION_FOCUS_ZOOM - 1),
      );
      const containerWidth = mapInstance?.getSize().x ?? 0;
      const isMobileViewport = containerWidth > 0 && containerWidth < 1024;
      flyToPoint(pin.location, {
        zoom: targetZoom,
        offsetY: isMobileViewport ? 95 : 0,
      });
    },
    [
      flyToPoint,
      isRoutingMode,
      mapInstance,
      mapPickTarget,
      setMapPickTarget,
      setRoutingDestination,
      setRoutingOrigin,
      setSelectedStationId,
    ],
  );

  return (
    <div
      className={cn(
        'relative isolate h-full w-full overflow-hidden',
        mapPickTarget && 'cursor-crosshair',
      )}
    >
      <MapContainer
        center={geoPointToLatLng(HANOI_CENTER)}
        zoom={HANOI_DEFAULT_ZOOM}
        minZoom={HANOI_MIN_ZOOM}
        maxZoom={HANOI_MAX_ZOOM}
        zoomControl={false}
        wheelPxPerZoomLevel={110}
        inertiaDeceleration={2600}
        className={cn('h-full w-full z-0', mapPickTarget && '!cursor-crosshair')}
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
          onViewportBoxChanged={onViewportBoxChanged}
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

        <AiHighlightLayer />

        <RouteMapLayer />
      </MapContainer>

      {aiHighlight && aiHighlight.stations.length > 0 && !mapPickTarget && (
        <div
          className={cn(
            'pointer-events-none absolute inset-x-3 z-25 flex justify-center',
            isRoutingMode
              ? 'top-3 lg:top-auto lg:bottom-5'
              : 'top-[164px] lg:top-auto lg:bottom-5',
          )}
        >
          <div className="pointer-events-auto flex w-full max-w-[460px] flex-col gap-2 rounded-2xl border border-violet-300/90 bg-surface/95 px-3 py-2.5 shadow-lg backdrop-blur-md sm:w-auto sm:max-w-[580px] sm:flex-row sm:items-center sm:justify-between sm:py-2">
            <div className="flex min-w-0 items-start justify-between gap-2 sm:flex-1 sm:items-center">
              <div className="flex min-w-0 flex-1 items-start gap-1.5 text-xs font-semibold text-violet-700 sm:items-center">
                <Sparkles className="mt-0.5 h-3.5 w-3.5 shrink-0 sm:mt-0" aria-hidden="true" />
                <span className="leading-snug sm:truncate">{aiHighlight.title}</span>
              </div>

              <button
                type="button"
                onClick={clearAiHighlight}
                aria-label="Tắt hiển thị trạm AI gợi ý"
                title="Đóng và hiện lại toàn bộ bản đồ"
                className="inline-flex h-7 w-7 shrink-0 items-center justify-center rounded-xl border border-violet-200/80 bg-surface text-ink-secondary hover:bg-violet-50 hover:text-violet-700 cursor-pointer sm:hidden"
              >
                <X className="h-3.5 w-3.5" aria-hidden="true" />
              </button>
            </div>

            <div className="flex shrink-0 items-center justify-between gap-2 sm:justify-end">
              <span className="rounded-full bg-violet-100 px-2 py-0.5 text-[11px] font-bold text-violet-800 shrink-0 whitespace-nowrap">
                {aiHighlight.stations.length} trạm gợi ý
              </span>

              <div className="flex items-center gap-1.5">
                <button
                  type="button"
                  onClick={() => setAiHighlightFilterOnly(!aiHighlight.filterOnly)}
                  className={cn(
                    'inline-flex h-7 items-center gap-1 rounded-xl border px-2.5 text-[11px] font-semibold transition-colors cursor-pointer whitespace-nowrap',
                    aiHighlight.filterOnly
                      ? 'border-violet-600 bg-violet-600 text-white hover:bg-violet-700'
                      : 'border-violet-200 bg-violet-50 text-violet-700 hover:bg-violet-100',
                  )}
                >
                  <Filter className="h-3 w-3 shrink-0" aria-hidden="true" />
                  <span>
                    {aiHighlight.filterOnly ? 'Đang chỉ hiện trạm AI' : 'Chỉ hiện các trạm này'}
                  </span>
                </button>

                <button
                  type="button"
                  onClick={clearAiHighlight}
                  aria-label="Tắt hiển thị trạm AI gợi ý"
                  title="Đóng và hiện lại toàn bộ bản đồ"
                  className="hidden sm:inline-flex h-7 w-7 shrink-0 items-center justify-center rounded-xl border border-violet-200/80 bg-surface text-ink-secondary hover:bg-violet-50 hover:text-violet-700 cursor-pointer"
                >
                  <X className="h-3.5 w-3.5" aria-hidden="true" />
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {mapPickTarget && (
        <div className="pointer-events-none fixed top-4 inset-x-3 z-40 flex justify-center">
          <div className="pointer-events-auto flex items-center gap-3 rounded-2xl border border-ink-primary/15 bg-ink-primary px-4 py-2.5 text-surface shadow-xl">
            <span className="flex h-8 w-8 shrink-0 items-center justify-center rounded-xl bg-surface/15 text-brand-soft">
              <Crosshair className="h-4.5 w-4.5" aria-hidden="true" />
            </span>
            <p className="text-xs sm:text-sm font-medium">
              Chạm bản đồ hoặc một trạm sạc để chọn{' '}
              <strong className="font-semibold text-brand-soft">
                {mapPickTarget === 'ORIGIN' ? 'điểm xuất phát' : 'điểm đích đến'}
              </strong>
            </p>
            <button
              type="button"
              onClick={() => setMapPickTarget(null)}
              aria-label="Hủy chọn điểm trên bản đồ"
              className="inline-flex h-8 items-center gap-1 rounded-xl bg-surface/15 px-2.5 text-xs font-semibold text-surface hover:bg-surface/25 cursor-pointer shrink-0"
            >
              <X className="h-3.5 w-3.5" aria-hidden="true" />
              <span>Hủy</span>
            </button>
          </div>
        </div>
      )}

      <MapControls
        stationCount={totalElements}
        isLocatingUser={isLocatingUser}
        isNearbySheetOpen={isNearbySheetOpen}
        isRoutingMode={isRoutingMode}
        onLocateMe={() => void requestAndFocusUserLocation()}
        onToggleNearbySheet={() => setIsNearbySheetOpen(!isNearbySheetOpen)}
      />

      {selectedStationId && !isNearbySheetOpen && !mapPickTarget && (
        <StationPreviewSheet
          stationId={selectedStationId}
          initialPin={selectedPin}
          isRoutingMode={isRoutingMode}
          onClose={() => setSelectedStationId(null)}
        />
      )}
    </div>
  );
}
