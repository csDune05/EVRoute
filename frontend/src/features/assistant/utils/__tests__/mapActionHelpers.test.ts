import { describe, expect, it } from 'vitest';

import {
  extractBestStationResult,
  extractEvTripPlanResult,
  extractGeoPoint,
  extractHighlightStationsPayload,
  extractInteractiveStationsFromActions,
  extractPointToPointResult,
  parsePriorityPreset,
  parseStationFilterPatch,
  parseVehicleProfile,
} from '@/features/assistant/utils/mapActionHelpers';
import {
  ChargingCurrentType,
  RankingPriorityPreset,
  StationServiceType,
  VehicleProfileCode,
} from '@/shared/constants/evEnums';

describe('mapActionHelpers', () => {
  it('validates GeoPoint bounds and rejects out-of-range coordinates', () => {
    expect(extractGeoPoint({ latitude: 21.0285, longitude: 105.8542 })).toEqual({
      latitude: 21.0285,
      longitude: 105.8542,
    });
    expect(extractGeoPoint({ latitude: 95, longitude: 105.85 })).toBeNull();
    expect(extractGeoPoint(null)).toBeNull();
  });

  it('parses station filter patches while ignoring invalid enum values', () => {
    const patch = parseStationFilterPatch({
      q: 'Cầu Giấy',
      serviceTypes: ['CAR_CHARGING', 'INVALID_SERVICE'],
      currentTypes: ['DC', 'UNKNOWN'],
      minPowerKw: 60,
      openNow: true,
    });

    expect(patch).toEqual({
      serviceTypes: [StationServiceType.CAR_CHARGING],
      currentTypes: [ChargingCurrentType.DC],
      minPowerKw: 60,
      openNow: true,
    });
  });

  it('coerces vehicle profile and priority presets safely', () => {
    expect(parseVehicleProfile('MOTORCYCLE')).toBe(VehicleProfileCode.MOTORCYCLE);
    expect(parseVehicleProfile('UNKNOWN')).toBe(VehicleProfileCode.CAR);
    expect(parsePriorityPreset('CHEAPEST')).toBe(RankingPriorityPreset.CHEAPEST);
    expect(parsePriorityPreset('BOGUS')).toBe(RankingPriorityPreset.BALANCED);
  });

  it('extracts route, best station, and trip plan payloads safely', () => {
    expect(
      extractPointToPointResult({ routeResult: { summary: { distanceMeters: 1200 } } }),
    ).not.toBeNull();
    expect(extractPointToPointResult({})).toBeNull();

    expect(
      extractBestStationResult({ bestStationResult: { recommendations: [] } }),
    ).not.toBeNull();
    expect(extractBestStationResult({ bestStationResult: {} })).toBeNull();

    expect(extractEvTripPlanResult({ tripPlanResult: { legs: [] } })).not.toBeNull();
    expect(extractEvTripPlanResult({})).toBeNull();
  });

  it('extracts HIGHLIGHT_STATIONS payload and interactive stations across actions', () => {
    const highlightPayload = {
      reason: 'NEAR_AMENITY',
      title: 'Trạm sạc gần quán cafe',
      filterOnlyDefault: true,
      stations: [
        {
          rank: 1,
          stationId: '11111111-1111-1111-1111-111111111111',
          name: 'VinFast Duy Tân',
          address: 'Cầu Giấy, Hà Nội',
          location: { latitude: 21.0301, longitude: 105.7832 },
          badgeText: 'Gần Highlands Coffee (~120m)',
        },
      ],
    };

    const parsed = extractHighlightStationsPayload(highlightPayload);
    expect(parsed).not.toBeNull();
    expect(parsed?.filterOnlyDefault).toBe(true);
    expect(parsed?.stations).toHaveLength(1);
    expect(parsed?.stations[0].badgeText).toBe('Gần Highlands Coffee (~120m)');

    const interactive = extractInteractiveStationsFromActions([
      {
        type: 'HIGHLIGHT_STATIONS',
        label: 'Highlight 1 trạm',
        payload: highlightPayload,
      },
    ]);
    expect(interactive).toHaveLength(1);
    expect(interactive[0].stationId).toBe('11111111-1111-1111-1111-111111111111');
  });
});
