import type { LatLngBounds } from 'leaflet';
import { describe, expect, it } from 'vitest';

import {
  formatCoords,
  geoJsonLineToLeafletLatLngs,
  geoPointToLatLng,
  latLngToGeoPoint,
  leafletBoundsToBboxParam,
} from '@/shared/lib/geo';

describe('geo utilities', () => {
  it('converts GeoJSON [lon, lat] coordinates to Leaflet [lat, lon] tuples', () => {
    const result = geoJsonLineToLeafletLatLngs({
      type: 'LineString',
      coordinates: [
        [105.8542, 21.0285],
        [105.7891, 21.0362],
      ],
    });

    expect(result).toEqual([
      [21.0285, 105.8542],
      [21.0362, 105.7891],
    ]);
  });

  it('returns empty array for null or empty GeoJSON LineString', () => {
    expect(geoJsonLineToLeafletLatLngs(null)).toEqual([]);
    expect(geoJsonLineToLeafletLatLngs(undefined)).toEqual([]);
    expect(geoJsonLineToLeafletLatLngs({ type: 'LineString', coordinates: [] })).toEqual([]);
  });

  it('converts between GeoPoint and Leaflet LatLngTuple', () => {
    expect(geoPointToLatLng({ latitude: 21.0285, longitude: 105.8542 })).toEqual([
      21.0285, 105.8542,
    ]);
    expect(latLngToGeoPoint(21.02851234, 105.85429876)).toEqual({
      latitude: 21.028512,
      longitude: 105.854299,
    });
  });

  it('formats Leaflet bounds into minLon,minLat,maxLon,maxLat order', () => {
    const mockBounds = {
      getSouthWest: () => ({ lat: 20.95, lng: 105.75 }),
      getNorthEast: () => ({ lat: 21.1, lng: 105.92 }),
    } as unknown as LatLngBounds;

    expect(leafletBoundsToBboxParam(mockBounds)).toBe('105.750000,20.950000,105.920000,21.100000');
  });

  it('formats coordinates safely when point is null', () => {
    expect(formatCoords(null)).toBe('—');
    expect(formatCoords({ latitude: 21.0285, longitude: 105.8542 })).toBe('21.02850, 105.85420');
  });
});
