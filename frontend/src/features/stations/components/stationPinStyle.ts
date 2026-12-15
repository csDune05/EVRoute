import type { StationMapPin } from '@/features/stations/types/station.types';
import { StationServiceType, StationStatus } from '@/shared/constants/evEnums';

export interface PinVisualStyle {
  fillColor: string;
  strokeColor: string;
  fillOpacity: number;
}

const PIN_PALETTE = {
  carCharging: '#059669',
  motorbikeCharging: '#0284c7',
  batterySwap: '#d97706',
  maintenance: '#d97706',
  inactive: '#e11d48',
  unknown: '#475569',
  borderLight: '#ffffff',
  borderSelected: '#0f172a',
} as const;

export function getStationPinStyle(pin: StationMapPin, isSelected: boolean): PinVisualStyle {
  let fillColor: string = PIN_PALETTE.carCharging;

  if (pin.status === StationStatus.INACTIVE) {
    fillColor = PIN_PALETTE.inactive;
  } else if (
    pin.status === StationStatus.MAINTENANCE ||
    pin.status === StationStatus.TEMPORARILY_CLOSED
  ) {
    fillColor = PIN_PALETTE.maintenance;
  } else if (pin.serviceTypes.includes(StationServiceType.CAR_CHARGING)) {
    fillColor = PIN_PALETTE.carCharging;
  } else if (pin.serviceTypes.includes(StationServiceType.MOTORBIKE_CHARGING)) {
    fillColor = PIN_PALETTE.motorbikeCharging;
  } else if (pin.serviceTypes.includes(StationServiceType.BATTERY_SWAP)) {
    fillColor = PIN_PALETTE.batterySwap;
  } else {
    fillColor = PIN_PALETTE.unknown;
  }

  return {
    fillColor,
    strokeColor: isSelected ? PIN_PALETTE.borderSelected : PIN_PALETTE.borderLight,
    fillOpacity: isSelected ? 1 : 0.9,
  };
}
