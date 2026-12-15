import { describe, expect, it } from 'vitest';

import {
  formatDateTime,
  formatDistance,
  formatDuration,
  formatEnergyKwh,
  formatPowerKw,
  formatPrice,
  formatScorePercent,
  formatSocPercent,
  UNKNOWN_VALUE_TEXT,
} from '@/shared/lib/formatters';

describe('formatters data honesty & Vietnamese formatting', () => {
  it('never renders null or undefined power/price as 0', () => {
    expect(formatPowerKw(null)).toBe('Chưa rõ công suất');
    expect(formatPowerKw(undefined)).toBe('Chưa rõ công suất');
    expect(formatPrice(null, 'PER_KWH')).toBe('Chưa cập nhật giá');
    expect(formatPrice(undefined)).toBe('Chưa cập nhật giá');
    expect(formatDistance(null)).toBe('—');
    expect(formatDuration(undefined)).toBe('—');
    expect(formatSocPercent(null)).toBe('—');
    expect(formatEnergyKwh(undefined)).toBe('—');
    expect(formatScorePercent(null)).toBe('—');
    expect(formatDateTime(null)).toBe(UNKNOWN_VALUE_TEXT);
  });

  it('formats distance in meters and kilometers', () => {
    expect(formatDistance(450)).toBe('450 m');
    expect(formatDistance(1000)).toBe('1 km');
    expect(formatDistance(2450)).toBe('2,5 km');
  });

  it('formats duration in seconds, minutes, and hours', () => {
    expect(formatDuration(45)).toBe('45 giây');
    expect(formatDuration(900)).toBe('15 phút');
    expect(formatDuration(3600)).toBe('1 giờ');
    expect(formatDuration(5400)).toBe('1 giờ 30 phút');
  });

  it('formats power, price, SoC, energy, and score accurately', () => {
    expect(formatPowerKw(120)).toBe('120 kW');
    expect(formatPowerKw(7.4)).toBe('7,4 kW');
    expect(formatPrice(3858, 'PER_KWH')).toBe('3.858 đ/kWh');
    expect(formatPrice(25000, 'PER_SWAP')).toBe('25.000 đ/lần đổi pin');
    expect(formatSocPercent(80)).toBe('80%');
    expect(formatEnergyKwh(18.5)).toBe('18,5 kWh');
    expect(formatScorePercent(0.846)).toBe('85%');
  });
});
