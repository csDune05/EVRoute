import { describe, expect, it } from 'vitest';

import {
  buildStationQueryParams,
  countActiveStationFilters,
  EMPTY_STATION_FILTERS,
  filterStateToQueryParams,
} from '@/features/stations/api/stationQueryParams';

describe('stationQueryParams', () => {
  it('preserves explicit false and omits an unspecified bookable filter', () => {
    expect(buildStationQueryParams({ bookable: false })).toEqual({ bookable: false });
    expect(buildStationQueryParams({})).not.toHaveProperty('bookable');
    expect(filterStateToQueryParams(EMPTY_STATION_FILTERS).bookable).toBeUndefined();
  });

  it('omits q when trimmed length is less than 2 characters', () => {
    expect(buildStationQueryParams({ q: ' a ' })).toEqual({});
    expect(buildStationQueryParams({ q: '  Hoan Kiem  ' })).toEqual({ q: 'Hoan Kiem' });
  });

  it('serializes OpenAPI array filters as comma-separated strings', () => {
    const query = buildStationQueryParams({
      bbox: '105.70,20.90,106.00,21.20',
      serviceTypes: ['CAR_CHARGING', 'BATTERY_SWAP'],
      currentTypes: ['DC'],
      connectorTypeCodes: ['CCS2', 'TYPE_2'],
      operatorIds: ['op-1', 'op-2'],
      administrativeAreaIds: [1, 12],
      minPowerKw: 60,
      openNow: true,
      hasPrice: true,
      bookable: true,
      limit: 2000,
    });

    expect(query).toEqual({
      bbox: '105.70,20.90,106.00,21.20',
      serviceTypes: 'CAR_CHARGING,BATTERY_SWAP',
      currentTypes: 'DC',
      connectorTypeCodes: 'CCS2,TYPE_2',
      operatorIds: 'op-1,op-2',
      administrativeAreaIds: '1,12',
      minPowerKw: 60,
      openNow: true,
      hasPrice: true,
      bookable: true,
      limit: 2000,
    });
  });

  it('only sends maxPriceAmount when priceType is provided', () => {
    expect(buildStationQueryParams({ maxPriceAmount: 4500 })).toEqual({});
    expect(
      buildStationQueryParams({ priceType: 'PER_KWH', maxPriceAmount: 4500 }),
    ).toEqual({
      priceType: 'PER_KWH',
      maxPriceAmount: 4500,
    });
  });

  it('counts active filters and maps StationFilterState accurately', () => {
    expect(countActiveStationFilters(EMPTY_STATION_FILTERS)).toBe(0);

    const active = {
      ...EMPTY_STATION_FILTERS,
      serviceTypes: ['CAR_CHARGING' as const],
      currentTypes: ['DC' as const],
      minPowerKw: 60,
      openNow: true,
      includeUnknownOpeningHours: true,
      hasPrice: true,
      bookableOnly: true,
      favoritesOnly: true,
    };

    expect(countActiveStationFilters(active)).toBe(7);
    expect(filterStateToQueryParams(active)).toEqual({
      serviceTypes: ['CAR_CHARGING'],
      currentTypes: ['DC'],
      operatorIds: undefined,
      connectorTypeCodes: undefined,
      administrativeAreaIds: undefined,
      minPowerKw: 60,
      openNow: true,
      includeUnknownOpeningHours: true,
      hasPrice: true,
      bookable: true,
    });
  });
});
