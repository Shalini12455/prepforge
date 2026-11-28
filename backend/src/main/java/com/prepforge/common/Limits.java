package com.prepforge.common;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Central place for request limits, which also protect the free AI quota. */
@Component
public class Limits {
    private static final long MINUTE = 60_000;
    private static final long HOUR = 60 * MINUTE;
    private final RateLimiter limiter = new RateLimiter();

    public void login(String email) {
        check("login:" + email, 10, 15 * MINUTE);
    }

    public void register() {
        check("register", 50, HOUR);
    }

    public void ai(String userId) {
        check("ai:" + userId, 60, HOUR);
    }

    public void write(String userId) {
        check("write:" + userId, 120, MINUTE);
    }

    private void check(String key, int limit, long window) {
        if (!limiter.allow(key, limit, window)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Too many requests. Please try again later.");
        }
    }
}
