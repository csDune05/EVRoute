const TRACE_PREFIX = 'fe-';
const TRACE_RANDOM_LENGTH = 16;

export function generateTraceId(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    const compact = crypto.randomUUID().replace(/-/g, '').slice(0, TRACE_RANDOM_LENGTH);

    return `${TRACE_PREFIX}${compact}`;
  }

  const fallback = `${Date.now().toString(16)}${Math.random().toString(16).slice(2, 10)}`;

  return `${TRACE_PREFIX}${fallback.slice(0, TRACE_RANDOM_LENGTH)}`;
}
