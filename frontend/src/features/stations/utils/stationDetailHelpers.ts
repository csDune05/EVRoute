import type {
  ChargingAvailabilityItem,
  DailyOpeningHours,
  OpeningPeriod,
  ServicePrice,
  StationAvailability,
  SwapAvailabilityItem,
} from '@/features/stations/types/station.types';
import {
  AvailabilityFreshness,
  AvailabilityState,
  DayOfWeek,
  OpeningPeriodType,
} from '@/shared/constants/evEnums';

export interface HonestAvailabilitySummary {
  state: AvailabilityState;
  freshness: AvailabilityFreshness;
  availableCount: number | null;
  totalCount: number | null;
  latestObservedAt: string | null;
}

export const ORDERED_DAYS_OF_WEEK: readonly DayOfWeek[] = [
  DayOfWeek.MONDAY,
  DayOfWeek.TUESDAY,
  DayOfWeek.WEDNESDAY,
  DayOfWeek.THURSDAY,
  DayOfWeek.FRIDAY,
  DayOfWeek.SATURDAY,
  DayOfWeek.SUNDAY,
];

/**
 * Summarizes station availability honestly without ever turning null/unknown counts into 0.
 */
export function summarizeStationAvailability(
  availability: StationAvailability | null | undefined,
): HonestAvailabilitySummary {
  if (!availability) {
    return {
      state: AvailabilityState.UNKNOWN,
      freshness: AvailabilityFreshness.UNKNOWN,
      availableCount: null,
      totalCount: null,
      latestObservedAt: null,
    };
  }

  let hasFresh = false;
  let hasStale = false;
  let availableSum = 0;
  let totalSum = 0;
  let hasAvailableCount = false;
  let hasTotalCount = false;
  let latestObservedAt: string | null = null;
  let latestTimestamp = -Infinity;

  const trackObservedAt = (observedAt: string | null) => {
    if (!observedAt) {
      return;
    }

    const parsed = Date.parse(observedAt);
    if (!Number.isNaN(parsed) && parsed > latestTimestamp) {
      latestTimestamp = parsed;
      latestObservedAt = observedAt;
    }
  };

  for (const service of availability.services) {
    for (const item of service.charging) {
      if (item.freshness === AvailabilityFreshness.FRESH) {
        hasFresh = true;
      } else if (item.freshness === AvailabilityFreshness.STALE) {
        hasStale = true;
      }

      if (item.freshness === AvailabilityFreshness.FRESH && item.availablePortCount !== null) {
        availableSum += item.availablePortCount;
        hasAvailableCount = true;
      }

      if (item.operationalPortCount !== null) {
        totalSum += item.operationalPortCount;
        hasTotalCount = true;
      }

      trackObservedAt(item.observedAt);
    }

    for (const item of service.batterySwap) {
      if (item.freshness === AvailabilityFreshness.FRESH) {
        hasFresh = true;
      } else if (item.freshness === AvailabilityFreshness.STALE) {
        hasStale = true;
      }

      if (item.freshness === AvailabilityFreshness.FRESH && item.readyBatteryCount !== null) {
        availableSum += item.readyBatteryCount;
        hasAvailableCount = true;
      }

      if (item.operationalSlotCount !== null) {
        totalSum += item.operationalSlotCount;
        hasTotalCount = true;
      }

      trackObservedAt(item.observedAt);
    }
  }

  const freshness: AvailabilityFreshness = hasFresh
    ? AvailabilityFreshness.FRESH
    : hasStale
      ? AvailabilityFreshness.STALE
      : AvailabilityFreshness.UNKNOWN;

  return {
    state: availability.state,
    freshness,
    availableCount: hasAvailableCount ? availableSum : null,
    totalCount: hasTotalCount ? totalSum : null,
    latestObservedAt,
  };
}

export function indexChargingAvailability(
  availability: StationAvailability | null | undefined,
): Map<string, ChargingAvailabilityItem> {
  const map = new Map<string, ChargingAvailabilityItem>();
  if (!availability) {
    return map;
  }

  for (const service of availability.services) {
    for (const item of service.charging) {
      map.set(item.capabilityId, item);
    }
  }

  return map;
}

export function indexSwapAvailability(
  availability: StationAvailability | null | undefined,
): Map<string, SwapAvailabilityItem> {
  const map = new Map<string, SwapAvailabilityItem>();
  if (!availability) {
    return map;
  }

  for (const service of availability.services) {
    for (const item of service.batterySwap) {
      map.set(item.capabilityId, item);
    }
  }

  return map;
}

function formatShortTime(time: string | null): string {
  if (!time) {
    return '—';
  }

  return time.length >= 5 ? time.slice(0, 5) : time;
}

export function formatOpeningPeriod(period: OpeningPeriod): string {
  if (period.type === OpeningPeriodType.OPEN_24_HOURS) {
    return 'Mở cửa 24/7';
  }

  if (period.type === OpeningPeriodType.CLOSED) {
    return 'Đóng cửa';
  }

  return `${formatShortTime(period.opensAt)} – ${formatShortTime(period.closesAt)}`;
}

export function formatDailyOpeningHours(day: DailyOpeningHours | undefined): string {
  if (!day || day.periods.length === 0) {
    return 'Chưa có dữ liệu';
  }

  const sorted = [...day.periods].sort((a, b) => a.periodNumber - b.periodNumber);

  return sorted.map(formatOpeningPeriod).join(', ');
}

export function formatPriceTimeWindow(price: ServicePrice): string {
  if (!price.startTime || !price.endTime) {
    return 'Áp dụng cả ngày';
  }

  return `${formatShortTime(price.startTime)} – ${formatShortTime(price.endTime)}`;
}

export function getTodayDayOfWeek(now: Date = new Date()): DayOfWeek {
  const jsDay = now.getDay();
  const mapping: Record<number, DayOfWeek> = {
    0: DayOfWeek.SUNDAY,
    1: DayOfWeek.MONDAY,
    2: DayOfWeek.TUESDAY,
    3: DayOfWeek.WEDNESDAY,
    4: DayOfWeek.THURSDAY,
    5: DayOfWeek.FRIDAY,
    6: DayOfWeek.SATURDAY,
  };

  return mapping[jsDay] ?? DayOfWeek.MONDAY;
}
