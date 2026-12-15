import { AxiosError, AxiosHeaders } from 'axios';
import { describe, expect, it } from 'vitest';

import {
  ApiProblemError,
  getFieldErrorMap,
  isApiProblemError,
  toApiProblemError,
} from '@/shared/api/problemDetails';

describe('RFC 9457 ProblemDetails adapter', () => {
  it('parses structured backend ProblemDetails and extracts field error map', () => {
    const axiosError = new AxiosError(
      'Request failed with status code 400',
      'ERR_BAD_REQUEST',
      undefined,
      undefined,
      {
        status: 400,
        statusText: 'Bad Request',
        headers: new AxiosHeaders({ 'x-trace-id': 'hdr-trace-001' }),
        config: { headers: new AxiosHeaders() },
        data: {
          title: 'Dữ liệu không hợp lệ',
          status: 400,
          detail: 'Tọa độ không nằm trong giới hạn hợp lệ',
          code: 'INVALID_REQUEST',
          traceId: 'gw-trace-999',
          errors: [
            { field: 'latitude', message: 'Phải nằm trong [-90, 90]' },
            { field: 'longitude', message: 'Phải nằm trong [-180, 180]' },
          ],
        },
      },
    );

    const problem = toApiProblemError(axiosError, 'fe-fallback-123');

    expect(isApiProblemError(problem)).toBe(true);
    expect(problem.status).toBe(400);
    expect(problem.code).toBe('INVALID_REQUEST');
    expect(problem.traceId).toBe('gw-trace-999');
    expect(problem.detail).toBe('Tọa độ không nằm trong giới hạn hợp lệ');

    expect(getFieldErrorMap(problem)).toEqual({
      latitude: 'Phải nằm trong [-90, 90]',
      longitude: 'Phải nằm trong [-180, 180]',
    });
  });

  it('produces friendly NETWORK_ERROR when gateway is unreachable', () => {
    const networkError = new AxiosError('Network Error', 'ERR_NETWORK');
    const problem = toApiProblemError(networkError, 'fe-net-12345678');

    expect(problem).toBeInstanceOf(ApiProblemError);
    expect(problem.status).toBe(0);
    expect(problem.code).toBe('NETWORK_ERROR');
    expect(problem.traceId).toBe('fe-net-12345678');
    expect(problem.detail).toContain('EVRoute');
  });

  it('returns empty field error map for non-ApiProblemError values', () => {
    expect(getFieldErrorMap(new Error('unexpected'))).toEqual({});
    expect(getFieldErrorMap(null)).toEqual({});
  });
});
