package com.bankingm.auth.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Fixed-window token-bucket-style limiter backed by Redis {@code INCR} +
 * {@code EXPIRE}, shared across all auth-service instances. Used to slow
 * brute-force login/refresh attempts per email or IP.
 */
@Component
public class RateLimiter {

    private final StringRedisTemplate redisTemplate;
    private final int maxAttempts;
    private final Duration window;

    public RateLimiter(StringRedisTemplate redisTemplate,
                        @Value("${bankingm.rate-limit.max-attempts:5}") int maxAttempts,
                        @Value("${bankingm.rate-limit.window-seconds:60}") long windowSeconds) {
        this.redisTemplate = redisTemplate;
        this.maxAttempts = maxAttempts;
        this.window = Duration.ofSeconds(windowSeconds);
    }

    /** Returns true if the caller is within their allowed attempt budget for this window. */
    public boolean tryAcquire(String key) {
        String redisKey = "ratelimit:" + key;
        Long count = redisTemplate.opsForValue().increment(redisKey);
        if (count != null && count == 1L) {
            redisTemplate.expire(redisKey, window);
        }
        return count != null && count <= maxAttempts;
    }
}
