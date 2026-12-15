export const ROUTE_PATHS = {
  EXPLORE: '/',
  ROUTING: '/routing',
  STATISTICS: '/statistics',
  STATION_DETAIL: '/stations/:stationId',
  ADMIN: '/admin',
  ADMIN_STATIONS: '/admin/stations',
  ADMIN_USERS: '/admin/users',
} as const;

export function buildStationDetailPath(stationId: string): string {
  return `/stations/${encodeURIComponent(stationId)}`;
}
