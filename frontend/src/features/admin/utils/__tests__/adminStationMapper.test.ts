import { describe, expect, it } from 'vitest';

import {
  parseNullableNonNegativeInt,
  validateAvailabilityCounts,
} from '@/features/admin/utils/adminStationMapper';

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
});
