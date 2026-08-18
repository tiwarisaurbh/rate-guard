package com.rateguard.filter;

import com.rateguard.entity.RateLimitRule;
import com.rateguard.service.RateLimitRuleService;
import com.rateguard.service.RateLimiterService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimitRuleService rateLimitRuleService;
    private final RateLimiterService rateLimiterService;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        // 1. Get request information
        String route = request.getRequestURI();
        String httpMethod = request.getMethod();

        // 2. Find matching active rule from MySQL
        Optional<RateLimitRule> rule =
                rateLimitRuleService.findActiveRule(
                        route,
                        httpMethod
                );

        // 3. No active rule → allow request
        if (rule.isEmpty()) {
            filterChain.doFilter(request, response);
            return;
        }

        RateLimitRule rateLimitRule = rule.get();

        // 4. Get client ID from request header
        String clientId = request.getHeader("X-Client-Id");

        // If client ID is missing, reject the request
        if (StringUtils.isBlank(clientId)) {

            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.setContentType("application/json");

            response.getWriter().write(
                    "{\"error\":\"X-Client-Id header is required\"}"
            );

            return;
        }

        // 5. Create Redis key
        String key =
                "rate_limit:"
                        + clientId
                        + ":"
                        + route
                        + ":"
                        + httpMethod;

        // Example:
        // rate_limit:user123:/api/v1/login:POST

        // 6. Check Redis rate limiter
        boolean allowed = rateLimiterService.isAllowed(
                key,
                rateLimitRule.getRequestLimit(),
                rateLimitRule.getWindowSeconds()
        );

        // 7. Reject if rate limit exceeded
        if (!allowed) {

            long resetTime =
                    rateLimiterService.getResetTime(
                            key,
                            rateLimitRule.getWindowSeconds()
                    );

            long retryAfterSeconds =
                    Math.max(
                            1,
                            (resetTime - System.currentTimeMillis()) / 1000
                    );

            response.setStatus(429);

            response.setHeader(
                    "Retry-After",
                    String.valueOf(retryAfterSeconds)
            );

            response.setContentType("application/json");

            String errorMessage = String.format(
                    "{\"error\":\"Too Many Requests\"," +
                            "\"message\":\"Rate limit exceeded. Try again in %d seconds.\"," +
                            "\"retryAfter\":%d}",
                    retryAfterSeconds,
                    retryAfterSeconds
            );

            response.getWriter().write(errorMessage);

            return;
        }


        // 8. Request allowed
        filterChain.doFilter(request, response);
    }
}