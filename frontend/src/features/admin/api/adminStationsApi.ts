import type {
  StationImageResponse,
  StationWriteRequest,
  UpdateStationAvailabilityRequest,
} from '@/features/admin/types/admin.types';
import type { StationAvailability, StationDetail } from '@/features/stations';
import { API_PREFIX, httpClient } from '@/shared/api/httpClient';

export async function createAdminStation(payload: StationWriteRequest): Promise<StationDetail> {
  const response = await httpClient.post<StationDetail>(
    `${API_PREFIX.CHARGING}/admin/stations`,
    payload,
  );

  return response.data;
}

export async function updateAdminStation(
  stationId: string,
  payload: StationWriteRequest,
): Promise<StationDetail> {
  const response = await httpClient.put<StationDetail>(
    `${API_PREFIX.CHARGING}/admin/stations/${encodeURIComponent(stationId)}`,
    payload,
  );

  return response.data;
}

export async function deactivateAdminStation(stationId: string): Promise<void> {
  await httpClient.delete(
    `${API_PREFIX.CHARGING}/admin/stations/${encodeURIComponent(stationId)}`,
  );
}

export async function patchAdminStationAvailability(
  stationId: string,
  payload: UpdateStationAvailabilityRequest,
): Promise<StationAvailability> {
  const response = await httpClient.patch<StationAvailability>(
    `${API_PREFIX.CHARGING}/admin/stations/${encodeURIComponent(stationId)}/availability`,
    payload,
  );

  return response.data;
}

export async function uploadAdminStationImage(
  stationId: string,
  file: File,
): Promise<StationImageResponse> {
  const formData = new FormData();
  formData.append('file', file);

  const response = await httpClient.post<StationImageResponse>(
    `${API_PREFIX.CHARGING}/admin/stations/${encodeURIComponent(stationId)}/image`,
    formData,
  );

  return response.data;
}

export async function deleteAdminStationImage(stationId: string): Promise<void> {
  await httpClient.delete(
    `${API_PREFIX.CHARGING}/admin/stations/${encodeURIComponent(stationId)}/image`,
  );
}
