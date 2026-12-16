package com.evroute.assistant.domain.port.out;

public interface RateLimitPort {

    boolean tryConsume(String bucketKey, int maxRequestsPerHour);
}

