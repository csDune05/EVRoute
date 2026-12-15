import { VehicleProfileCode } from '@/shared/constants/evEnums';

export interface EvVehiclePreset {
  id: string;
  brand: string;
  name: string;
  shortName: string;
  vehicleProfileCode: VehicleProfileCode;
  batteryCapacityKwh: number;
  consumptionKwhPer100Km: number;
  preferredConnectorCode: string | null;
  maxVehicleChargePowerKw: number | null;
}

/**
 * Danh mục các mẫu ô tô điện và xe máy điện phổ biến tại Việt Nam
 * dùng để chọn nhanh khi lập kế hoạch hành trình hoặc điền nhanh thông số xe cá nhân.
 */
export const VN_EV_VEHICLE_PRESETS: readonly EvVehiclePreset[] = [
  // Ô tô điện phổ biến tại Việt Nam
  {
    id: 'vf-3',
    brand: 'VinFast',
    name: 'VinFast VF 3',
    shortName: 'VinFast VF 3',
    vehicleProfileCode: VehicleProfileCode.CAR,
    batteryCapacityKwh: 18.6,
    consumptionKwhPer100Km: 9.0,
    preferredConnectorCode: 'CCS2',
    maxVehicleChargePowerKw: 30,
  },
  {
    id: 'vf-5',
    brand: 'VinFast',
    name: 'VinFast VF 5 Plus',
    shortName: 'VinFast VF 5',
    vehicleProfileCode: VehicleProfileCode.CAR,
    batteryCapacityKwh: 37.2,
    consumptionKwhPer100Km: 12.5,
    preferredConnectorCode: 'CCS2',
    maxVehicleChargePowerKw: 60,
  },
  {
    id: 'vf-e34',
    brand: 'VinFast',
    name: 'VinFast VF e34',
    shortName: 'VinFast VF e34',
    vehicleProfileCode: VehicleProfileCode.CAR,
    batteryCapacityKwh: 41.9,
    consumptionKwhPer100Km: 14.8,
    preferredConnectorCode: 'CCS2',
    maxVehicleChargePowerKw: 60,
  },
  {
    id: 'vf-6',
    brand: 'VinFast',
    name: 'VinFast VF 6 Plus',
    shortName: 'VinFast VF 6',
    vehicleProfileCode: VehicleProfileCode.CAR,
    batteryCapacityKwh: 59.6,
    consumptionKwhPer100Km: 15.6,
    preferredConnectorCode: 'CCS2',
    maxVehicleChargePowerKw: 100,
  },
  {
    id: 'vf-7',
    brand: 'VinFast',
    name: 'VinFast VF 7 Plus',
    shortName: 'VinFast VF 7',
    vehicleProfileCode: VehicleProfileCode.CAR,
    batteryCapacityKwh: 75.3,
    consumptionKwhPer100Km: 17.5,
    preferredConnectorCode: 'CCS2',
    maxVehicleChargePowerKw: 150,
  },
  {
    id: 'vf-8',
    brand: 'VinFast',
    name: 'VinFast VF 8',
    shortName: 'VinFast VF 8',
    vehicleProfileCode: VehicleProfileCode.CAR,
    batteryCapacityKwh: 87.7,
    consumptionKwhPer100Km: 19.5,
    preferredConnectorCode: 'CCS2',
    maxVehicleChargePowerKw: 150,
  },
  {
    id: 'vf-9',
    brand: 'VinFast',
    name: 'VinFast VF 9 Plus',
    shortName: 'VinFast VF 9',
    vehicleProfileCode: VehicleProfileCode.CAR,
    batteryCapacityKwh: 123.0,
    consumptionKwhPer100Km: 23.5,
    preferredConnectorCode: 'CCS2',
    maxVehicleChargePowerKw: 160,
  },
  {
    id: 'wuling-mini-ev',
    brand: 'Wuling',
    name: 'Wuling Mini EV',
    shortName: 'Wuling Mini EV',
    vehicleProfileCode: VehicleProfileCode.CAR,
    batteryCapacityKwh: 13.9,
    consumptionKwhPer100Km: 8.5,
    preferredConnectorCode: 'TYPE2',
    maxVehicleChargePowerKw: 3.3,
  },
  {
    id: 'byd-dolphin',
    brand: 'BYD',
    name: 'BYD Dolphin',
    shortName: 'BYD Dolphin',
    vehicleProfileCode: VehicleProfileCode.CAR,
    batteryCapacityKwh: 44.9,
    consumptionKwhPer100Km: 13.2,
    preferredConnectorCode: 'CCS2',
    maxVehicleChargePowerKw: 60,
  },
  {
    id: 'byd-atto-3',
    brand: 'BYD',
    name: 'BYD Atto 3',
    shortName: 'BYD Atto 3',
    vehicleProfileCode: VehicleProfileCode.CAR,
    batteryCapacityKwh: 60.5,
    consumptionKwhPer100Km: 15.0,
    preferredConnectorCode: 'CCS2',
    maxVehicleChargePowerKw: 88,
  },
  {
    id: 'byd-seal',
    brand: 'BYD',
    name: 'BYD Seal',
    shortName: 'BYD Seal',
    vehicleProfileCode: VehicleProfileCode.CAR,
    batteryCapacityKwh: 82.5,
    consumptionKwhPer100Km: 15.8,
    preferredConnectorCode: 'CCS2',
    maxVehicleChargePowerKw: 150,
  },
  {
    id: 'hyundai-ioniq-5',
    brand: 'Hyundai',
    name: 'Hyundai IONIQ 5',
    shortName: 'Hyundai IONIQ 5',
    vehicleProfileCode: VehicleProfileCode.CAR,
    batteryCapacityKwh: 72.6,
    consumptionKwhPer100Km: 16.8,
    preferredConnectorCode: 'CCS2',
    maxVehicleChargePowerKw: 220,
  },

  // Xe máy điện phổ biến tại Việt Nam
  {
    id: 'vinfast-evo200',
    brand: 'VinFast',
    name: 'VinFast Evo200',
    shortName: 'VinFast Evo200',
    vehicleProfileCode: VehicleProfileCode.MOTORCYCLE,
    batteryCapacityKwh: 3.5,
    consumptionKwhPer100Km: 1.8,
    preferredConnectorCode: null,
    maxVehicleChargePowerKw: 1.0,
  },
  {
    id: 'vinfast-feliz-s',
    brand: 'VinFast',
    name: 'VinFast Feliz S',
    shortName: 'VinFast Feliz S',
    vehicleProfileCode: VehicleProfileCode.MOTORCYCLE,
    batteryCapacityKwh: 3.5,
    consumptionKwhPer100Km: 1.9,
    preferredConnectorCode: null,
    maxVehicleChargePowerKw: 1.0,
  },
  {
    id: 'klara-s',
    brand: 'VinFast',
    name: 'VinFast Klara S',
    shortName: 'VinFast Klara S',
    vehicleProfileCode: VehicleProfileCode.MOTORCYCLE,
    batteryCapacityKwh: 3.5,
    consumptionKwhPer100Km: 2.0,
    preferredConnectorCode: null,
    maxVehicleChargePowerKw: 1.0,
  },
  {
    id: 'vinfast-vento-s',
    brand: 'VinFast',
    name: 'VinFast Vento S',
    shortName: 'VinFast Vento S',
    vehicleProfileCode: VehicleProfileCode.MOTORCYCLE,
    batteryCapacityKwh: 3.5,
    consumptionKwhPer100Km: 2.2,
    preferredConnectorCode: null,
    maxVehicleChargePowerKw: 1.0,
  },
  {
    id: 'vinfast-theon-s',
    brand: 'VinFast',
    name: 'VinFast Theon S',
    shortName: 'VinFast Theon S',
    vehicleProfileCode: VehicleProfileCode.MOTORCYCLE,
    batteryCapacityKwh: 3.5,
    consumptionKwhPer100Km: 2.4,
    preferredConnectorCode: null,
    maxVehicleChargePowerKw: 1.0,
  },
  {
    id: 'datbike-quantum',
    brand: 'Dat Bike',
    name: 'Dat Bike Quantum',
    shortName: 'Dat Bike Quantum',
    vehicleProfileCode: VehicleProfileCode.MOTORCYCLE,
    batteryCapacityKwh: 7.0,
    consumptionKwhPer100Km: 2.6,
    preferredConnectorCode: null,
    maxVehicleChargePowerKw: 1.8,
  },
  {
    id: 'datbike-weaver-pp',
    brand: 'Dat Bike',
    name: 'Dat Bike Weaver++',
    shortName: 'Dat Bike Weaver++',
    vehicleProfileCode: VehicleProfileCode.MOTORCYCLE,
    batteryCapacityKwh: 5.2,
    consumptionKwhPer100Km: 2.6,
    preferredConnectorCode: null,
    maxVehicleChargePowerKw: 1.8,
  },
  {
    id: 'selex-camel-2',
    brand: 'Selex',
    name: 'Selex Camel 2',
    shortName: 'Selex Camel 2',
    vehicleProfileCode: VehicleProfileCode.MOTORCYCLE,
    batteryCapacityKwh: 4.5,
    consumptionKwhPer100Km: 2.8,
    preferredConnectorCode: null,
    maxVehicleChargePowerKw: 1.5,
  },
  {
    id: 'yadea-voltguard',
    brand: 'Yadea',
    name: 'Yadea Voltguard',
    shortName: 'Yadea Voltguard',
    vehicleProfileCode: VehicleProfileCode.MOTORCYCLE,
    batteryCapacityKwh: 2.2,
    consumptionKwhPer100Km: 2.2,
    preferredConnectorCode: null,
    maxVehicleChargePowerKw: 0.5,
  },
  {
    id: 'honda-icon-e',
    brand: 'Honda',
    name: 'Honda ICON e:',
    shortName: 'Honda ICON e:',
    vehicleProfileCode: VehicleProfileCode.MOTORCYCLE,
    batteryCapacityKwh: 1.5,
    consumptionKwhPer100Km: 2.1,
    preferredConnectorCode: null,
    maxVehicleChargePowerKw: 0.4,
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
  const preferred =
    profile === VehicleProfileCode.CAR
      ? matching.find((item) => item.id === 'vf-e34')
      : matching.find((item) => item.id === 'klara-s');

  return preferred ?? matching[0] ?? VN_EV_VEHICLE_PRESETS[0];
}
