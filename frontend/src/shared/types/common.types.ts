export interface GeoPoint {
  latitude: number;
  longitude: number;
}

export interface GeoJsonLineString {
  type: 'LineString';
  coordinates: [number, number][];
}

export interface PageMetadata {
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface PageResponse<T> {
  items: T[];
  page: PageMetadata;
}

export interface HealthStatusResponse {
  status: 'ok' | string;
  service: string;
  timestamp: string;
}
