package com.stockexchange.gateway;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Token bucket rate limiter implementation
 */
@Slf4j
@Component
public class RateLimiter {

    private static final int MAX_REQUESTS_PER_SECOND = 100;
    private static final int MAX_REQUESTS_PER_MINUTE = 1000;

    // Cache for per-user rate limiting (userId -> TokenBucket)
    private final Cache<Long, TokenBucket> userBuckets;

    public RateLimiter() {
        this.userBuckets = Caffeine.newBuilder()
                .expireAfterAccess(Duration.ofMinutes(5))
                .maximumSize(10_000)
                .build();
    }

    /**
     * Check if request is allowed for user
     */
    public boolean allowRequest(long userId) {
        TokenBucket bucket = userBuckets.get(userId, k -> new TokenBucket(
                MAX_REQUESTS_PER_SECOND,
                MAX_REQUESTS_PER_MINUTE
        ));

        boolean allowed = bucket != null && bucket.tryConsume();

        if (!allowed) {
            log.warn("Rate limit exceeded for user {}", userId);
        }

        return allowed;
    }

    /**
     * Token bucket for rate limiting
     */
    private static class TokenBucket {
        private final int maxPerSecond;
        private final int maxPerMinute;
        private final AtomicInteger secondCounter;
        private final AtomicInteger minuteCounter;
        private volatile long lastSecondReset;
        private volatile long lastMinuteReset;

        public TokenBucket(int maxPerSecond, int maxPerMinute) {
            this.maxPerSecond = maxPerSecond;
            this.maxPerMinute = maxPerMinute;
            this.secondCounter = new AtomicInteger(0);
            this.minuteCounter = new AtomicInteger(0);
            this.lastSecondReset = System.currentTimeMillis();
            this.lastMinuteReset = System.currentTimeMillis();
        }

        public synchronized boolean tryConsume() {
            long now = System.currentTimeMillis();

            // Reset second counter
            if (now - lastSecondReset >= 1000) {
                secondCounter.set(0);
                lastSecondReset = now;
            }

            // Reset minute counter
            if (now - lastMinuteReset >= 60000) {
                minuteCounter.set(0);
                lastMinuteReset = now;
            }

            // Check limits
            if (secondCounter.get() >= maxPerSecond || minuteCounter.get() >= maxPerMinute) {
                return false;
            }

            // Consume tokens
            secondCounter.incrementAndGet();
            minuteCounter.incrementAndGet();
            return true;
        }
    }
}
