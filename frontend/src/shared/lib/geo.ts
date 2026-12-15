import type { LatLngBounds } from 'leaflet';

import type { GeoJsonLineString, GeoPoint } from '@/shared/types/common.types';

export type LeafletLatLngTuple = [number, number];

/**
 * Converts RFC 7946 GeoJSON LineString ([longitude, latitude])
 * into Leaflet LatLngTuple array ([latitude, longitude]).
 */
export function geoJsonLineToLeafletLatLngs(
  line: GeoJsonLineString | null | undefined,
): LeafletLatLngTuple[] {
  if (!line || !Array.isArray(line.coordinates) || line.coordinates.length === 0) {
    return [];
  }

  return line.coordinates.map(([longitude, latitude]) => [latitude, longitude]);
}

export function geoPointToLatLng(point: GeoPoint): LeafletLatLngTuple {
  return [point.latitude, point.longitude];
}

export function latLngToGeoPoint(latitude: number, longitude: number): GeoPoint {
  return {
    latitude: Number(latitude.toFixed(6)),
    longitude: Number(longitude.toFixed(6)),
  };
}

/**
 * Formats Leaflet bounds into EVRoute OpenAPI bbox query param:
 * `minLon,minLat,maxLon,maxLat`
 */
export function leafletBoundsToBboxParam(bounds: LatLngBounds): string {
  const sw = bounds.getSouthWest();
  const ne = bounds.getNorthEast();

  return [
    sw.lng.toFixed(6),
    sw.lat.toFixed(6),
    ne.lng.toFixed(6),
    ne.lat.toFixed(6),
  ].join(',');
}

export function formatCoords(point: GeoPoint | null | undefined): string {
  if (!point) {
    return '—';
  }

  return `${point.latitude.toFixed(5)}, ${point.longitude.toFixed(5)}`;
}
