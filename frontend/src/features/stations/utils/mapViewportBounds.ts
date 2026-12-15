import type { LatLngBounds } from 'leaflet';

import type { GeoPoint } from '@/shared/types/common.types';

export interface GeoBoundingBox {
  minLon: number;
  minLat: number;
  maxLon: number;
  maxLat: number;
}

const MIN_BUFFER_DEGREES = 0.06;
const BUFFER_RATIO = 0.65;

const WGS84_SAFE_LIMITS: GeoBoundingBox = {
  minLon: -179.9,
  minLat: -84.9,
  maxLon: 179.9,
  maxLat: 84.9,
};

export function latLngBoundsToBox(bounds: LatLngBounds): GeoBoundingBox {
  const sw = bounds.getSouthWest();
  const ne = bounds.getNorthEast();

  return {
    minLon: sw.lng,
    minLat: sw.lat,
    maxLon: ne.lng,
    maxLat: ne.lat,
  };
}

/**
 * Expands the current map viewport by a generous buffer clamped within valid WGS84 bounds
 * so panning nearby does not trigger redundant /map-pins network calls.
 */
export function expandAndClampViewportBox(box: GeoBoundingBox): GeoBoundingBox {
  const lonSpan = Math.max(0.01, box.maxLon - box.minLon);
  const latSpan = Math.max(0.01, box.maxLat - box.minLat);

  const lonPad = Math.max(MIN_BUFFER_DEGREES, lonSpan * BUFFER_RATIO);
  const latPad = Math.max(MIN_BUFFER_DEGREES, latSpan * BUFFER_RATIO);

  return {
    minLon: Math.max(WGS84_SAFE_LIMITS.minLon, Number((box.minLon - lonPad).toFixed(4))),
    minLat: Math.max(WGS84_SAFE_LIMITS.minLat, Number((box.minLat - latPad).toFixed(4))),
    maxLon: Math.min(WGS84_SAFE_LIMITS.maxLon, Number((box.maxLon + lonPad).toFixed(4))),
    maxLat: Math.min(WGS84_SAFE_LIMITS.maxLat, Number((box.maxLat + latPad).toFixed(4))),
  };
}

export function isBoxContainedIn(inner: GeoBoundingBox, outer: GeoBoundingBox): boolean {
  return (
    inner.minLon >= outer.minLon &&
    inner.minLat >= outer.minLat &&
    inner.maxLon <= outer.maxLon &&
    inner.maxLat <= outer.maxLat
  );
}

export function isPointInBox(point: GeoPoint, box: GeoBoundingBox): boolean {
  return (
    point.longitude >= box.minLon &&
    point.longitude <= box.maxLon &&
    point.latitude >= box.minLat &&
    point.latitude <= box.maxLat
  );
}

export function formatBoxToBboxParam(box: GeoBoundingBox): string {
  return [
    box.minLon.toFixed(6),
    box.minLat.toFixed(6),
    box.maxLon.toFixed(6),
    box.maxLat.toFixed(6),
  ].join(',');
}
