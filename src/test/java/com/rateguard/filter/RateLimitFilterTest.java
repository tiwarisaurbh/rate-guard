package com.rateguard.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rateguard.entity.RateLimitRule;
import com.rateguard.service.RateLimitDecision;
import com.rateguard.service.RateLimitRuleService;
import com.rateguard.service.RateLimiterService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RateLimitFilterTest {

    private RateLimitRuleService ruleService;
    private RateLimiterService limiterService;
    private RateLimitFilter filter;

    @BeforeEach
    void setUp() {
        ruleService = mock(RateLimitRuleService.class);
        limiterService = mock(RateLimiterService.class);
        filter = new RateLimitFilter(ruleService, limiterService, new ObjectMapper());
    }

    @Test
    void allowsRequestWithoutMatchingRule() throws Exception {
        when(ruleService.findActiveRule("/public", "GET")).thenReturn(Optional.empty());
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/public");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertEquals(request, chain.getRequest());
    }

    @Test
    void rejectsMissingClientIdForProtectedRoute() throws Exception {
        when(ruleService.findActiveRule("/protected", "GET"))
                .thenReturn(Optional.of(rule()));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/protected");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertEquals(400, response.getStatus());
        assertTrue(response.getContentAsString().contains("X-Client-Id"));
    }

    @Test
    void returnsRetryAfterWhenLimitIsExceeded() throws Exception {
        when(ruleService.findActiveRule("/protected", "GET"))
                .thenReturn(Optional.of(rule()));
        when(limiterService.checkLimit(anyString(), anyInt(), anyInt()))
                .thenReturn(new RateLimitDecision(false, 0, 5));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/protected");
        request.addHeader("X-Client-Id", "client-123");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertEquals(429, response.getStatus());
        assertEquals("0", response.getHeader("X-RateLimit-Remaining"));
        assertTrue(Long.parseLong(response.getHeader("Retry-After")) >= 1);
    }

    private RateLimitRule rule() {
        return RateLimitRule.builder()
                .id(1L)
                .route("/protected")
                .httpMethod("GET")
                .requestLimit(5)
                .windowSeconds(60)
                .enabled(true)
                .build();
    }
}
