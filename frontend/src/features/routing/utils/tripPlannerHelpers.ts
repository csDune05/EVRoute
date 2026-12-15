import type { UserVehicleResponse } from '@/features/auth';
import type { TripPlannerDraftState } from '@/features/routing/context/routingSessionContext';
import type { EvVehiclePreset } from '@/shared/constants/evVehiclePresets';

export interface TripEnergyValidationResult {
  valid: boolean;
  errorMessage: string | null;
}

/**
 * Ước lượng quãng đường khả dụng (km) dựa trên dung lượng pin, mức pin hiện tại
 * và mức tiêu thụ kWh/100km.
 */
export function estimateRemainingRangeKm(
  batteryCapacityKwh: number,
  currentSocPercent: number,
  consumptionKwhPer100Km: number,
): number | null {
  if (
    !Number.isFinite(batteryCapacityKwh) ||
    !Number.isFinite(currentSocPercent) ||
    !Number.isFinite(consumptionKwhPer100Km) ||
    batteryCapacityKwh <= 0 ||
    currentSocPercent <= 0 ||
    consumptionKwhPer100Km <= 0
  ) {
    return null;
  }

  const usableEnergyKwh = (batteryCapacityKwh * currentSocPercent) / 100;

  return (usableEnergyKwh / consumptionKwhPer100Km) * 100;
}

/**
 * Chuyển đổi xe cá nhân lưu trên IAM (trường `consumptionKwhPer100km` viết thường `km`)
 * sang bản nháp thông số năng lượng cho `POST /routing/api/v1/routes/plan-trip`.
 */
export function mapUserVehicleToTripPatch(
  vehicle: UserVehicleResponse,
): Pick<
  TripPlannerDraftState,
  | 'vehicleSource'
  | 'selectedUserVehicleId'
  | 'selectedPresetId'
  | 'vehicleProfile'
  | 'batteryCapacityKwh'
  | 'consumptionKwhPer100Km'
  | 'preferredConnectorCode'
  | 'maxVehicleChargePowerKw'
> {
  return {
    vehicleSource: 'user-vehicle',
    selectedUserVehicleId: vehicle.id,
    selectedPresetId: null,
    vehicleProfile: vehicle.vehicleProfileCode,
    batteryCapacityKwh: vehicle.batteryCapacityKwh,
    consumptionKwhPer100Km: vehicle.consumptionKwhPer100km,
    preferredConnectorCode: vehicle.preferredConnectorCode ?? '',
    maxVehicleChargePowerKw: null,
  };
}

export function mapPresetToTripPatch(
  preset: EvVehiclePreset,
): Pick<
  TripPlannerDraftState,
  | 'vehicleSource'
  | 'selectedUserVehicleId'
  | 'selectedPresetId'
  | 'vehicleProfile'
  | 'batteryCapacityKwh'
  | 'consumptionKwhPer100Km'
  | 'preferredConnectorCode'
  | 'maxVehicleChargePowerKw'
> {
  return {
    vehicleSource: 'preset',
    selectedUserVehicleId: null,
    selectedPresetId: preset.id,
    vehicleProfile: preset.vehicleProfileCode,
    batteryCapacityKwh: preset.batteryCapacityKwh,
    consumptionKwhPer100Km: preset.consumptionKwhPer100Km,
    preferredConnectorCode: preset.preferredConnectorCode ?? '',
    maxVehicleChargePowerKw: preset.maxVehicleChargePowerKw,
  };
}

export function validateTripEnergyDraft(draft: TripPlannerDraftState): TripEnergyValidationResult {
  if (!Number.isFinite(draft.batteryCapacityKwh) || draft.batteryCapacityKwh <= 0 || draft.batteryCapacityKwh > 250) {
    return {
      valid: false,
      errorMessage: 'Dung lượng pin cần nằm trong khoảng từ 0,5 đến 250 kWh.',
    };
  }

  if (
    !Number.isFinite(draft.consumptionKwhPer100Km) ||
    draft.consumptionKwhPer100Km <= 0 ||
    draft.consumptionKwhPer100Km > 100
  ) {
    return {
      valid: false,
      errorMessage: 'Mức tiêu thụ điện cần nằm trong khoảng từ 0,5 đến 100 kWh/100km.',
    };
  }

  if (
    !Number.isFinite(draft.currentSocPercent) ||
    draft.currentSocPercent < 1 ||
    draft.currentSocPercent > 100
  ) {
    return {
      valid: false,
      errorMessage: 'Mức pin hiện tại cần nằm trong khoảng 1% – 100%.',
    };
  }

  if (
    !Number.isFinite(draft.minArrivalSocPercent) ||
    draft.minArrivalSocPercent < 5 ||
    draft.minArrivalSocPercent > 80
  ) {
    return {
      valid: false,
      errorMessage: 'Ngưỡng pin tối thiểu khi đến cần nằm trong khoảng 5% – 80%.',
    };
  }

  if (
    !Number.isFinite(draft.targetChargeSocPercent) ||
    draft.targetChargeSocPercent < 20 ||
    draft.targetChargeSocPercent > 100
  ) {
    return {
      valid: false,
      errorMessage: 'Mức pin sạc mục tiêu cần nằm trong khoảng 20% – 100%.',
    };
  }

  if (draft.targetChargeSocPercent <= draft.minArrivalSocPercent) {
    return {
      valid: false,
      errorMessage: 'Mức pin sạc mục tiêu phải lớn hơn ngưỡng pin tối thiểu khi đến.',
    };
  }

  return { valid: true, errorMessage: null };
}
