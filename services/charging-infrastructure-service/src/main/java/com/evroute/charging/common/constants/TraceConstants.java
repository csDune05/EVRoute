package com.evroute.charging.common.constants;

import java.util.UUID;
import java.util.regex.Pattern;

public final class TraceConstants {

    public static final String TRACE_ID_HEADER = "X-Trace-Id";
    public static final String TRACE_ID_ATTRIBUTE = "evroute.traceId";
    public static final String MDC_TRACE_ID_KEY = "traceId";

    private static final Pattern SAFE_TRACE_ID = Pattern.compile("^[a-zA-Z0-9_-]{8,64}$");
    private static final int GENERATED_TRACE_LENGTH = 16;

    private TraceConstants() {
    }

    public static boolean isValidTraceId(String value) {
        return value != null && SAFE_TRACE_ID.matcher(value).matches();
    }

    public static String generateTraceId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, GENERATED_TRACE_LENGTH);
    }
}
