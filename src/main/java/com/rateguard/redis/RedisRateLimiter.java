package com.rateguard.redis;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
public class RedisRateLimiter {

    private final RedisTemplate<String, String> redisTemplate;

    public boolean isAllowed(
            String key,
            int requestLimit,
            int windowSeconds) {

        long now = System.currentTimeMillis();

        long windowStart =
                now - (windowSeconds * 1000L);

        // 1. Remove requests outside the current window
        redisTemplate.opsForZSet()
                .removeRangeByScore(
                        key,
                        0,
                        windowStart
                );

        // 2. Count requests currently inside the window
        Long requestCount =
                redisTemplate.opsForZSet()
                        .zCard(key);

        if (requestCount != null &&
                requestCount >= requestLimit) {

            return false;
        }

        // 3. Add current request
        String requestId = UUID.randomUUID().toString();

        redisTemplate.opsForZSet()
                .add(
                        key,
                        requestId,
                        now
                );

        // 4. Expire the Redis key
        redisTemplate.expire(
                key,
                windowSeconds,
                TimeUnit.SECONDS
        );

        return true;
    }
    // ... existing code ...
    public long getResetTime(String key, int windowSeconds) {

        Set<ZSetOperations.TypedTuple<String>> entries =
                redisTemplate.opsForZSet()
                        .rangeWithScores(key, 0, 0);

        if (entries == null || entries.isEmpty()) {
            return System.currentTimeMillis();
        }

        Double oldestTimestamp =
                entries.iterator().next().getScore();

        if (oldestTimestamp == null) {
            return System.currentTimeMillis();
        }

        return oldestTimestamp.longValue() + (windowSeconds * 1000L);
    }

}