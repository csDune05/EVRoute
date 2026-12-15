import axios from 'axios';

import { ERROR_CODE_FALLBACK_MESSAGES } from '@/shared/constants/labels';

export interface FieldValidationError {
  field: string;
  message: string;
}

export interface ProblemDetails {
  type?: string;
  title: string;
  status: number;
  detail: string;
  instance?: string | null;
  code: string;
  traceId: string;
  errors: FieldValidationError[];
}

export class ApiProblemError extends Error {
  readonly status: number;
  readonly code: string;
  readonly title: string;
  readonly detail: string;
  readonly traceId: string;
  readonly instance: string | null;
  readonly errors: FieldValidationError[];

  constructor(problem: ProblemDetails) {
    super(problem.detail);
    this.name = 'ApiProblemError';
    this.status = problem.status;
    this.code = problem.code;
    this.title = problem.title;
    this.detail = problem.detail;
    this.traceId = problem.traceId;
    this.instance = problem.instance ?? null;
    this.errors = problem.errors;
  }
}

export function isApiProblemError(error: unknown): error is ApiProblemError {
  return error instanceof ApiProblemError;
}

export function toApiProblemError(error: unknown, fallbackTraceId: string): ApiProblemError {
  if (isApiProblemError(error)) {
    return error;
  }

  if (axios.isAxiosError(error)) {
    const responseData = error.response?.data as Partial<ProblemDetails> | undefined;
    const status = error.response?.status ?? 0;
    const headerTraceId =
      typeof error.response?.headers?.['x-trace-id'] === 'string'
        ? error.response.headers['x-trace-id']
        : undefined;

    if (responseData && typeof responseData === 'object' && typeof responseData.code === 'string') {
      const code = responseData.code;
      const detail =
        responseData.detail ||
        ERROR_CODE_FALLBACK_MESSAGES[code] ||
        ERROR_CODE_FALLBACK_MESSAGES.INTERNAL_ERROR;

      return new ApiProblemError({
        type: responseData.type,
        title: responseData.title || 'Yêu cầu không thành công',
        status: responseData.status ?? status,
        detail,
        instance: responseData.instance ?? null,
        code,
        traceId: responseData.traceId || headerTraceId || fallbackTraceId,
        errors: Array.isArray(responseData.errors) ? responseData.errors : [],
      });
    }

    if (!error.response) {
      return new ApiProblemError({
        title: 'Lỗi kết nối mạng',
        status: 0,
        detail: ERROR_CODE_FALLBACK_MESSAGES.NETWORK_ERROR,
        code: 'NETWORK_ERROR',
        traceId: fallbackTraceId,
        errors: [],
      });
    }

    const code = status >= 500 ? 'INTERNAL_ERROR' : 'INVALID_REQUEST';

    return new ApiProblemError({
      title: 'Yêu cầu không thành công',
      status,
      detail: ERROR_CODE_FALLBACK_MESSAGES[code],
      code,
      traceId: headerTraceId || fallbackTraceId,
      errors: [],
    });
  }

  return new ApiProblemError({
    title: 'Lỗi không xác định',
    status: 500,
    detail: ERROR_CODE_FALLBACK_MESSAGES.INTERNAL_ERROR,
    code: 'INTERNAL_ERROR',
    traceId: fallbackTraceId,
    errors: [],
  });
}

export function getFieldErrorMap(error: unknown): Record<string, string> {
  if (!isApiProblemError(error)) {
    return {};
  }

  const map: Record<string, string> = {};
  for (const item of error.errors) {
    if (!map[item.field]) {
      map[item.field] = item.message;
    }
  }

  return map;
}
