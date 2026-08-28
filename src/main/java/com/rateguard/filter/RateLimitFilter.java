package com.rateguard.filter;

import com.rateguard.entity.RateLimitRule;
import com.rateguard.service.RateLimitDecision;
import com.rateguard.service.RateLimitRuleService;
import com.rateguard.service.RateLimiterService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.dao.DataAccessException;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimitRuleService rateLimitRuleService;
    private final RateLimiterService rateLimiterService;
    private final ObjectMapper objectMapper;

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
        if (StringUtils.isBlank(clientId) || clientId.length() > 128) {
            writeJson(
                    response,
                    HttpServletResponse.SC_BAD_REQUEST,
                    Map.of(
                            "error", "Bad Request",
                            "message", "X-Client-Id header is required and must not exceed 128 characters"
                    )
            );
            return;
        }

        // Use the rule ID and a one-way client identifier to keep keys compact,
        // collision-safe, and free of directly identifiable client data.
        String key = "rate_limit:" + rateLimitRule.getId() + ":" + sha256(clientId);

        // 6. Check Redis rate limiter
        RateLimitDecision decision;
        try {
            decision = rateLimiterService.checkLimit(
                    key,
                    rateLimitRule.getRequestLimit(),
                    rateLimitRule.getWindowSeconds()
            );
        } catch (DataAccessException exception) {
            writeJson(
                    response,
                    HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    Map.of(
                            "error", "Service Unavailable",
                            "message", "Rate limiting service is temporarily unavailable"
                    )
            );
            return;
        }

        response.setHeader(
                "X-RateLimit-Limit",
                String.valueOf(rateLimitRule.getRequestLimit())
        );
        response.setHeader(
                "X-RateLimit-Remaining",
                String.valueOf(decision.remaining())
        );

        // 7. Reject if rate limit exceeded
        if (!decision.allowed()) {

            response.setHeader(
                    "Retry-After",
                    String.valueOf(decision.retryAfterSeconds())
            );
            writeJson(
                    response,
                    429,
                    Map.of(
                            "error", "Too Many Requests",
                            "message", "Rate limit exceeded",
                            "retryAfter", decision.retryAfterSeconds()
                    )
            );

            return;
        }


        // 8. Request allowed
        filterChain.doFilter(request, response);
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(
                    digest.digest(value.getBytes(StandardCharsets.UTF_8))
            );
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

    private void writeJson(
            HttpServletResponse response,
            int status,
            Map<String, ?> body) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), body);
    }
}
