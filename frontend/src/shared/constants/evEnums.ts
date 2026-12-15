export const StationStatus = {
  ACTIVE: 'ACTIVE',
  INACTIVE: 'INACTIVE',
  MAINTENANCE: 'MAINTENANCE',
  TEMPORARILY_CLOSED: 'TEMPORARILY_CLOSED',
  UNKNOWN: 'UNKNOWN',
} as const;

export type StationStatus = (typeof StationStatus)[keyof typeof StationStatus];

export const ServiceStatus = {
  OPERATIONAL: 'OPERATIONAL',
  DEGRADED: 'DEGRADED',
  MAINTENANCE: 'MAINTENANCE',
  OUT_OF_SERVICE: 'OUT_OF_SERVICE',
  UNKNOWN: 'UNKNOWN',
} as const;

export type ServiceStatus = (typeof ServiceStatus)[keyof typeof ServiceStatus];

export const OpeningPeriodType = {
  TIME_RANGE: 'TIME_RANGE',
  OPEN_24_HOURS: 'OPEN_24_HOURS',
  CLOSED: 'CLOSED',
} as const;

export type OpeningPeriodType = (typeof OpeningPeriodType)[keyof typeof OpeningPeriodType];

export const DayOfWeek = {
  MONDAY: 'MONDAY',
  TUESDAY: 'TUESDAY',
  WEDNESDAY: 'WEDNESDAY',
  THURSDAY: 'THURSDAY',
  FRIDAY: 'FRIDAY',
  SATURDAY: 'SATURDAY',
  SUNDAY: 'SUNDAY',
} as const;

export type DayOfWeek = (typeof DayOfWeek)[keyof typeof DayOfWeek];

export const StationServiceType = {
  CAR_CHARGING: 'CAR_CHARGING',
  MOTORBIKE_CHARGING: 'MOTORBIKE_CHARGING',
  BATTERY_SWAP: 'BATTERY_SWAP',
} as const;

export type StationServiceType = (typeof StationServiceType)[keyof typeof StationServiceType];

export const ChargingCurrentType = {
  AC: 'AC',
  DC: 'DC',
  UNKNOWN: 'UNKNOWN',
} as const;

export type ChargingCurrentType = (typeof ChargingCurrentType)[keyof typeof ChargingCurrentType];

export const ServicePriceType = {
  PER_KWH: 'PER_KWH',
  PER_MINUTE: 'PER_MINUTE',
  PER_SESSION: 'PER_SESSION',
  PER_SWAP: 'PER_SWAP',
  IDLE_FEE: 'IDLE_FEE',
} as const;

export type ServicePriceType = (typeof ServicePriceType)[keyof typeof ServicePriceType];

export const OpeningStatus = {
  OPEN: 'OPEN',
  CLOSED: 'CLOSED',
  UNKNOWN: 'UNKNOWN',
} as const;

export type OpeningStatus = (typeof OpeningStatus)[keyof typeof OpeningStatus];

export const AvailabilityState = {
  AVAILABLE: 'AVAILABLE',
  FULL: 'FULL',
  UNAVAILABLE: 'UNAVAILABLE',
  UNKNOWN: 'UNKNOWN',
} as const;

export type AvailabilityState = (typeof AvailabilityState)[keyof typeof AvailabilityState];

export const AvailabilityFreshness = {
  FRESH: 'FRESH',
  STALE: 'STALE',
  UNKNOWN: 'UNKNOWN',
} as const;

export type AvailabilityFreshness =
  (typeof AvailabilityFreshness)[keyof typeof AvailabilityFreshness];

export const VehicleProfileCode = {
  CAR: 'CAR',
  MOTORCYCLE: 'MOTORCYCLE',
} as const;

export type VehicleProfileCode = (typeof VehicleProfileCode)[keyof typeof VehicleProfileCode];

export const RouteObjective = {
  FASTEST: 'FASTEST',
  SHORTEST: 'SHORTEST',
} as const;

export type RouteObjective = (typeof RouteObjective)[keyof typeof RouteObjective];

export const RankingPriorityPreset = {
  BALANCED: 'BALANCED',
  NEAREST: 'NEAREST',
  FASTEST_ARRIVAL: 'FASTEST_ARRIVAL',
  CHEAPEST: 'CHEAPEST',
  HIGHEST_POWER: 'HIGHEST_POWER',
  MOST_AVAILABLE: 'MOST_AVAILABLE',
  CUSTOM: 'CUSTOM',
} as const;

export type RankingPriorityPreset =
  (typeof RankingPriorityPreset)[keyof typeof RankingPriorityPreset];

export const RankingCriterion = {
  DISTANCE: 'DISTANCE',
  TRAVEL_TIME: 'TRAVEL_TIME',
  PRICE: 'PRICE',
  POWER: 'POWER',
  AVAILABILITY: 'AVAILABILITY',
} as const;

export type RankingCriterion = (typeof RankingCriterion)[keyof typeof RankingCriterion];

export const CriterionDataStatus = {
  KNOWN: 'KNOWN',
  UNKNOWN: 'UNKNOWN',
} as const;

export type CriterionDataStatus = (typeof CriterionDataStatus)[keyof typeof CriterionDataStatus];

export const UserRole = {
  USER: 'USER',
  ADMIN: 'ADMIN',
} as const;

export type UserRole = (typeof UserRole)[keyof typeof UserRole];

export const UserStatus = {
  ACTIVE: 'ACTIVE',
  LOCKED: 'LOCKED',
} as const;

export type UserStatus = (typeof UserStatus)[keyof typeof UserStatus];
