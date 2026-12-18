import type {
  ChargingCapabilityWriteRequest,
  ServicePriceWriteRequest,
  StationServiceWriteRequest,
  StationWriteRequest,
  SwapCapabilityWriteRequest,
} from '@/features/admin/types/admin.types';
import type { StationDetail } from '@/features/stations';

/**
 * Chuyển đổi hồ sơ chi tiết trạm (StationDetail) sang StationWriteRequest
 * để khi chỉnh sửa không làm mất giờ mở cửa, năng lực sạc/đổi pin hay bảng giá hiện có.
 */
export function mapStationDetailToWriteRequest(detail: StationDetail): StationWriteRequest {
  const services: StationServiceWriteRequest[] = detail.services.map((service) => {
    const chargingCapabilities: ChargingCapabilityWriteRequest[] =
      service.chargingCapabilities.map((cap) => ({
        connectorTypeCode: cap.connectorType?.code ?? null,
        currentType: cap.currentType,
        maxPowerKw: cap.maxPowerKw,
        totalChargerCount: cap.totalChargerCount,
        operationalChargerCount: cap.operationalChargerCount,
        totalPortCount: cap.totalPortCount,
        operationalPortCount: cap.operationalPortCount,
        availablePortCount: cap.availablePortCount,
        availabilityObservedAt: cap.availabilityObservedAt,
      }));

    const swapCapabilities: SwapCapabilityWriteRequest[] = service.swapCapabilities.map((cap) => ({
      compatibleBatteryType: cap.compatibleBatteryType,
      batteryCapacityKwh: cap.batteryCapacityKwh,
      totalCabinetCount: cap.totalCabinetCount,
      operationalCabinetCount: cap.operationalCabinetCount,
      totalSlotCount: cap.totalSlotCount,
      operationalSlotCount: cap.operationalSlotCount,
      readyBatteryCount: cap.readyBatteryCount,
      availabilityObservedAt: cap.availabilityObservedAt,
    }));

    const prices: ServicePriceWriteRequest[] = service.prices.map((price) => ({
      priceType: price.priceType,
      amount: price.money.amount,
      currency: price.money.currency || 'VND',
      startTime: price.startTime,
      endTime: price.endTime,
      description: price.description,
    }));

    return {
      operatorId: service.operator.id,
      serviceType: service.serviceType,
      status: service.status,
      chargingCapabilities,
      swapCapabilities,
      prices,
    };
  });

  return {
    name: detail.name,
    address: detail.address,
    location: detail.location,
    administrativeAreaId: detail.administrativeArea?.id ?? null,
    timezone: detail.timezone || 'Asia/Ho_Chi_Minh',
    phoneNumber: detail.phoneNumber,
    imageUrl: detail.imageUrl,
    status: detail.status,
    bookable: Boolean(detail.bookable),
    lastVerifiedAt: detail.lastVerifiedAt,
    openingHours: detail.openingHours,
    services,
  };
}

export function validateAvailabilityCounts(
  available: number | null,
  operational: number | null,
  total?: number | null,
): string | null {
  if (available !== null && (!Number.isInteger(available) || available < 0)) {
    return 'Số chỗ trống / pin sẵn phải là số nguyên không âm.';
  }

  if (operational !== null && (!Number.isInteger(operational) || operational < 0)) {
    return 'Số đang vận hành phải là số nguyên không âm.';
  }

  if (available !== null && operational !== null && available > operational) {
    return 'Số chỗ trống không được lớn hơn số đang vận hành.';
  }

  if (operational !== null && total !== null && total !== undefined && operational > total) {
    return `Số đang vận hành không được vượt quá tổng sức chứa (${total}).`;
  }

  if (available !== null && total !== null && total !== undefined && available > total) {
    return `Số chỗ trống không được vượt quá tổng sức chứa (${total}).`;
  }

  return null;
}

export function parseNullableNonNegativeInt(raw: string): number | null {
  const trimmed = raw.trim();
  if (trimmed === '') {
    return null;
  }

  const parsed = Number(trimmed);
  if (!Number.isFinite(parsed)) {
    return Number.NaN;
  }

  return parsed;
}
