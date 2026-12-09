package com.evroute.gateway.config;

import java.util.UUID;

public final class TraceConstants {

    public static final String TRACE_ID_HEADER = "X-Trace-Id";
    public static final String TRACE_ID_ATTRIBUTE = "evroute.traceId";
    public static final String MDC_TRACE_ID_KEY = "traceId";
    public static final int MAX_TRACE_ID_LENGTH = 64;

    private static final int GENERATED_TRACE_ID_LENGTH = 16;

    private TraceConstants() {
    }

    public static String generateTraceId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, GENERATED_TRACE_ID_LENGTH);
    }
}
