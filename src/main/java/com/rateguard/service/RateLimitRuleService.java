package com.rateguard.service;

import com.rateguard.dto.RateLimitRuleRequest;
import com.rateguard.dto.RateLimitRuleResponse;
import com.rateguard.entity.RateLimitRule;

import java.util.List;
import java.util.Optional;

public interface RateLimitRuleService {

    RateLimitRuleResponse createRule(RateLimitRuleRequest request);

    RateLimitRuleResponse getRuleById(Long id);

    List<RateLimitRuleResponse> getAllRules();

    RateLimitRuleResponse updateRule(
            Long id,
            RateLimitRuleRequest request
    );

    void deleteRule(Long id);

    Optional<RateLimitRule> findActiveRule(
            String route,
            String httpMethod
    );
}