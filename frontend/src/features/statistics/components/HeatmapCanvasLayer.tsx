import L from 'leaflet';
import { useEffect, useMemo } from 'react';
import { useMap } from 'react-leaflet';

import type { StationDensityCell } from '@/features/statistics/types/statistics.types';
import {
  buildHeatmapColorLut,
  computeHeatmapBrushRadius,
  computeHeatmapIntensity,
  findNearestDensityCell,
} from '@/features/statistics/utils/heatmapPalette';

export interface HeatmapCanvasLayerProps {
  cells: StationDensityCell[];
  maxStationCount: number;
  cellSizeMeters: number;
  onInspectCell?: (cell: StationDensityCell | null) => void;
}

function createRadialBrushCanvas(radius: number): HTMLCanvasElement {
  const diameter = radius * 2;
  const brush = document.createElement('canvas');
  brush.width = diameter;
  brush.height = diameter;
  const ctx = brush.getContext('2d');
  if (!ctx) {
    return brush;
  }

  const gradient = ctx.createRadialGradient(radius, radius, 0, radius, radius, radius);
  gradient.addColorStop(0.0, 'rgba(0, 0, 0, 1)');
  gradient.addColorStop(0.45, 'rgba(0, 0, 0, 0.55)');
  gradient.addColorStop(0.78, 'rgba(0, 0, 0, 0.16)');
  gradient.addColorStop(1.0, 'rgba(0, 0, 0, 0)');

  ctx.fillStyle = gradient;
  ctx.fillRect(0, 0, diameter, diameter);

  return brush;
}

export function HeatmapCanvasLayer({
  cells,
  maxStationCount,
  cellSizeMeters,
  onInspectCell,
}: HeatmapCanvasLayerProps) {
  const map = useMap();
  const colorLut = useMemo(() => buildHeatmapColorLut(), []);

  useEffect(() => {
    const overlayPane = map.getPanes().overlayPane;
    const canvas = document.createElement('canvas');
    canvas.className = 'leaflet-heatmap-layer leaflet-zoom-hide';
    canvas.style.position = 'absolute';
    canvas.style.top = '0';
    canvas.style.left = '0';
    canvas.style.pointerEvents = 'none';
    canvas.style.zIndex = '220';
    overlayPane.appendChild(canvas);

    let cachedRadius = 0;
    let brushCanvas: HTMLCanvasElement | null = null;

    const redraw = () => {
      const size = map.getSize();
      if (size.x <= 0 || size.y <= 0) {
        return;
      }

      const topLeft = map.containerPointToLayerPoint([0, 0]);
      L.DomUtil.setPosition(canvas, topLeft);

      if (canvas.width !== size.x || canvas.height !== size.y) {
        canvas.width = size.x;
        canvas.height = size.y;
        canvas.style.width = `${size.x}px`;
        canvas.style.height = `${size.y}px`;
      }

      const ctx = canvas.getContext('2d', { willReadFrequently: true });
      if (!ctx) {
        return;
      }

      ctx.clearRect(0, 0, size.x, size.y);
      if (cells.length === 0 || maxStationCount <= 0) {
        return;
      }

      const radius = computeHeatmapBrushRadius(map.getZoom(), cellSizeMeters);
      if (!brushCanvas || cachedRadius !== radius) {
        brushCanvas = createRadialBrushCanvas(radius);
        cachedRadius = radius;
      }

      const pad = radius * 2;
      for (const cell of cells) {
        const pt = map.latLngToContainerPoint([cell.center.latitude, cell.center.longitude]);
        if (pt.x < -pad || pt.y < -pad || pt.x > size.x + pad || pt.y > size.y + pad) {
          continue;
        }

        const intensity = computeHeatmapIntensity(cell.stationCount, maxStationCount);
        ctx.globalAlpha = intensity;
        ctx.drawImage(brushCanvas, pt.x - radius, pt.y - radius);
      }

      ctx.globalAlpha = 1;

      const imageData = ctx.getImageData(0, 0, size.x, size.y);
      const pixels = imageData.data;

      for (let i = 0; i < pixels.length; i += 4) {
        const alpha = pixels[i + 3] ?? 0;
        if (alpha === 0) {
          continue;
        }
        const lutIndex = alpha * 4;
        pixels[i] = colorLut[lutIndex] ?? 0;
        pixels[i + 1] = colorLut[lutIndex + 1] ?? 0;
        pixels[i + 2] = colorLut[lutIndex + 2] ?? 0;
        pixels[i + 3] = colorLut[lutIndex + 3] ?? 0;
      }

      ctx.putImageData(imageData, 0, 0);
    };

    redraw();

    const handleMouseMove = (event: L.LeafletMouseEvent) => {
      if (!onInspectCell) {
        return;
      }
      const hitRadius = Math.max(cellSizeMeters * 0.9, 650);
      const hit = findNearestDensityCell(
        cells,
        { latitude: event.latlng.lat, longitude: event.latlng.lng },
        hitRadius,
      );
      onInspectCell(hit);
    };

    const handleMouseOut = () => {
      onInspectCell?.(null);
    };

    map.on('moveend zoomend resize viewreset', redraw);
    map.on('mousemove', handleMouseMove);
    map.on('click', handleMouseMove);
    map.on('mouseout', handleMouseOut);

    return () => {
      map.off('moveend zoomend resize viewreset', redraw);
      map.off('mousemove', handleMouseMove);
      map.off('click', handleMouseMove);
      map.off('mouseout', handleMouseOut);
      canvas.remove();
    };
  }, [cellSizeMeters, cells, colorLut, map, maxStationCount, onInspectCell]);

  return null;
}
