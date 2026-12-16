import L from 'leaflet';
import { useEffect, useRef } from 'react';
import { Marker, Tooltip, useMap } from 'react-leaflet';

import { geoPointToLatLng } from '@/shared/lib/geo';
import { useMapState } from '@/shared/map';

function createAiHighlightMarkerIcon(rank: number, isSelected: boolean): L.DivIcon {
  const size = isSelected ? 36 : 30;
  const anchor = size / 2;
  const bg = isSelected
    ? 'linear-gradient(135deg,#059669,#0284c7)'
    : 'linear-gradient(135deg,#7c3aed,#4f46e5)';
  const ring = isSelected ? '0 0 0 5px rgba(5,150,105,0.28)' : '0 0 0 4px rgba(124,58,237,0.24)';

  return L.divIcon({
    className: 'ev-ai-highlight-marker',
    html: `<div style="width:${size}px;height:${size}px;border-radius:9999px;background:${bg};border:2.5px solid #ffffff;color:#ffffff;font-weight:800;font-size:${isSelected ? 14 : 12}px;display:flex;align-items:center;justify-content:center;box-shadow:${ring},0 4px 12px rgba(15,23,42,0.3);">${rank}</div>`,
    iconSize: [size, size],
    iconAnchor: [anchor, anchor],
  });
}

export function AiHighlightLayer() {
  const map = useMap();
  const { aiHighlight, selectedStationId, setSelectedStationId, setIsNearbySheetOpen } =
    useMapState();
  const lastFittedVersionRef = useRef<number>(0);

  useEffect(() => {
    if (!aiHighlight || aiHighlight.stations.length === 0) {
      lastFittedVersionRef.current = 0;

      return;
    }

    if (aiHighlight.fitVersion === 0 || aiHighlight.fitVersion === lastFittedVersionRef.current) {
      return;
    }

    lastFittedVersionRef.current = aiHighlight.fitVersion;
    const points = aiHighlight.stations.map((station) => geoPointToLatLng(station.location));

    if (points.length === 1) {
      map.flyTo(points[0], 15, {
        animate: true,
        duration: 0.75,
        easeLinearity: 0.25,
      });

      return;
    }

    const bounds = L.latLngBounds(points);
    const isDesktop = map.getSize().x >= 1024;
    map.fitBounds(bounds, {
      paddingTopLeft: isDesktop ? [80, 96] : [32, 130],
      paddingBottomRight: isDesktop ? [430, 72] : [32, 190],
      maxZoom: 15,
      animate: true,
      duration: 0.7,
    });
  }, [aiHighlight, map]);

  if (!aiHighlight || aiHighlight.stations.length === 0) {
    return null;
  }

  return (
    <>
      {aiHighlight.stations.map((station) => {
        const isSelected = station.stationId === selectedStationId;

        return (
          <Marker
            key={`ai-hl-${station.stationId}`}
            position={geoPointToLatLng(station.location)}
            icon={createAiHighlightMarkerIcon(station.rank, isSelected)}
            zIndexOffset={isSelected ? 960 : 860}
            eventHandlers={{
              click: (event) => {
                L.DomEvent.stopPropagation(event);
                setIsNearbySheetOpen(false);
                setSelectedStationId(station.stationId);
              },
            }}
          >
            <Tooltip direction="top" offset={[0, -16]} opacity={0.98}>
              <div className="space-y-0.5 text-xs">
                <p className="font-bold text-ink-primary">
                  #{station.rank} · {station.name}
                </p>
                {station.badgeText && (
                  <p className="text-[11px] font-medium text-violet-700">{station.badgeText}</p>
                )}
              </div>
            </Tooltip>
          </Marker>
        );
      })}
    </>
  );
}
