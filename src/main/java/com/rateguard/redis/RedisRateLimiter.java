package com.rateguard.redis;

import com.rateguard.service.RateLimitDecision;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.data.redis.core.RedisOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.SessionCallback;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class RedisRateLimiter {

    private static final String TOKENS_FIELD = "tokens";
    private static final String LAST_REFILL_FIELD = "lastRefillMillis";
    private static final int MAX_TRANSACTION_ATTEMPTS = 8;

    private final RedisTemplate<String, String> redisTemplate;

    /**
     * Consumes one token using Redis optimistic locking. WATCH detects a
     * concurrent update; EXEC then returns null and the calculation is retried
     * against the newest bucket state. This keeps the read-modify-write cycle
     * atomic without server-side scripting.
     */
    public RateLimitDecision tryConsume(
            String key,
            int bucketCapacity,
            int refillPeriodSeconds) {

        if (bucketCapacity <= 0 || refillPeriodSeconds <= 0) {
            throw new IllegalArgumentException(
                    "bucketCapacity and refillPeriodSeconds must be greater than zero"
            );
        }

        for (int attempt = 1; attempt <= MAX_TRANSACTION_ATTEMPTS; attempt++) {
            Optional<RateLimitDecision> decision = redisTemplate.execute(
                    transactionAttempt(key, bucketCapacity, refillPeriodSeconds)
            );
            if (decision != null && decision.isPresent()) {
                return decision.get();
            }
        }

        throw new ConcurrencyFailureException(
                "Could not update the token bucket after "
                        + MAX_TRANSACTION_ATTEMPTS + " attempts"
        );
    }

    private SessionCallback<Optional<RateLimitDecision>> transactionAttempt(
            String key,
            int bucketCapacity,
            int refillPeriodSeconds) {

        return new SessionCallback<>() {
            @Override
            @SuppressWarnings("unchecked")
            public <K, V> Optional<RateLimitDecision> execute(
                    RedisOperations<K, V> operations) {

                RedisOperations<String, String> redis =
                        (RedisOperations<String, String>) (RedisOperations<?, ?>) operations;

                redis.watch(key);
                try {
                    long now = System.currentTimeMillis();
                    double storedTokens = parseDouble(
                            redis.opsForHash().get(key, TOKENS_FIELD),
                            bucketCapacity
                    );
                    long lastRefillMillis = parseLong(
                            redis.opsForHash().get(key, LAST_REFILL_FIELD),
                            now
                    );

                    BucketUpdate update = calculateBucketUpdate(
                            storedTokens,
                            lastRefillMillis,
                            now,
                            bucketCapacity,
                            refillPeriodSeconds
                    );

                    redis.multi();
                    redis.opsForHash().put(
                            key,
                            TOKENS_FIELD,
                            Double.toString(update.tokens())
                    );
                    redis.opsForHash().put(
                            key,
                            LAST_REFILL_FIELD,
                            Long.toString(now)
                    );
                    redis.expire(key, Duration.ofSeconds(refillPeriodSeconds * 2L));

                    List<Object> transactionResult = redis.exec();
                    if (transactionResult == null) {
                        return Optional.empty();
                    }

                    return Optional.of(update.decision());
                } finally {
                    redis.unwatch();
                }
            }
        };
    }

    private double parseDouble(Object value, double defaultValue) {
        return value == null ? defaultValue : Double.parseDouble(value.toString());
    }

    private long parseLong(Object value, long defaultValue) {
        return value == null ? defaultValue : Long.parseLong(value.toString());
    }

    static BucketUpdate calculateBucketUpdate(
            double storedTokens,
            long lastRefillMillis,
            long now,
            int bucketCapacity,
            int refillPeriodSeconds) {

        double refillRatePerMillis =
                bucketCapacity / (refillPeriodSeconds * 1000.0);
        double replenishedTokens = Math.min(
                bucketCapacity,
                storedTokens + Math.max(0, now - lastRefillMillis)
                        * refillRatePerMillis
        );
        boolean allowed = replenishedTokens >= 1.0;
        double updatedTokens = allowed
                ? replenishedTokens - 1.0
                : replenishedTokens;
        long remaining = (long) Math.floor(updatedTokens);
        long retryAfterSeconds = allowed
                ? 0
                : Math.max(
                        1,
                        (long) Math.ceil(
                                (1.0 - updatedTokens)
                                        / refillRatePerMillis / 1000.0
                        )
                );

        return new BucketUpdate(
                updatedTokens,
                new RateLimitDecision(allowed, remaining, retryAfterSeconds)
        );
    }

    record BucketUpdate(double tokens, RateLimitDecision decision) {
    }
}
