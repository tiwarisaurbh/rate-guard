package com.rateguard.service.impl;

import com.rateguard.redis.RedisRateLimiter;
import com.rateguard.service.RateLimitDecision;
import com.rateguard.service.RateLimiterService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RateLimiterServiceImpl implements RateLimiterService {

    private final RedisRateLimiter redisRateLimiter;

    @Override
    public RateLimitDecision checkLimit(
            String key,
            int requestLimit,
            int windowSeconds) {

        return redisRateLimiter.tryConsume(
                key,
                requestLimit,
                windowSeconds
        );
    }
}
