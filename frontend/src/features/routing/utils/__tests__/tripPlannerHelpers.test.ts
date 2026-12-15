import { describe, expect, it } from 'vitest';

import type { UserVehicleResponse } from '@/features/auth';
import type { TripPlannerDraftState } from '@/features/routing/context/routingSessionContext';
import {
  estimateRemainingRangeKm,
  mapPresetToTripPatch,
  mapUserVehicleToTripPatch,
  validateTripEnergyDraft,
} from '@/features/routing/utils/tripPlannerHelpers';
import {
  RankingPriorityPreset,
  RouteObjective,
  VehicleProfileCode,
} from '@/shared/constants/evEnums';
import {
  getConnectorOptionsForProfile,
  getDefaultPresetForProfile,
  getPresetsForProfile,
  isConnectorCompatibleWithProfile,
  VN_EV_VEHICLE_PRESETS,
} from '@/shared/constants/evVehiclePresets';

const VALID_DRAFT: TripPlannerDraftState = {
  vehicleSource: 'preset',
  selectedUserVehicleId: null,
  selectedPresetId: 'vf-e34',
  vehicleProfile: VehicleProfileCode.CAR,
  routeObjective: RouteObjective.FASTEST,
  batteryCapacityKwh: 41.9,
  currentSocPercent: 35,
  minArrivalSocPercent: 15,
  targetChargeSocPercent: 80,
  consumptionKwhPer100Km: 15.5,
  maxVehicleChargePowerKw: 60,
  preferredConnectorCode: 'CCS2',
  corridorBufferMeters: 3_000,
  maxStops: 3,
  openNow: true,
  rankingPreset: RankingPriorityPreset.BALANCED,
};

describe('tripPlannerHelpers', () => {
  it('estimates remaining driving range accurately in km', () => {
    // 60 kWh at 50% = 30 kWh usable; at 15 kWh/100km => 200 km
    expect(estimateRemainingRangeKm(60, 50, 15)).toBeCloseTo(200, 5);
    expect(estimateRemainingRangeKm(0, 50, 15)).toBeNull();
    expect(estimateRemainingRangeKm(60, 50, 0)).toBeNull();
  });

  it('maps IAM user vehicle (consumptionKwhPer100km) to routing trip energy draft', () => {
    const vehicle: UserVehicleResponse = {
      id: 'veh-1',
      nickname: 'VF 8 nhà mình',
      vehicleProfileCode: VehicleProfileCode.CAR,
      batteryCapacityKwh: 87.7,
      consumptionKwhPer100km: 19.5,
      preferredConnectorCode: 'CCS2',
      isDefault: true,
      createdAt: '2026-01-01T00:00:00Z',
      updatedAt: '2026-01-01T00:00:00Z',
    };

    const patch = mapUserVehicleToTripPatch(vehicle);
    expect(patch.vehicleSource).toBe('user-vehicle');
    expect(patch.selectedUserVehicleId).toBe('veh-1');
    expect(patch.consumptionKwhPer100Km).toBe(19.5);
    expect(patch.batteryCapacityKwh).toBe(87.7);
    expect(patch.preferredConnectorCode).toBe('CCS2');
  });

  it('maps VN EV preset to trip draft cleanly', () => {
    const klara = VN_EV_VEHICLE_PRESETS.find((item) => item.id === 'klara-s')!;
    const patch = mapPresetToTripPatch(klara);
    expect(patch.vehicleSource).toBe('preset');
    expect(patch.vehicleProfile).toBe(VehicleProfileCode.MOTORCYCLE);
    expect(patch.preferredConnectorCode).toBe('');
  });

  it('validates battery constraints against routing-service OpenAPI limits', () => {
    expect(validateTripEnergyDraft(VALID_DRAFT).valid).toBe(true);

    expect(
      validateTripEnergyDraft({
        ...VALID_DRAFT,
        minArrivalSocPercent: 50,
        targetChargeSocPercent: 50,
      }).valid,
    ).toBe(false);

    expect(
      validateTripEnergyDraft({
        ...VALID_DRAFT,
        batteryCapacityKwh: 300,
      }).valid,
    ).toBe(false);

    expect(
      validateTripEnergyDraft({
        ...VALID_DRAFT,
        currentSocPercent: 0,
      }).valid,
    ).toBe(false);
  });

  it('keeps vehicle profile presets and connector options strictly synchronized', () => {
    const cars = getPresetsForProfile(VehicleProfileCode.CAR);
    const motorcycles = getPresetsForProfile(VehicleProfileCode.MOTORCYCLE);

    expect(cars.length).toBeGreaterThanOrEqual(10);
    expect(motorcycles.length).toBeGreaterThanOrEqual(8);
    expect(cars.every((item) => item.vehicleProfileCode === VehicleProfileCode.CAR)).toBe(true);
    expect(
      motorcycles.every((item) => item.vehicleProfileCode === VehicleProfileCode.MOTORCYCLE),
    ).toBe(true);

    expect(getDefaultPresetForProfile(VehicleProfileCode.CAR).vehicleProfileCode).toBe(
      VehicleProfileCode.CAR,
    );
    expect(getDefaultPresetForProfile(VehicleProfileCode.MOTORCYCLE).vehicleProfileCode).toBe(
      VehicleProfileCode.MOTORCYCLE,
    );

    expect(isConnectorCompatibleWithProfile('CCS2', VehicleProfileCode.CAR)).toBe(true);
    expect(isConnectorCompatibleWithProfile('CCS2', VehicleProfileCode.MOTORCYCLE)).toBe(false);
    expect(isConnectorCompatibleWithProfile('VINFAST_MOTO', VehicleProfileCode.CAR)).toBe(false);
    expect(
      getConnectorOptionsForProfile(VehicleProfileCode.MOTORCYCLE).some((o) => o.value === 'CCS2'),
    ).toBe(false);
  });
});
