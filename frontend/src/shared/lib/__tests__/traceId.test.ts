import { describe, expect, it } from 'vitest';

import { generateTraceId } from '@/shared/lib/traceId';

const BACKEND_TRACE_ID_PATTERN = /^[a-zA-Z0-9_-]{8,64}$/;

describe('generateTraceId', () => {
  it('generates trace IDs matching EVRoute Gateway & Backend validation regex', () => {
    const id1 = generateTraceId();
    const id2 = generateTraceId();

    expect(id1).toMatch(BACKEND_TRACE_ID_PATTERN);
    expect(id2).toMatch(BACKEND_TRACE_ID_PATTERN);
    expect(id1.startsWith('fe-')).toBe(true);
    expect(id1).not.toBe(id2);
  });
});
