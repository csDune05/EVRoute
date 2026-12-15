import type { GeoPoint } from '@/shared/types/common.types';

export const HANOI_CENTER: GeoPoint = {
  latitude: 21.028511,
  longitude: 105.804817,
};

export const HANOI_DEFAULT_ZOOM = 13;
export const HANOI_GPS_FOCUS_ZOOM = 15;
export const HANOI_STATION_FOCUS_ZOOM = 16;
export const HANOI_MIN_ZOOM = 6;
export const HANOI_MAX_ZOOM = 18;
export const MAP_TILE_MAX_NATIVE_ZOOM = 18;

/**
 * Greater Hanoi geographic boundary [[southLat, westLon], [northLat, eastLon]].
 * Keeps map panning focused on Hanoi and prevents empty off-region browsing.
 */
export const HANOI_MAX_BOUNDS: [[number, number], [number, number]] = [
  [20.45, 105.15],
  [21.5, 106.2],
];

export const DEFAULT_NEARBY_RADIUS_METERS = 5_000;
export const MAP_PIN_FETCH_LIMIT = 2_000;
export const MAP_BOUNDS_DEBOUNCE_MS = 200;
export const SEARCH_DEBOUNCE_MS = 250;

export const HANOI_LANDMARKS: ReadonlyArray<{ label: string; point: GeoPoint }> = [
  { label: 'Hồ Hoàn Kiếm', point: { latitude: 21.028511, longitude: 105.854165 } },
  { label: 'Sân vận động Mỹ Đình', point: { latitude: 21.0205, longitude: 105.764 } },
  { label: 'Vincom Phạm Ngọc Thạch', point: { latitude: 21.0063, longitude: 105.8315 } },
  { label: 'Times City Minh Khai', point: { latitude: 20.9951, longitude: 105.8685 } },
  { label: 'Bến xe Giáp Bát', point: { latitude: 20.9803, longitude: 105.8414 } },
];

export const MAP_TILE_URL = 'https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png';
export const MAP_TILE_ATTRIBUTION =
  '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors';
