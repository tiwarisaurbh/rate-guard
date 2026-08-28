package com.rateguard.service;

import com.rateguard.dto.RateLimitRuleRequest;
import com.rateguard.dto.RateLimitRuleResponse;
import com.rateguard.entity.RateLimitRule;
import com.rateguard.exception.RuleNotFoundException;
import com.rateguard.repository.RateLimitRuleRepository;
import com.rateguard.service.impl.RateLimitRuleServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RateLimitRuleServiceImplTest {

    private RateLimitRuleRepository repository;
    private RateLimitRuleServiceImpl service;

    @BeforeEach
    void setUp() {
        repository = mock(RateLimitRuleRepository.class);
        service = new RateLimitRuleServiceImpl(repository);
    }

    @Test
    void normalizesRouteMetadataWhenCreatingRule() {
        when(repository.save(any(RateLimitRule.class))).thenAnswer(invocation -> {
            RateLimitRule rule = invocation.getArgument(0);
            rule.setId(42L);
            return rule;
        });
        RateLimitRuleRequest request = new RateLimitRuleRequest(
                "  Login limit  ", "  /api/login  ", "post", 5, 60, true
        );

        RateLimitRuleResponse response = service.createRule(request);

        assertEquals(42L, response.getId());
        assertEquals("Login limit", response.getRuleName());
        assertEquals("/api/login", response.getRule());
        assertEquals("POST", response.getHttpMethod());
    }

    @Test
    void throwsTypedExceptionWhenRuleDoesNotExist() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RuleNotFoundException.class, () -> service.getRuleById(99L));
    }
}
