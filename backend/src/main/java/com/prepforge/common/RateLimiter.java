package com.prepforge.common;

import java.util.HashMap;
import java.util.Map;
import java.util.function.LongSupplier;

/** Fixed-window, in-memory rate limiter. Enough for a single server instance. */
public class RateLimiter {
    private record Window(long resetAt, int count) {}

    private final Map<String, Window> windows = new HashMap<>();
    private final LongSupplier clock;

    public RateLimiter() {
        this(System::currentTimeMillis);
    }

    public RateLimiter(LongSupplier clock) {
        this.clock = clock;
    }

    /** Returns true if this call is within the limit for the key. */
    public synchronized boolean allow(String key, int limit, long windowMillis) {
        long now = clock.getAsLong();
        if (windows.size() > 10_000) {
            windows.values().removeIf(w -> w.resetAt() <= now);
        }
        Window w = windows.get(key);
        if (w == null || w.resetAt() <= now) {
            windows.put(key, new Window(now + windowMillis, 1));
            return true;
        }
        if (w.count() >= limit) {
            return false;
        }
        windows.put(key, new Window(w.resetAt(), w.count() + 1));
        return true;
    }
}
