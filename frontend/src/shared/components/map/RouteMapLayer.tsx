import L from 'leaflet';
import { Fragment, useEffect, useMemo, useRef } from 'react';
import { Marker, Polyline, Tooltip, useMap } from 'react-leaflet';

import { formatDuration, formatSocPercent } from '@/shared/lib/formatters';
import { geoJsonLineToLeafletLatLngs, geoPointToLatLng } from '@/shared/lib/geo';
import { useMapState } from '@/shared/map';

const ROUTE_CASING_COLOR = '#ffffff';
const ROUTE_PRIMARY_COLOR = '#0284c7';
const ROUTE_ALT_LEG_COLOR = '#0d9488';
const ROUTE_SECONDARY_COLOR = '#94a3b8';

const ORIGIN_ICON = L.divIcon({
  className: 'ev-route-origin-marker',
  html: '<div style="width:22px;height:22px;border-radius:9999px;background:#ffffff;border:3px solid #059669;box-shadow:0 2px 8px rgba(15,23,42,0.28);display:flex;align-items:center;justify-content:center;"><span style="width:8px;height:8px;border-radius:9999px;background:#059669;"></span></div>',
  iconSize: [22, 22],
  iconAnchor: [11, 11],
});

const DESTINATION_ICON = L.divIcon({
  className: 'ev-route-dest-marker',
  html: '<svg width="32" height="40" viewBox="0 0 36 44" fill="none" xmlns="http://www.w3.org/2000/svg"><ellipse cx="18" cy="41.2" rx="6" ry="2" fill="rgba(15,23,42,0.22)"/><path d="M18 2C9.7157 2 3 8.7157 3 17C3 26.8 14.9 37.3 17.28 39.32C17.69 39.67 18.31 39.67 18.72 39.32C21.1 37.3 33 26.8 33 17C33 8.7157 26.2843 2 18 2Z" fill="#0284c7" stroke="#ffffff" stroke-width="2.4"/><circle cx="18" cy="17" r="5" fill="#ffffff"/></svg>',
  iconSize: [32, 40],
  iconAnchor: [16, 38],
});

function createRankMarkerIcon(rank: number, isSelected: boolean): L.DivIcon {
  const fill = isSelected ? '#059669' : '#ffffff';
  const stroke = isSelected ? '#ffffff' : '#0f172a';
  const textColor = isSelected ? '#ffffff' : '#0f172a';
  const size = isSelected ? 34 : 28;
  const anchor = size / 2;

  return L.divIcon({
    className: 'ev-rank-pin-marker',
    html: `<div style="width:${size}px;height:${size}px;border-radius:9999px;background:${fill};border:2.5px solid ${stroke};color:${textColor};font-weight:700;font-size:${isSelected ? 13 : 12}px;display:flex;align-items:center;justify-content:center;box-shadow:0 3px 10px rgba(15,23,42,0.26);">${rank}</div>`,
    iconSize: [size, size],
    iconAnchor: [anchor, anchor],
  });
}

function createChargingStopMarkerIcon(stopOrder: number): L.DivIcon {
  return L.divIcon({
    className: 'ev-charging-stop-marker',
    html: `<div style="display:flex;align-items:center;justify-content:center;gap:2px;height:30px;padding:0 9px;border-radius:9999px;background:#059669;border:2.5px solid #ffffff;color:#ffffff;font-weight:700;font-size:12px;box-shadow:0 3px 10px rgba(15,23,42,0.3);white-space:nowrap;"><svg width="11" height="11" viewBox="0 0 24 24" fill="#fde047" stroke="#fde047" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polygon points="13 2 3 14 12 14 11 22 21 10 12 10 13 2"/></svg><span>${stopOrder}</span></div>`,
    iconSize: [40, 30],
    iconAnchor: [20, 15],
  });
}

export function RouteMapLayer() {
  const map = useMap();
  const { routeOverlay, setSelectedRankedStationId, setSelectedStationId } = useMapState();

  const primaryPositions = useMemo(
    () => geoJsonLineToLeafletLatLngs(routeOverlay?.primaryLine),
    [routeOverlay?.primaryLine],
  );

  const secondaryPolylines = useMemo(
    () =>
      (routeOverlay?.secondaryLines ?? [])
        .map((line) => ({
          id: line.id,
          rank: line.rank,
          positions: geoJsonLineToLeafletLatLngs(line.geometry),
        }))
        .filter((line) => line.positions.length > 0),
    [routeOverlay?.secondaryLines],
  );

  const tripLegPolylines = useMemo(
    () =>
      (routeOverlay?.tripLegs ?? [])
        .map((leg) => ({
          legIndex: leg.legIndex,
          positions: geoJsonLineToLeafletLatLngs(leg.geometry),
        }))
        .filter((leg) => leg.positions.length > 0),
    [routeOverlay?.tripLegs],
  );

  const fitVersion = routeOverlay?.fitVersion ?? 0;
  const lastFittedVersionRef = useRef<number>(0);
  const lastSelectedRankedIdRef = useRef<string | null>(null);

  useEffect(() => {
    if (!routeOverlay) {
      lastFittedVersionRef.current = 0;
      lastSelectedRankedIdRef.current = null;

      return;
    }

    const selectedMarker = routeOverlay.rankedMarkers.find((marker) => marker.isSelected) ?? null;

    if (fitVersion === 0) {
      lastFittedVersionRef.current = 0;
      lastSelectedRankedIdRef.current = selectedMarker?.id ?? null;

      return;
    }

    if (fitVersion !== lastFittedVersionRef.current) {
      lastFittedVersionRef.current = fitVersion;
      lastSelectedRankedIdRef.current = selectedMarker?.id ?? null;

      const points: [number, number][] = [];

      for (const coord of primaryPositions) {
        points.push(coord);
      }

      for (const leg of tripLegPolylines) {
        for (const coord of leg.positions) {
          points.push(coord);
        }
      }

      if (routeOverlay.origin) {
        points.push(geoPointToLatLng(routeOverlay.origin));
      }

      if (routeOverlay.destination) {
        points.push(geoPointToLatLng(routeOverlay.destination));
      }

      for (const marker of routeOverlay.rankedMarkers) {
        points.push(geoPointToLatLng(marker.location));
      }

      for (const stop of routeOverlay.chargingStopMarkers ?? []) {
        points.push(geoPointToLatLng(stop.location));
      }

      if (points.length < 2) {
        return;
      }

      const bounds = L.latLngBounds(points);
      const isDesktop = map.getSize().x >= 1024;

      map.fitBounds(bounds, {
        paddingTopLeft: isDesktop ? [450, 56] : [24, 160],
        paddingBottomRight: isDesktop ? [56, 56] : [24, 290],
        maxZoom: 16,
        animate: true,
        duration: 0.65,
      });

      return;
    }

    if (selectedMarker && selectedMarker.id !== lastSelectedRankedIdRef.current) {
      lastSelectedRankedIdRef.current = selectedMarker.id;

      const markerLatLng = L.latLng(
        selectedMarker.location.latitude,
        selectedMarker.location.longitude,
      );

      // Giữ nguyên mức zoom & vị trí bản đồ nếu trạm đang nằm trong khung nhìn hiện tại.
      // Chỉ lia nhẹ (panTo, không đổi zoom) khi trạm nằm ngoài tầm nhìn.
      if (!map.getBounds().contains(markerLatLng)) {
        map.panTo(markerLatLng, {
          animate: true,
          duration: 0.45,
        });
      }
    }
  }, [fitVersion, map, primaryPositions, routeOverlay, tripLegPolylines]);

  if (!routeOverlay) {
    return null;
  }

  return (
    <>
      {secondaryPolylines.map((line) => (
        <Polyline
          key={`secondary-${line.id}`}
          positions={line.positions}
          pathOptions={{
            color: ROUTE_SECONDARY_COLOR,
            weight: 3.5,
            opacity: 0.82,
            dashArray: '6, 8',
            lineCap: 'round',
            lineJoin: 'round',
          }}
          eventHandlers={{
            click: (event) => {
              L.DomEvent.stopPropagation(event);
              setSelectedStationId(null);
              setSelectedRankedStationId(line.id);
            },
          }}
        />
      ))}

      {tripLegPolylines.map((leg) => (
        <Fragment key={`trip-leg-${leg.legIndex}`}>
          <Polyline
            positions={leg.positions}
            pathOptions={{
              color: ROUTE_CASING_COLOR,
              weight: 8,
              opacity: 0.95,
              lineCap: 'round',
              lineJoin: 'round',
            }}
            interactive={false}
          />
          <Polyline
            positions={leg.positions}
            pathOptions={{
              color: leg.legIndex % 2 === 1 ? ROUTE_PRIMARY_COLOR : ROUTE_ALT_LEG_COLOR,
              weight: 5,
              opacity: 0.95,
              lineCap: 'round',
              lineJoin: 'round',
            }}
            interactive={false}
          />
        </Fragment>
      ))}

      {primaryPositions.length > 0 && (
        <>
          <Polyline
            positions={primaryPositions}
            pathOptions={{
              color: ROUTE_CASING_COLOR,
              weight: 8,
              opacity: 0.95,
              lineCap: 'round',
              lineJoin: 'round',
            }}
            interactive={false}
          />
          <Polyline
            positions={primaryPositions}
            pathOptions={{
              color: ROUTE_PRIMARY_COLOR,
              weight: 5,
              opacity: 0.95,
              lineCap: 'round',
              lineJoin: 'round',
            }}
            interactive={false}
          />
        </>
      )}

      {routeOverlay.origin && (
        <Marker
          position={geoPointToLatLng(routeOverlay.origin)}
          icon={ORIGIN_ICON}
          zIndexOffset={920}
        >
          <Tooltip direction="top" offset={[0, -10]} opacity={0.96}>
            <span className="text-xs font-semibold text-ink-primary">
              Xuất phát: {routeOverlay.origin.label}
            </span>
          </Tooltip>
        </Marker>
      )}

      {routeOverlay.destination && routeOverlay.rankedMarkers.length === 0 && (
        <Marker
          position={geoPointToLatLng(routeOverlay.destination)}
          icon={DESTINATION_ICON}
          zIndexOffset={940}
        >
          <Tooltip direction="top" offset={[0, -34]} opacity={0.96}>
            <span className="text-xs font-semibold text-ink-primary">
              Đích đến: {routeOverlay.destination.label}
            </span>
          </Tooltip>
        </Marker>
      )}

      {(routeOverlay.chargingStopMarkers ?? []).map((stop) => (
        <Marker
          key={`charging-stop-${stop.stopOrder}-${stop.stationId}`}
          position={geoPointToLatLng(stop.location)}
          icon={createChargingStopMarkerIcon(stop.stopOrder)}
          zIndexOffset={970}
          eventHandlers={{
            click: (event) => {
              L.DomEvent.stopPropagation(event);
              setSelectedStationId(stop.stationId);
            },
          }}
        >
          <Tooltip direction="top" offset={[0, -16]} opacity={0.96}>
            <div className="max-w-[220px] space-y-0.5">
              <p className="truncate text-xs font-semibold text-ink-primary">
                Trạm dừng #{stop.stopOrder} · {stop.name}
              </p>
              <p className="text-[11px] font-medium text-brand tabular-nums">
                Pin {formatSocPercent(stop.arrivalSocPercent)} →{' '}
                {formatSocPercent(stop.targetSocPercent)} · Sạc{' '}
                {formatDuration(stop.estimatedChargingSeconds)}
              </p>
            </div>
          </Tooltip>
        </Marker>
      ))}

      {routeOverlay.rankedMarkers.map((marker) => (
        <Marker
          key={`ranked-${marker.id}`}
          position={geoPointToLatLng(marker.location)}
          icon={createRankMarkerIcon(marker.rank, marker.isSelected)}
          zIndexOffset={marker.isSelected ? 960 : 930}
          eventHandlers={{
            click: (event) => {
              L.DomEvent.stopPropagation(event);
              setSelectedStationId(null);
              setSelectedRankedStationId(marker.id);
            },
          }}
        >
          <Tooltip direction="top" offset={[0, -16]} opacity={0.96}>
            <span className="block max-w-[200px] truncate text-xs font-semibold text-ink-primary">
              #{marker.rank} · {marker.name}
            </span>
          </Tooltip>
        </Marker>
      ))}
    </>
  );
}
