package com.evroute.assistant.infrastructure.ratelimit;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class InMemorySlidingWindowRateLimitAdapterTest {

    @Test
    void tryConsume_shouldEnforceHourlyLimitAndRecoverAfterWindowExpires() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-16T10:00:00Z"));
        InMemorySlidingWindowRateLimitAdapter limiter = new InMemorySlidingWindowRateLimitAdapter(clock);

        assertThat(limiter.tryConsume("guest:127.0.0.1", 2)).isTrue();
        assertThat(limiter.tryConsume("guest:127.0.0.1", 2)).isTrue();
        assertThat(limiter.tryConsume("guest:127.0.0.1", 2)).isFalse();
        assertThat(limiter.tryConsume("guest:10.0.0.1", 2)).isTrue();

        clock.advance(Duration.ofMinutes(61));
        assertThat(limiter.tryConsume("guest:127.0.0.1", 2)).isTrue();
    }

    private static final class MutableClock extends Clock {

        private Instant current;

        private MutableClock(Instant initial) {
            this.current = initial;
        }

        private void advance(Duration duration) {
            this.current = this.current.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return current;
        }
    }
}

