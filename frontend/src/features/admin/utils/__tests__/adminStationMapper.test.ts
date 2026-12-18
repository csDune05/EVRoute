import { describe, expect, it } from 'vitest';

import {
  mapStationDetailToWriteRequest,
  parseNullableNonNegativeInt,
  validateAvailabilityCounts,
} from '@/features/admin/utils/adminStationMapper';
import type { StationDetail } from '@/features/stations';
import { OpeningStatus, StationStatus } from '@/shared/constants/evEnums';

describe('adminStationMapper', () => {
  it('enforces 0 <= available <= operational <= total constraint', () => {
    expect(validateAvailabilityCounts(3, 4, 4)).toBeNull();
    expect(validateAvailabilityCounts(null, 4, 4)).toBeNull();
    expect(validateAvailabilityCounts(5, 4, 4)).not.toBeNull();
    expect(validateAvailabilityCounts(2, 5, 4)).not.toBeNull();
    expect(validateAvailabilityCounts(-1, 4, 4)).not.toBeNull();
  });

  it('parses nullable non-negative integer strings cleanly', () => {
    expect(parseNullableNonNegativeInt('')).toBeNull();
    expect(parseNullableNonNegativeInt('   ')).toBeNull();
    expect(parseNullableNonNegativeInt('6')).toBe(6);
    expect(Number.isNaN(parseNullableNonNegativeInt('abc'))).toBe(true);
  });

  it('preserves bookable flag when mapping StationDetail to StationWriteRequest', () => {
    const detail: StationDetail = {
      id: '11111111-1111-1111-1111-111111111111',
      name: 'EVsafe Cầu Giấy',
      address: '10 Xuân Thủy, Cầu Giấy, Hà Nội',
      location: { latitude: 21.0368, longitude: 105.7824 },
      administrativeArea: null,
      timezone: 'Asia/Ho_Chi_Minh',
      status: StationStatus.ACTIVE,
      bookable: true,
      serviceTypes: [],
      operators: [],
      connectorTypes: [],
      maximumPowerKw: 2.2,
      openingStatus: OpeningStatus.OPEN,
      referencePrices: [],
      phoneNumber: null,
      imageUrl: null,
      lastVerifiedAt: null,
      updatedAt: '2026-12-17T03:00:00Z',
      openingHoursKnown: false,
      openingHours: [],
      services: [],
      createdAt: '2026-12-17T03:00:00Z',
    };

    const request = mapStationDetailToWriteRequest(detail);

    expect(request.bookable).toBe(true);
  });
});
