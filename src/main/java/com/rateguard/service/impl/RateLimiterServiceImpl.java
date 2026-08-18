package com.rateguard.service.impl;

import com.rateguard.redis.RedisRateLimiter;
import com.rateguard.service.RateLimiterService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RateLimiterServiceImpl implements RateLimiterService {

    private final RedisRateLimiter redisRateLimiter;

    @Override
    public boolean isAllowed(
            String key,
            int requestLimit,
            int windowSeconds) {

        return redisRateLimiter.isAllowed(
                key,
                requestLimit,
                windowSeconds
        );
    }

    @Override
    public long getResetTime(String key, int windowSeconds) {
        return redisRateLimiter.getResetTime(key, windowSeconds);
    }
}