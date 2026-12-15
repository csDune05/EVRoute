import type {
  AdministrativeArea,
  ConnectorType,
  Operator,
} from '@/features/stations/types/station.types';
import { API_PREFIX, httpClient } from '@/shared/api/httpClient';

export async function fetchOperators(signal?: AbortSignal): Promise<Operator[]> {
  const response = await httpClient.get<Operator[]>(`${API_PREFIX.CHARGING}/operators`, {
    signal,
  });

  return response.data;
}

export async function fetchConnectorTypes(signal?: AbortSignal): Promise<ConnectorType[]> {
  const response = await httpClient.get<ConnectorType[]>(
    `${API_PREFIX.CHARGING}/connector-types`,
    {
      signal,
    },
  );

  return response.data;
}

export async function fetchAdministrativeAreas(
  signal?: AbortSignal,
): Promise<AdministrativeArea[]> {
  const response = await httpClient.get<AdministrativeArea[]>(
    `${API_PREFIX.CHARGING}/administrative-areas`,
    {
      params: {
        cityName: 'Hà Nội',
        activeOnly: true,
      },
      signal,
    },
  );

  return response.data;
}
