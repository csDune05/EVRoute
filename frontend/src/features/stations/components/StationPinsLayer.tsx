import L from 'leaflet';
import { memo, useEffect, useRef } from 'react';
import { useMap } from 'react-leaflet';

import {
  buildSelectedStationPinHtml,
  getStationPinStyle,
} from '@/features/stations/components/stationPinStyle';
import type { StationMapPin } from '@/features/stations/types/station.types';
import { geoPointToLatLng } from '@/shared/lib/geo';

export interface StationPinsLayerProps {
  pins: StationMapPin[];
  selectedStationId: string | null;
  onSelectPin: (pin: StationMapPin) => void;
}

/**
 * High-performance imperative Leaflet Canvas layer for rendering 1,500+ EV stations at 60fps.
 * Uses a single shared Canvas renderer (padding: 0.5) for base pins and swaps the single
 * selected station to a refined teardrop SVG pin without overlapping tooltips or double dots.
 */
export const StationPinsLayer = memo(function StationPinsLayer({
  pins,
  selectedStationId,
  onSelectPin,
}: StationPinsLayerProps) {
  const map = useMap();
  const canvasRendererRef = useRef<L.Canvas | null>(null);
  const baseGroupRef = useRef<L.LayerGroup | null>(null);
  const markersByIdRef = useRef<Map<string, L.CircleMarker>>(new Map());
  const pinsByIdRef = useRef<Map<string, StationMapPin>>(new Map());
  const hiddenSelectedIdRef = useRef<string | null>(null);
  const selectedMarkerRef = useRef<L.Marker | null>(null);
  const onSelectPinRef = useRef(onSelectPin);

  useEffect(() => {
    onSelectPinRef.current = onSelectPin;
  }, [onSelectPin]);

  useEffect(() => {
    const renderer = L.canvas({ padding: 0.5 });
    const group = L.layerGroup();
    const markersById = markersByIdRef.current;
    const pinsById = pinsByIdRef.current;

    canvasRendererRef.current = renderer;
    baseGroupRef.current = group;
    group.addTo(map);

    return () => {
      selectedMarkerRef.current?.remove();
      selectedMarkerRef.current = null;
      markersById.clear();
      pinsById.clear();
      hiddenSelectedIdRef.current = null;
      group.clearLayers();
      group.remove();
      renderer.remove();
      baseGroupRef.current = null;
      canvasRendererRef.current = null;
    };
  }, [map]);

  useEffect(() => {
    const group = baseGroupRef.current;
    const renderer = canvasRendererRef.current;
    if (!group || !renderer) {
      return;
    }

    group.clearLayers();
    markersByIdRef.current.clear();
    pinsByIdRef.current.clear();
    hiddenSelectedIdRef.current = null;

    for (const pin of pins) {
      const style = getStationPinStyle(pin, false);
      const marker = L.circleMarker(geoPointToLatLng(pin.location), {
        renderer,
        radius: 6.5,
        color: style.strokeColor,
        weight: 2,
        fillColor: style.fillColor,
        fillOpacity: style.fillOpacity,
      });

      marker.bindTooltip(pin.name, {
        direction: 'top',
        offset: [0, -10],
        opacity: 0.96,
      });

      marker.on('click', (event) => {
        L.DomEvent.stopPropagation(event);
        marker.closeTooltip();
        onSelectPinRef.current(pin);
      });

      group.addLayer(marker);
      markersByIdRef.current.set(pin.id, marker);
      pinsByIdRef.current.set(pin.id, pin);
    }
  }, [pins]);

  useEffect(() => {
    const previousHiddenId = hiddenSelectedIdRef.current;
    if (previousHiddenId) {
      const previousMarker = markersByIdRef.current.get(previousHiddenId);
      const previousPin = pinsByIdRef.current.get(previousHiddenId);
      if (previousMarker && previousPin) {
        const baseStyle = getStationPinStyle(previousPin, false);
        previousMarker.setStyle({
          opacity: 1,
          fillOpacity: baseStyle.fillOpacity,
        });
        previousMarker.bindTooltip(previousPin.name, {
          direction: 'top',
          offset: [0, -10],
          opacity: 0.96,
        });
      }
      hiddenSelectedIdRef.current = null;
    }

    selectedMarkerRef.current?.remove();
    selectedMarkerRef.current = null;

    if (!selectedStationId) {
      return;
    }

    const selectedPin = pinsByIdRef.current.get(selectedStationId);
    if (!selectedPin) {
      return;
    }

    const baseMarker = markersByIdRef.current.get(selectedStationId);
    if (baseMarker) {
      baseMarker.closeTooltip();
      baseMarker.unbindTooltip();
      baseMarker.setStyle({
        opacity: 0,
        fillOpacity: 0,
      });
      hiddenSelectedIdRef.current = selectedStationId;
    }

    const selectedMarker = L.marker(geoPointToLatLng(selectedPin.location), {
      icon: L.divIcon({
        className: 'ev-selected-station-pin',
        html: buildSelectedStationPinHtml(selectedPin),
        iconSize: [36, 44],
        iconAnchor: [18, 41],
      }),
      interactive: false,
      zIndexOffset: 900,
    });

    selectedMarker.addTo(map);
    selectedMarkerRef.current = selectedMarker;
  }, [map, pins, selectedStationId]);

  return null;
});
