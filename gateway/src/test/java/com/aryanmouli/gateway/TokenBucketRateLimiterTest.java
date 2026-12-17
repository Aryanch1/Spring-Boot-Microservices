package com.aryanmouli.gateway;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
class TokenBucketRateLimiterTest {
    @Test void allowsBurstUpToCapacityThenRejects() {
        TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(3, 1.0);
        long t0 = 1_000_000_000L;
        assertThat(limiter.tryAcquire("client-a", t0)).isTrue();
        assertThat(limiter.tryAcquire("client-a", t0)).isTrue();
        assertThat(limiter.tryAcquire("client-a", t0)).isTrue();
        assertThat(limiter.tryAcquire("client-a", t0)).isFalse();
    }
    @Test void refillsOverTime() {
        TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(1, 1.0);
        long t0 = 1_000_000_000L;
        assertThat(limiter.tryAcquire("client-a", t0)).isTrue();
        assertThat(limiter.tryAcquire("client-a", t0)).isFalse();
        assertThat(limiter.tryAcquire("client-a", t0 + 1_100_000_000L)).isTrue();
    }
    @Test void clientsHaveSeparateBudgets() {
        TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(1, 0.0);
        long t0 = 1_000_000_000L;
        assertThat(limiter.tryAcquire("client-a", t0)).isTrue();
        assertThat(limiter.tryAcquire("client-b", t0)).isTrue();
        assertThat(limiter.tryAcquire("client-a", t0)).isFalse();
    }
}
