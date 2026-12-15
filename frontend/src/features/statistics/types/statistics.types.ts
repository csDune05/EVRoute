import type {
  ChargingCurrentType,
  StationServiceType,
  StationStatus,
} from '@/shared/constants/evEnums';
import type { GeoPoint } from '@/shared/types/common.types';

export const StationStatisticDimension = {
  ADMINISTRATIVE_AREA: 'ADMINISTRATIVE_AREA',
  OPERATOR: 'OPERATOR',
  SERVICE_TYPE: 'SERVICE_TYPE',
  CONNECTOR_TYPE: 'CONNECTOR_TYPE',
} as const;

export type StationStatisticDimension =
  (typeof StationStatisticDimension)[keyof typeof StationStatisticDimension];

export interface StationStatisticBucket {
  key: string;
  label: string;
  stationCount: number;
  serviceCount: number;
}

export interface StationStatisticsResponse {
  groupBy: StationStatisticDimension;
  stationCount: number;
  serviceCount: number;
  buckets: StationStatisticBucket[];
  generatedAt: string;
}

export interface StationDensityCell {
  cellId: string;
  center: GeoPoint;
  stationCount: number;
}

export interface StationDensityResponse {
  bbox: string;
  cellSizeMeters: number;
  maximumStationCount: number;
  cells: StationDensityCell[];
  generatedAt: string;
}

export interface StatisticsFilterParams {
  serviceTypes?: StationServiceType[];
  statuses?: StationStatus[];
  operatorIds?: string[];
  currentTypes?: ChargingCurrentType[];
}

export interface StationStatisticsQueryParams extends StatisticsFilterParams {
  groupBy: StationStatisticDimension;
  bbox?: string;
}

export interface StationDensityQueryParams extends StatisticsFilterParams {
  bbox: string;
  cellSizeMeters?: number;
}
