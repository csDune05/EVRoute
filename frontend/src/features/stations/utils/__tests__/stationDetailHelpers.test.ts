import { describe, expect, it } from 'vitest';

import type {
  DailyOpeningHours,
  ServicePrice,
  StationAvailability,
} from '@/features/stations/types/station.types';
import {
  formatDailyOpeningHours,
  formatPriceTimeWindow,
  summarizeStationAvailability,
} from '@/features/stations/utils/stationDetailHelpers';

describe('stationDetailHelpers', () => {
  it('keeps null/unknown availability counts honest and never coerces null to 0', () => {
    const unknownAvailability: StationAvailability = {
      stationId: 'st-1',
      stationStatus: 'ACTIVE',
      state: 'UNKNOWN',
      generatedAt: '2026-12-15T04:00:00Z',
      services: [
        {
          serviceId: 'srv-1',
          serviceType: 'CAR_CHARGING',
          serviceStatus: 'OPERATIONAL',
          state: 'UNKNOWN',
          charging: [
            {
              capabilityId: 'cap-1',
              connectorTypeCode: 'CCS2',
              maxPowerKw: 120,
              operationalPortCount: null,
              availablePortCount: null,
              state: 'UNKNOWN',
              freshness: 'UNKNOWN',
              observedAt: null,
            },
          ],
          batterySwap: [],
        },
      ],
    };

    const summary = summarizeStationAvailability(unknownAvailability);
    expect(summary.state).toBe('UNKNOWN');
    expect(summary.freshness).toBe('UNKNOWN');
    expect(summary.availableCount).toBeNull();
    expect(summary.totalCount).toBeNull();
    expect(summary.latestObservedAt).toBeNull();
  });

  it('aggregates fresh charging and swap counts and tracks latest observedAt', () => {
    const freshAvailability: StationAvailability = {
      stationId: 'st-2',
      stationStatus: 'ACTIVE',
      state: 'AVAILABLE',
      generatedAt: '2026-12-15T04:05:00Z',
      services: [
        {
          serviceId: 'srv-1',
          serviceType: 'CAR_CHARGING',
          serviceStatus: 'OPERATIONAL',
          state: 'AVAILABLE',
          charging: [
            {
              capabilityId: 'cap-1',
              connectorTypeCode: 'CCS2',
              maxPowerKw: 120,
              operationalPortCount: 4,
              availablePortCount: 2,
              state: 'AVAILABLE',
              freshness: 'FRESH',
              observedAt: '2026-12-15T04:01:00Z',
            },
            {
              capabilityId: 'cap-2',
              connectorTypeCode: 'TYPE_2',
              maxPowerKw: 22,
              operationalPortCount: 2,
              availablePortCount: 1,
              state: 'AVAILABLE',
              freshness: 'STALE',
              observedAt: '2026-12-15T03:00:00Z',
            },
          ],
          batterySwap: [],
        },
      ],
    };

    const summary = summarizeStationAvailability(freshAvailability);
    expect(summary.state).toBe('AVAILABLE');
    expect(summary.freshness).toBe('FRESH');
    // Only FRESH observation is counted into availableCount
    expect(summary.availableCount).toBe(2);
    expect(summary.totalCount).toBe(6);
    expect(summary.latestObservedAt).toBe('2026-12-15T04:01:00Z');
  });

  it('formats 24/7, closed, and time-range daily opening hours cleanly', () => {
    const open24: DailyOpeningHours = {
      dayOfWeek: 'MONDAY',
      periods: [{ periodNumber: 1, type: 'OPEN_24_HOURS', opensAt: null, closesAt: null }],
    };
    const closed: DailyOpeningHours = {
      dayOfWeek: 'SUNDAY',
      periods: [{ periodNumber: 1, type: 'CLOSED', opensAt: null, closesAt: null }],
    };
    const range: DailyOpeningHours = {
      dayOfWeek: 'TUESDAY',
      periods: [
        { periodNumber: 2, type: 'TIME_RANGE', opensAt: '13:30:00', closesAt: '22:00:00' },
        { periodNumber: 1, type: 'TIME_RANGE', opensAt: '08:00:00', closesAt: '12:00:00' },
      ],
    };

    expect(formatDailyOpeningHours(open24)).toBe('Mở cửa 24/7');
    expect(formatDailyOpeningHours(closed)).toBe('Đóng cửa');
    expect(formatDailyOpeningHours(range)).toBe('08:00 – 12:00, 13:30 – 22:00');
    expect(formatDailyOpeningHours(undefined)).toBe('Chưa có dữ liệu');
  });

  it('formats service price time windows accurately', () => {
    const allDay: ServicePrice = {
      id: 'p-1',
      priceType: 'PER_KWH',
      money: { amount: 3858, currency: 'VND' },
      startTime: null,
      endTime: null,
      description: null,
      updatedAt: '2026-12-15T00:00:00Z',
    };
    const peak: ServicePrice = {
      ...allDay,
      id: 'p-2',
      startTime: '17:00:00',
      endTime: '20:00:00',
    };

    expect(formatPriceTimeWindow(allDay)).toBe('Áp dụng cả ngày');
    expect(formatPriceTimeWindow(peak)).toBe('17:00 – 20:00');
  });
});
