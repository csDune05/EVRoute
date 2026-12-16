package com.evroute.assistant.common.constants;

import java.util.UUID;

public final class TraceConstants {

    public static final String TRACE_ID_HEADER = "X-Trace-Id";
    public static final String TRACE_ID_ATTRIBUTE = "evroute.traceId";
    public static final String MDC_TRACE_ID_KEY = "traceId";
    public static final String USER_ID_HEADER = "X-User-Id";
    public static final String USER_EMAIL_HEADER = "X-User-Email";
    public static final String USER_ROLE_HEADER = "X-User-Role";

    private static final int MAX_TRACE_ID_LENGTH = 64;

    private TraceConstants() {
    }

    public static String generateTraceId() {
        return UUID.randomUUID().toString();
    }

    public static boolean isValidTraceId(String value) {
        if (value == null || value.isBlank() || value.length() > MAX_TRACE_ID_LENGTH) {
            return false;
        }

        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            boolean allowed = (c >= 'a' && c <= 'z')
                    || (c >= 'A' && c <= 'Z')
                    || (c >= '0' && c <= '9')
                    || c == '-'
                    || c == '_';
            if (!allowed) {
                return false;
            }
        }

        return true;
    }
}
