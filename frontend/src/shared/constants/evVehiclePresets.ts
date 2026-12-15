import { VehicleProfileCode } from '@/shared/constants/evEnums';

export interface EvVehiclePreset {
  id: string;
  name: string;
  shortName: string;
  vehicleProfileCode: VehicleProfileCode;
  batteryCapacityKwh: number;
  consumptionKwhPer100Km: number;
  preferredConnectorCode: string | null;
  maxVehicleChargePowerKw: number | null;
}

/**
 * Các mẫu xe điện phổ biến tại Việt Nam dùng để chọn nhanh khi lập hành trình
 * (Khách vãng lai) hoặc điền nhanh thông số khi thêm xe cá nhân.
 */
export const VN_EV_VEHICLE_PRESETS: readonly EvVehiclePreset[] = [
  {
    id: 'vf-8',
    name: 'VinFast VF 8',
    shortName: 'VF 8',
    vehicleProfileCode: VehicleProfileCode.CAR,
    batteryCapacityKwh: 87.7,
    consumptionKwhPer100Km: 19.5,
    preferredConnectorCode: 'CCS2',
    maxVehicleChargePowerKw: 150,
  },
  {
    id: 'vf-e34',
    name: 'VinFast VF e34',
    shortName: 'VF e34',
    vehicleProfileCode: VehicleProfileCode.CAR,
    batteryCapacityKwh: 41.9,
    consumptionKwhPer100Km: 15.5,
    preferredConnectorCode: 'CCS2',
    maxVehicleChargePowerKw: 60,
  },
  {
    id: 'vf-5',
    name: 'VinFast VF 5 Plus',
    shortName: 'VF 5',
    vehicleProfileCode: VehicleProfileCode.CAR,
    batteryCapacityKwh: 37.2,
    consumptionKwhPer100Km: 13.5,
    preferredConnectorCode: 'CCS2',
    maxVehicleChargePowerKw: 60,
  },
  {
    id: 'vf-3',
    name: 'VinFast VF 3',
    shortName: 'VF 3',
    vehicleProfileCode: VehicleProfileCode.CAR,
    batteryCapacityKwh: 18.6,
    consumptionKwhPer100Km: 10.5,
    preferredConnectorCode: 'CCS2',
    maxVehicleChargePowerKw: 30,
  },
  {
    id: 'klara-s',
    name: 'VinFast Klara S',
    shortName: 'Klara S',
    vehicleProfileCode: VehicleProfileCode.MOTORCYCLE,
    batteryCapacityKwh: 3.5,
    consumptionKwhPer100Km: 2.2,
    preferredConnectorCode: null,
    maxVehicleChargePowerKw: 1.2,
  },
  {
    id: 'datbike-quantum',
    name: 'Dat Bike Quantum',
    shortName: 'Quantum',
    vehicleProfileCode: VehicleProfileCode.MOTORCYCLE,
    batteryCapacityKwh: 7.0,
    consumptionKwhPer100Km: 2.8,
    preferredConnectorCode: null,
    maxVehicleChargePowerKw: 1.8,
  },
] as const;

export interface ConnectorOption {
  value: string;
  label: string;
}

export const CAR_CONNECTOR_OPTIONS: readonly ConnectorOption[] = [
  { value: '', label: 'Không giới hạn cổng' },
  { value: 'CCS2', label: 'CCS2 (Sạc nhanh DC)' },
  { value: 'TYPE2', label: 'Type 2 (Sạc AC)' },
  { value: 'CHADEMO', label: 'CHAdeMO' },
  { value: 'GBT_DC', label: 'GB/T DC' },
] as const;

export const MOTORCYCLE_CONNECTOR_OPTIONS: readonly ConnectorOption[] = [
  { value: '', label: 'Không giới hạn cổng' },
  { value: 'VINFAST_MOTO', label: 'Cổng xe máy điện' },
] as const;

export function getConnectorOptionsForProfile(
  profile: VehicleProfileCode,
): readonly ConnectorOption[] {
  return profile === VehicleProfileCode.CAR ? CAR_CONNECTOR_OPTIONS : MOTORCYCLE_CONNECTOR_OPTIONS;
}

export function isConnectorCompatibleWithProfile(
  connectorCode: string,
  profile: VehicleProfileCode,
): boolean {
  if (!connectorCode) {
    return true;
  }

  return getConnectorOptionsForProfile(profile).some((option) => option.value === connectorCode);
}

export function getPresetsForProfile(profile: VehicleProfileCode): EvVehiclePreset[] {
  return VN_EV_VEHICLE_PRESETS.filter((preset) => preset.vehicleProfileCode === profile);
}

export function getDefaultPresetForProfile(profile: VehicleProfileCode): EvVehiclePreset {
  const matching = getPresetsForProfile(profile);

  return matching[0] ?? VN_EV_VEHICLE_PRESETS[0];
}
