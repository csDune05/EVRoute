import type { StationDensityCell } from '@/features/statistics/types/statistics.types';
import type { GeoPoint } from '@/shared/types/common.types';

const EARTH_RADIUS_METERS = 6_371_000;

function haversineDistanceMeters(a: GeoPoint, b: GeoPoint): number {
  const toRad = (deg: number) => (deg * Math.PI) / 180;
  const dLat = toRad(b.latitude - a.latitude);
  const dLon = toRad(b.longitude - a.longitude);
  const sinLat = Math.sin(dLat / 2);
  const sinLon = Math.sin(dLon / 2);
  const h =
    sinLat * sinLat +
    Math.cos(toRad(a.latitude)) * Math.cos(toRad(b.latitude)) * sinLon * sinLon;

  return 2 * EARTH_RADIUS_METERS * Math.asin(Math.min(1, Math.sqrt(h)));
}

export interface HeatmapGradientStop {
  offset: number;
  rgb: readonly [number, number, number];
  alpha: number;
}

export const HEATMAP_STOPS: readonly HeatmapGradientStop[] = [
  { offset: 0.0, rgb: [6, 182, 212], alpha: 0 },
  { offset: 0.18, rgb: [6, 182, 212], alpha: 115 },
  { offset: 0.38, rgb: [16, 185, 129], alpha: 165 },
  { offset: 0.6, rgb: [250, 204, 21], alpha: 198 },
  { offset: 0.8, rgb: [249, 115, 22], alpha: 222 },
  { offset: 1.0, rgb: [220, 38, 38], alpha: 240 },
] as const;

export const HEATMAP_GRADIENT_CSS =
  'linear-gradient(90deg, rgba(6,182,212,0.55) 0%, #10b981 30%, #facc15 58%, #f97316 80%, #dc2626 100%)';

/**
 * Builds a 256-entry RGBA lookup table (length 256 * 4) for colorizing accumulated heatmap alpha.
 */
export function buildHeatmapColorLut(): Uint8ClampedArray {
  const lut = new Uint8ClampedArray(256 * 4);

  for (let i = 0; i < 256; i += 1) {
    const t = i / 255;
    let lower = HEATMAP_STOPS[0]!;
    let upper = HEATMAP_STOPS[HEATMAP_STOPS.length - 1]!;

    for (let s = 0; s < HEATMAP_STOPS.length - 1; s += 1) {
      const current = HEATMAP_STOPS[s]!;
      const next = HEATMAP_STOPS[s + 1]!;
      if (t >= current.offset && t <= next.offset) {
        lower = current;
        upper = next;
        break;
      }
    }

    const span = upper.offset - lower.offset;
    const localT = span > 0 ? (t - lower.offset) / span : 0;

    const base = i * 4;
    lut[base] = Math.round(lower.rgb[0] + (upper.rgb[0] - lower.rgb[0]) * localT);
    lut[base + 1] = Math.round(lower.rgb[1] + (upper.rgb[1] - lower.rgb[1]) * localT);
    lut[base + 2] = Math.round(lower.rgb[2] + (upper.rgb[2] - lower.rgb[2]) * localT);
    lut[base + 3] = Math.round(lower.alpha + (upper.alpha - lower.alpha) * localT);
  }

  return lut;
}

/**
 * Computes gamma-adjusted thermal intensity in [0.16, 1.0] so lower-density cells remain legible
 * while dense clusters still saturate into hot orange/red peaks.
 */
export function computeHeatmapIntensity(stationCount: number, maxStationCount: number): number {
  if (stationCount <= 0 || maxStationCount <= 0) {
    return 0;
  }

  const ratio = Math.min(1, Math.max(0, stationCount / maxStationCount));

  return Number((0.18 + Math.pow(ratio, 0.72) * 0.82).toFixed(4));
}

/**
 * Computes adaptive pixel brush radius based on Leaflet zoom and PostGIS grid cell size
 * so adjacent cells blend into continuous thermal zones across zoom levels.
 */
export function computeHeatmapBrushRadius(zoom: number, cellSizeMeters: number): number {
  // Approximate meters-per-pixel at Hanoi latitude (~21 deg)
  const metersPerPixel = (156543.03392 * Math.cos((21.03 * Math.PI) / 180)) / Math.pow(2, zoom);
  const cellPixels = cellSizeMeters / Math.max(1, metersPerPixel);
  const blended = cellPixels * 1.45;

  return Math.round(Math.min(72, Math.max(20, blended)));
}

export function findNearestDensityCell(
  cells: StationDensityCell[],
  target: GeoPoint,
  maxDistanceMeters: number,
): StationDensityCell | null {
  if (cells.length === 0 || maxDistanceMeters <= 0) {
    return null;
  }

  let best: StationDensityCell | null = null;
  let bestDist = maxDistanceMeters;

  for (const cell of cells) {
    const distance = haversineDistanceMeters(target, cell.center);
    if (distance <= bestDist) {
      bestDist = distance;
      best = cell;
    }
  }

  return best;
}
