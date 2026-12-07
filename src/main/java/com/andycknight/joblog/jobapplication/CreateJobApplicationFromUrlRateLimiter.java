package com.andycknight.joblog.jobapplication;

import io.github.bucket4j.Bucket;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * This rate limit applies to all users, not per-user. If deploying this for many users, consider adding a per-user limit
 * and rate limiting user registrations.
 */
@Component
public class CreateJobApplicationFromUrlRateLimiter {
    private static final int LIMIT_PER_MINUTE = 30;

    private final Bucket globalBucket = Bucket.builder()
            .addLimit(limit -> limit.capacity(LIMIT_PER_MINUTE)
                    .refillGreedy(LIMIT_PER_MINUTE, Duration.ofMinutes(1)))
            .build();

    public boolean tryConsume() {
        return globalBucket.tryConsume(1);
    }
}
