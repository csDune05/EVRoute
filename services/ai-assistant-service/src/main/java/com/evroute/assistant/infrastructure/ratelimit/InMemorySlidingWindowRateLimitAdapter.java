package com.evroute.assistant.infrastructure.ratelimit;

import com.evroute.assistant.domain.port.out.RateLimitPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
public class InMemorySlidingWindowRateLimitAdapter implements RateLimitPort {

    private static final Duration WINDOW = Duration.ofHours(1);

    private final Clock clock;
    private final ConcurrentHashMap<String, Deque<Instant>> buckets = new ConcurrentHashMap<>();

    @Override
    public boolean tryConsume(String bucketKey, int maxRequestsPerHour) {
        if (bucketKey == null || bucketKey.isBlank() || maxRequestsPerHour <= 0) {
            return true;
        }

        Instant now = Instant.now(clock);
        Instant cutoff = now.minus(WINDOW);
        Deque<Instant> timestamps = buckets.computeIfAbsent(bucketKey, ignored -> new ArrayDeque<>());

        synchronized (timestamps) {
            while (!timestamps.isEmpty() && !timestamps.peekFirst().isAfter(cutoff)) {
                timestamps.pollFirst();
            }

            if (timestamps.size() >= maxRequestsPerHour) {
                return false;
            }

            timestamps.addLast(now);
            return true;
        }
    }
}

