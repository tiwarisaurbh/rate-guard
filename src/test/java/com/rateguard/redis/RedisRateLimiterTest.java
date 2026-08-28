package com.rateguard.redis;

import com.rateguard.service.RateLimitDecision;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.SessionCallback;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RedisRateLimiterTest {

    private RedisTemplate<String, String> redisTemplate;
    private RedisRateLimiter rateLimiter;

    @BeforeEach
    void setUp() {
        redisTemplate = mock(RedisTemplate.class);
        rateLimiter = new RedisRateLimiter(redisTemplate);
    }

    @Test
    void fullBucketAllowsRequestAndConsumesOneToken() {
        RedisRateLimiter.BucketUpdate update =
                RedisRateLimiter.calculateBucketUpdate(10, 1_000, 1_000, 10, 60);

        assertTrue(update.decision().allowed());
        assertEquals(9.0, update.tokens());
        assertEquals(9, update.decision().remaining());
    }

    @Test
    void emptyBucketRejectsAndCalculatesTimeUntilNextToken() {
        RedisRateLimiter.BucketUpdate update =
                RedisRateLimiter.calculateBucketUpdate(0, 1_000, 1_000, 10, 60);

        assertFalse(update.decision().allowed());
        assertEquals(6, update.decision().retryAfterSeconds());
    }

    @Test
    void elapsedTimeRefillsBucketBeforeConsumption() {
        RedisRateLimiter.BucketUpdate update =
                RedisRateLimiter.calculateBucketUpdate(0, 1_000, 31_000, 10, 60);

        assertTrue(update.decision().allowed());
        assertEquals(4.0, update.tokens(), 0.0001);
        assertEquals(4, update.decision().remaining());
    }

    @Test
    void retriesWhenWatchedTransactionConflicts() {
        when(redisTemplate.execute(any(SessionCallback.class)))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(new RateLimitDecision(true, 3, 0)));

        RateLimitDecision decision = rateLimiter.tryConsume("bucket", 5, 60);

        assertTrue(decision.allowed());
        verify(redisTemplate, times(2)).execute(any(SessionCallback.class));
    }

    @Test
    void failsAfterBoundedContentionRetries() {
        when(redisTemplate.execute(any(SessionCallback.class)))
                .thenReturn(Optional.empty());

        assertThrows(
                ConcurrencyFailureException.class,
                () -> rateLimiter.tryConsume("bucket", 5, 60)
        );
        verify(redisTemplate, times(8)).execute(any(SessionCallback.class));
    }

    @Test
    void rejectsInvalidBucketConfiguration() {
        assertThrows(
                IllegalArgumentException.class,
                () -> rateLimiter.tryConsume("bucket", 0, 60)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> rateLimiter.tryConsume("bucket", 10, -1)
        );
    }
}
