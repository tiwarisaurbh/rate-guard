package com.rateguard.service;

public record RateLimitDecision(
        boolean allowed,
        long remaining,
        long retryAfterSeconds
) {
}
