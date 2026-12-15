import type { StationMapPin } from '@/features/stations/types/station.types';
import { StationServiceType, StationStatus } from '@/shared/constants/evEnums';

export type StationPinCategory = 'car' | 'motorbike' | 'swap' | 'default';

export interface PinVisualStyle {
  fillColor: string;
  strokeColor: string;
  fillOpacity: number;
  category: StationPinCategory;
}

const PIN_PALETTE = {
  carCharging: '#059669',
  motorbikeCharging: '#0284c7',
  batterySwap: '#d97706',
  maintenance: '#d97706',
  inactive: '#e11d48',
  unknown: '#475569',
  borderLight: '#ffffff',
} as const;

export function getStationPinCategory(pin: StationMapPin): StationPinCategory {
  if (pin.serviceTypes.includes(StationServiceType.CAR_CHARGING)) {
    return 'car';
  }

  if (pin.serviceTypes.includes(StationServiceType.MOTORBIKE_CHARGING)) {
    return 'motorbike';
  }

  if (pin.serviceTypes.includes(StationServiceType.BATTERY_SWAP)) {
    return 'swap';
  }

  return 'default';
}

export function getStationPinStyle(pin: StationMapPin, isSelected: boolean): PinVisualStyle {
  const category = getStationPinCategory(pin);
  let fillColor: string = PIN_PALETTE.unknown;

  if (pin.status === StationStatus.INACTIVE) {
    fillColor = PIN_PALETTE.inactive;
  } else if (
    pin.status === StationStatus.MAINTENANCE ||
    pin.status === StationStatus.TEMPORARILY_CLOSED
  ) {
    fillColor = PIN_PALETTE.maintenance;
  } else if (category === 'car') {
    fillColor = PIN_PALETTE.carCharging;
  } else if (category === 'motorbike') {
    fillColor = PIN_PALETTE.motorbikeCharging;
  } else if (category === 'swap') {
    fillColor = PIN_PALETTE.batterySwap;
  }

  return {
    fillColor,
    strokeColor: PIN_PALETTE.borderLight,
    fillOpacity: isSelected ? 1 : 0.92,
    category,
  };
}

function getCategoryGlyphSvg(category: StationPinCategory): string {
  switch (category) {
    case 'car':
      // Clean minimal car glyph (stroke 1.9, white)
      return '<g transform="translate(10.5, 9.5) scale(0.625)" fill="none" stroke="#ffffff" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="M19 17h2c.6 0 1-.4 1-1v-3c0-.9-.7-1.7-1.5-1.9C18.7 10.6 16 10 16 10s-1.3-1.4-2.2-2.3c-.5-.4-1.1-.7-1.8-.7H5c-.6 0-1.1.4-1.4.9l-1.4 2.9A3.7 3.7 0 0 0 2 12v4c0 .6.4 1 1 1h2"/><circle cx="7" cy="17" r="2"/><path d="M9 17h6"/><circle cx="17" cy="17" r="2"/></g>';
    case 'motorbike':
      // Clean minimal motorbike/scooter glyph (stroke 1.9, white)
      return '<g transform="translate(10.5, 9.5) scale(0.625)" fill="none" stroke="#ffffff" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><circle cx="18.5" cy="17.5" r="3.5"/><circle cx="5.5" cy="17.5" r="3.5"/><circle cx="15" cy="5" r="1"/><path d="M12 17.5V14l-3-3 4-3 2 3h2"/></g>';
    case 'swap':
      // Clean minimal battery-charging swap glyph (stroke 1.9, white)
      return '<g transform="translate(10.5, 9.5) scale(0.625)" fill="none" stroke="#ffffff" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="M15 7h1a2 2 0 0 1 2 2v6a2 2 0 0 1-2 2h-2"/><path d="M6 7H4a2 2 0 0 0-2 2v6a2 2 0 0 0 2 2h1"/><path d="m11 7-3 5h4l-3 5"/><line x1="22" x2="22" y1="11" y2="13"/></g>';
    case 'default':
      // Clean EV charging pillar glyph
      return '<g transform="translate(10.5, 9.5) scale(0.625)" fill="none" stroke="#ffffff" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="M13 2 3 14h9l-1 8 10-12h-9l1-8z"/></g>';
  }
}

/**
 * Builds refined teardrop SVG markup for the single selected station pin.
 * Uses a clean white outline, subtle ground shadow, and a centered service glyph
 * (car, motorbike, or battery swap) without flashy colors or heavy dark borders.
 */
export function buildSelectedStationPinHtml(pin: StationMapPin): string {
  const style = getStationPinStyle(pin, true);
  const glyph = getCategoryGlyphSvg(style.category);

  return [
    '<div class="ev-selected-pin-inner">',
    '<svg width="36" height="44" viewBox="0 0 36 44" fill="none" xmlns="http://www.w3.org/2000/svg">',
    '<ellipse cx="18" cy="41.2" rx="6.5" ry="2.2" fill="rgba(15, 23, 42, 0.22)"/>',
    `<path d="M18 2C9.7157 2 3 8.7157 3 17C3 26.8 14.9 37.3 17.28 39.32C17.69 39.67 18.31 39.67 18.72 39.32C21.1 37.3 33 26.8 33 17C33 8.7157 26.2843 2 18 2Z" fill="${style.fillColor}" stroke="#ffffff" stroke-width="2.4"/>`,
    glyph,
    '</svg>',
    '</div>',
  ].join('');
}
