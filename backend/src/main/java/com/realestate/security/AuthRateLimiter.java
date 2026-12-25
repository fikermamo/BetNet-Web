package com.realestate.security;

import com.realestate.exception.AppException;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simple bounded sliding-window rate limiter for sensitive authentication endpoints.
 */
@Component
public class AuthRateLimiter {

    private static final int MAX_KEYS = 10_000;

    private final Map<String, Deque<Instant>> attempts = new ConcurrentHashMap<>();
    private final Clock clock = Clock.systemUTC();

    public void checkAndRecord(String bucket, String key, int maxAttempts, Duration window) {
        if (attempts.size() > MAX_KEYS) {
            attempts.clear();
        }
        String compositeKey = bucket + ":" + (key == null ? "unknown" : key.toLowerCase());
        Instant now = clock.instant();
        Instant cutoff = now.minus(window);
        Deque<Instant> timestamps = attempts.computeIfAbsent(compositeKey, ignored -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst().isBefore(cutoff)) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= maxAttempts) {
                throw AppException.tooManyRequests("Too many requests. Please wait a few minutes and try again.");
            }
            timestamps.addLast(now);
        }
    }
}
