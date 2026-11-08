package com.HimalayanAuto.CFMoto.security;

import com.HimalayanAuto.CFMoto.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Minimal in-memory fixed-window rate limiter for the login endpoint.
 *
 * NO new dependency: plain ConcurrentHashMap. Deliberately simple —
 * sufficient for a single-node dealership deployment; if the app is ever
 * deployed behind multiple instances or you need distributed limiting,
 * swap the internals for Redis/Bucket4j (the public API stays identical).
 *
 * Limits are keyed by "ip|email" (and ip alone), so an attacker is
 * throttled BOTH per account and per source IP. The window resets after
 * {@code windowSeconds}; a restart clears counters (acceptable: the
 * account lockout in AuthServiceImpl is the persistent defense layer,
 * this is just the request-flood brake).
 *
 * Config (defaults shown):
 *   app.security.login-rate-limit.max-attempts: 10   (0 disables)
 *   app.security.login-rate-limit.window-seconds: 60
 */
@Component
public class LoginRateLimiter {

    private static final int MAX_KEYS = 100_000;

    private final int maxAttempts;
    private final long windowMs;
    private final ConcurrentHashMap<String, Window> buckets = new ConcurrentHashMap<>();

    public LoginRateLimiter(
            @Value("${app.security.login-rate-limit.max-attempts:10}") int maxAttempts,
            @Value("${app.security.login-rate-limit.window-seconds:60}") long windowSeconds) {
        this.maxAttempts = maxAttempts;
        this.windowMs = windowSeconds * 1000L;
    }

    /** Throws 429-style BusinessException when the limit is exceeded. */
    public void checkAllowed(String ip, String email) {
        if (maxAttempts <= 0) {
            return;
        }
        Window w = buckets.get(key(ip, email));
        if (w != null && w.count.get() >= maxAttempts && System.currentTimeMillis() < w.windowStartMs + windowMs) {
            throw new BusinessException("RATE_LIMITED",
                    "Too many login attempts. Please try again in a minute.");
        }
    }

    /** Records one attempt (success or failure) against the window. */
    public void record(String ip, String email) {
        if (maxAttempts <= 0) {
            return;
        }
        if (buckets.size() > MAX_KEYS) {
            evictStale();
        }
        buckets.compute(key(ip, email), (k, w) -> {
            long now = System.currentTimeMillis();
            if (w == null || now >= w.windowStartMs + windowMs) {
                return new Window(now);
            }
            w.count.incrementAndGet();
            return w;
        });
    }

    private void evictStale() {
        long now = System.currentTimeMillis();
        for (Map.Entry<String, Window> e : buckets.entrySet()) {
            if (now >= e.getValue().windowStartMs + windowMs) {
                buckets.remove(e.getKey());
            }
        }
    }

    private String key(String ip, String email) {
        String e = (email == null || email.isBlank()) ? "-" : email.trim().toLowerCase();
        return (ip == null ? "-" : ip) + "|" + e;
    }

    private static final class Window {
        final long windowStartMs;
        final AtomicLong count = new AtomicLong(1);

        Window(long windowStartMs) {
            this.windowStartMs = windowStartMs;
        }
    }
}
