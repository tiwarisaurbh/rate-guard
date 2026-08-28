package com.rateguard.service;

public interface RateLimiterService {

    RateLimitDecision checkLimit(
            String key,
            int requestLimit,
            int windowSeconds
    );
}
