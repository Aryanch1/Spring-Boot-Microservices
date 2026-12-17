package com.aryanmouli.gateway;
import java.util.concurrent.ConcurrentHashMap;
/**
 * Per-client token bucket: bursts up to capacity, refills steadily.
 * Pure logic with an injectable clock so the limit is unit-testable.
 */
public class TokenBucketRateLimiter {
    private final int capacity;
    private final double refillPerSecond;
    private final ConcurrentHashMap<String, double[]> buckets = new ConcurrentHashMap<>();
    public TokenBucketRateLimiter(int capacity, double refillPerSecond) {
        this.capacity = capacity; this.refillPerSecond = refillPerSecond;
    }
    public synchronized boolean tryAcquire(String clientKey) { return tryAcquire(clientKey, System.nanoTime()); }
    synchronized boolean tryAcquire(String clientKey, long nowNanos) {
        double[] bucket = buckets.computeIfAbsent(clientKey, k -> new double[]{capacity, nowNanos});
        double elapsedSeconds = (nowNanos - bucket[1]) / 1_000_000_000.0;
        bucket[0] = Math.min(capacity, bucket[0] + elapsedSeconds * refillPerSecond);
        bucket[1] = nowNanos;
        if (bucket[0] >= 1.0) { bucket[0] -= 1.0; return true; }
        return false;
    }
}
