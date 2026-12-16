import { API_PREFIX, httpClient } from '@/shared/api/httpClient';

import type { HealthStatusResponse } from '@/shared/types/common.types';

export interface SystemHealthSnapshot {
  gatewayOk: boolean;
  chargingOk: boolean;
  routingOk: boolean;
  iamOk: boolean;
  assistantOk: boolean;
  checkedAt: string;
}

async function pingEndpoint(path: string, signal?: AbortSignal): Promise<boolean> {
  try {
    const response = await httpClient.get<HealthStatusResponse>(path, {
      signal,
      timeout: 5_000,
    });

    return response.data?.status === 'ok';
  } catch {
    return false;
  }
}

export async function fetchSystemHealth(signal?: AbortSignal): Promise<SystemHealthSnapshot> {
  const [gatewayOk, chargingOk, routingOk, iamOk, assistantOk] = await Promise.all([
    pingEndpoint('/health', signal),
    pingEndpoint(`${API_PREFIX.CHARGING}/health`, signal),
    pingEndpoint(`${API_PREFIX.ROUTING}/health`, signal),
    pingEndpoint(`${API_PREFIX.IAM}/health`, signal),
    pingEndpoint(`${API_PREFIX.ASSISTANT}/health`, signal),
  ]);

  return {
    gatewayOk,
    chargingOk,
    routingOk,
    iamOk,
    assistantOk,
    checkedAt: new Date().toISOString(),
  };
}
