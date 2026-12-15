import { PRICE_TYPE_LABELS } from '@/shared/constants/labels';

import type { ServicePriceType } from '@/shared/constants/evEnums';

const VND_FORMATTER = new Intl.NumberFormat('vi-VN', {
  maximumFractionDigits: 0,
});

const DECIMAL_ONE_FORMATTER = new Intl.NumberFormat('vi-VN', {
  minimumFractionDigits: 0,
  maximumFractionDigits: 1,
});

const DATETIME_FORMATTER = new Intl.DateTimeFormat('vi-VN', {
  day: '2-digit',
  month: '2-digit',
  year: 'numeric',
  hour: '2-digit',
  minute: '2-digit',
});

export const UNKNOWN_VALUE_TEXT = 'Chưa có dữ liệu';

export function formatDistance(meters: number | null | undefined): string {
  if (meters === null || meters === undefined || !Number.isFinite(meters)) {
    return '—';
  }

  if (meters < 1000) {
    return `${Math.round(meters)} m`;
  }

  return `${DECIMAL_ONE_FORMATTER.format(meters / 1000)} km`;
}

export function formatDuration(seconds: number | null | undefined): string {
  if (seconds === null || seconds === undefined || !Number.isFinite(seconds)) {
    return '—';
  }

  const totalMinutes = Math.max(1, Math.round(seconds / 60));
  if (seconds < 60) {
    return `${Math.max(0, Math.round(seconds))} giây`;
  }

  const hours = Math.floor(totalMinutes / 60);
  const minutes = totalMinutes % 60;
  if (hours === 0) {
    return `${minutes} phút`;
  }

  return minutes > 0 ? `${hours} giờ ${minutes} phút` : `${hours} giờ`;
}

export function formatPowerKw(powerKw: number | null | undefined): string {
  if (powerKw === null || powerKw === undefined || !Number.isFinite(powerKw)) {
    return 'Chưa rõ công suất';
  }

  return `${DECIMAL_ONE_FORMATTER.format(powerKw)} kW`;
}

export function formatPrice(
  amount: number | null | undefined,
  priceType?: ServicePriceType | null,
  currency?: string | null,
): string {
  if (amount === null || amount === undefined || !Number.isFinite(amount)) {
    return 'Chưa cập nhật giá';
  }

  const formattedAmount = VND_FORMATTER.format(amount);
  if (priceType && PRICE_TYPE_LABELS[priceType]) {
    return `${formattedAmount} ${PRICE_TYPE_LABELS[priceType]}`;
  }

  return `${formattedAmount} ${currency || 'VND'}`;
}

export function formatSocPercent(soc: number | null | undefined): string {
  if (soc === null || soc === undefined || !Number.isFinite(soc)) {
    return '—';
  }

  return `${DECIMAL_ONE_FORMATTER.format(soc)}%`;
}

export function formatEnergyKwh(kwh: number | null | undefined): string {
  if (kwh === null || kwh === undefined || !Number.isFinite(kwh)) {
    return '—';
  }

  return `${DECIMAL_ONE_FORMATTER.format(kwh)} kWh`;
}

export function formatScorePercent(score: number | null | undefined): string {
  if (score === null || score === undefined || !Number.isFinite(score)) {
    return '—';
  }

  return `${Math.round(score * 100)}%`;
}

export function formatDateTime(isoString: string | null | undefined): string {
  if (!isoString) {
    return UNKNOWN_VALUE_TEXT;
  }

  const date = new Date(isoString);
  if (Number.isNaN(date.getTime())) {
    return UNKNOWN_VALUE_TEXT;
  }

  return DATETIME_FORMATTER.format(date);
}
