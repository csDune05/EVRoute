import { describe, expect, it } from 'vitest';

import { getStationPinStyle } from '@/features/stations/components/stationPinStyle';
import type { StationMapPin } from '@/features/stations/types/station.types';

const BASE_PIN: StationMapPin = {
  id: 'station-1',
  name: 'Trạm sạc Hoàn Kiếm',
  location: { latitude: 21.0285, longitude: 105.8542 },
  status: 'ACTIVE',
  serviceTypes: ['CAR_CHARGING'],
  maximumPowerKw: 60,
  openingStatus: 'OPEN',
};

describe('getStationPinStyle', () => {
  it('uses distinct semantic colors for car charging, motorbike charging, and battery swap', () => {
    const carStyle = getStationPinStyle(BASE_PIN, false);
    const motorbikeStyle = getStationPinStyle(
      { ...BASE_PIN, serviceTypes: ['MOTORBIKE_CHARGING'] },
      false,
    );
    const swapStyle = getStationPinStyle(
      { ...BASE_PIN, serviceTypes: ['BATTERY_SWAP'] },
      false,
    );

    expect(carStyle.fillColor).not.toBe(motorbikeStyle.fillColor);
    expect(motorbikeStyle.fillColor).not.toBe(swapStyle.fillColor);
    expect(carStyle.fillColor).not.toBe(swapStyle.fillColor);
  });

  it('highlights selected pins with full opacity and stronger border contrast', () => {
    const idleStyle = getStationPinStyle(BASE_PIN, false);
    const selectedStyle = getStationPinStyle(BASE_PIN, true);

    expect(selectedStyle.fillOpacity).toBe(1);
    expect(selectedStyle.strokeColor).not.toBe(idleStyle.strokeColor);
  });

  it('marks inactive stations with danger color regardless of service type', () => {
    const inactiveStyle = getStationPinStyle({ ...BASE_PIN, status: 'INACTIVE' }, false);
    const activeStyle = getStationPinStyle(BASE_PIN, false);

    expect(inactiveStyle.fillColor).not.toBe(activeStyle.fillColor);
  });
});
