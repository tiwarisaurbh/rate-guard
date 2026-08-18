package com.rateguard.service;

public interface RateLimiterService {

    boolean isAllowed(
            String key,
            int requestLimit,
            int windowSeconds
    );

    long getResetTime(String key, int windowSeconds);
}