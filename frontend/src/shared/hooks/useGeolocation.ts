import { useCallback, useState } from 'react';

import type { GeoPoint } from '@/shared/types/common.types';

export interface GeolocationState {
  position: GeoPoint | null;
  accuracyMeters: number | null;
  isLocating: boolean;
  errorMessage: string | null;
}

export interface UseGeolocationResult extends GeolocationState {
  requestPosition: () => Promise<GeoPoint | null>;
  clearError: () => void;
}

function mapGeolocationError(error: GeolocationPositionError): string {
  switch (error.code) {
    case error.PERMISSION_DENIED:
      return 'Trình duyệt đã từ chối quyền truy cập vị trí. Hãy cấp quyền hoặc chọn tọa độ trực tiếp trên bản đồ.';
    case error.POSITION_UNAVAILABLE:
      return 'Không thể xác định vị trí GPS hiện tại. Vui lòng thử lại hoặc chọn điểm trên bản đồ.';
    case error.TIMEOUT:
      return 'Quá thời gian chờ định vị GPS. Vui lòng thử lại.';
    default:
      return 'Không thể lấy tọa độ GPS hiện tại.';
  }
}

export function useGeolocation(): UseGeolocationResult {
  const [state, setState] = useState<GeolocationState>({
    position: null,
    accuracyMeters: null,
    isLocating: false,
    errorMessage: null,
  });

  const clearError = useCallback(() => {
    setState((prev) => ({ ...prev, errorMessage: null }));
  }, []);

  const requestPosition = useCallback((): Promise<GeoPoint | null> => {
    if (typeof navigator === 'undefined' || !navigator.geolocation) {
      setState((prev) => ({
        ...prev,
        isLocating: false,
        errorMessage: 'Thiết bị hoặc trình duyệt không hỗ trợ định vị GPS.',
      }));

      return Promise.resolve(null);
    }

    setState((prev) => ({
      ...prev,
      isLocating: true,
      errorMessage: null,
    }));

    return new Promise((resolve) => {
      navigator.geolocation.getCurrentPosition(
        (result) => {
          const point: GeoPoint = {
            latitude: Number(result.coords.latitude.toFixed(6)),
            longitude: Number(result.coords.longitude.toFixed(6)),
          };

          setState({
            position: point,
            accuracyMeters: Math.round(result.coords.accuracy),
            isLocating: false,
            errorMessage: null,
          });

          resolve(point);
        },
        (error) => {
          setState((prev) => ({
            ...prev,
            isLocating: false,
            errorMessage: mapGeolocationError(error),
          }));

          resolve(null);
        },
        {
          enableHighAccuracy: false,
          timeout: 5_000,
          maximumAge: 120_000,
        },
      );
    });
  }, []);

  return {
    ...state,
    requestPosition,
    clearError,
  };
}
