package com.rateguard.service.impl;

import com.rateguard.dto.RateLimitRuleRequest;
import com.rateguard.dto.RateLimitRuleResponse;
import com.rateguard.entity.RateLimitRule;
import com.rateguard.repository.RateLimitRuleRepository;
import com.rateguard.service.RateLimitRuleService;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@RequiredArgsConstructor
@Service
public class RateLimitRuleServiceImpl implements RateLimitRuleService {

    private final RateLimitRuleRepository rateLimitRuleRepository;

    @Override
    public RateLimitRuleResponse createRule(RateLimitRuleRequest request) {

        // 1. Create entity
        RateLimitRule rateLimitRule = new RateLimitRule();

        // 2. Copy request data -> entity
        rateLimitRule.setRuleName(request.getRuleName());
        rateLimitRule.setRoute(request.getRule());
        rateLimitRule.setHttpMethod(request.getHttpMethod());
        rateLimitRule.setRequestLimit(request.getRequestLimit());
        rateLimitRule.setWindowSeconds(request.getWindowSeconds());
        rateLimitRule.setEnabled(request.getEnabled());

        // 3. Set timestamp

        LocalDateTime now = LocalDateTime.now();

        rateLimitRule.setCreatedAt(now);
        rateLimitRule.setUpdatedAt(now);

        // 4. Save entity to MySQL
        RateLimitRule savedRule =
                rateLimitRuleRepository.save(rateLimitRule);

        // 5. Entity -> Response DTO
        RateLimitRuleResponse response = RateLimitRuleResponse.builder()
                .id(savedRule.getId())
                .ruleName(savedRule.getRuleName())
                .rule(savedRule.getRoute())
                .httpMethod(savedRule.getHttpMethod())
                .requestLimit(savedRule.getRequestLimit())
                .windowSeconds(savedRule.getWindowSeconds())
                .enabled(savedRule.getEnabled())
                .createdAt(savedRule.getCreatedAt())
                .updatedAt(savedRule.getUpdatedAt())
                .build();

        // 6. Return response
        return response;
    }

    @Override
    public RateLimitRuleResponse getRuleById(Long id) {

        RateLimitRule savedRule = rateLimitRuleRepository.findById(id).orElseThrow(() -> new RuntimeException("Rate limit rule not found with id: " + id));
        return RateLimitRuleResponse.builder()
                .id(savedRule.getId())
                .ruleName(savedRule.getRuleName())
                .rule(savedRule.getRoute())
                .httpMethod(savedRule.getHttpMethod())
                .requestLimit(savedRule.getRequestLimit())
                .windowSeconds(savedRule.getWindowSeconds())
                .enabled(savedRule.getEnabled())
                .createdAt(savedRule.getCreatedAt())
                .updatedAt(savedRule.getUpdatedAt())
                .build();


    }


    @Override
    public List<RateLimitRuleResponse> getAllRules() {

        List<RateLimitRule> rules = rateLimitRuleRepository.findAll();

        return rules.stream()
                .map(rule -> RateLimitRuleResponse.builder()
                        .id(rule.getId())
                        .ruleName(rule.getRuleName())
                        .rule(rule.getRoute())
                        .httpMethod(rule.getHttpMethod())
                        .requestLimit(rule.getRequestLimit())
                        .windowSeconds(rule.getWindowSeconds())
                        .enabled(rule.getEnabled())
                        .createdAt(rule.getCreatedAt())
                        .updatedAt(rule.getUpdatedAt())
                        .build())
                .toList();
    }

    @Override
    public RateLimitRuleResponse updateRule(
            Long id,
            RateLimitRuleRequest request) {

        // 1. Find existing rule
        RateLimitRule rateLimitRule =
                rateLimitRuleRepository.findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Rate limit rule not found with id: " + id
                                )
                        );

        // 2. Update fields
        rateLimitRule.setRuleName(request.getRuleName());
        rateLimitRule.setRoute(request.getRule());
        rateLimitRule.setHttpMethod(request.getHttpMethod());
        rateLimitRule.setRequestLimit(request.getRequestLimit());
        rateLimitRule.setWindowSeconds(request.getWindowSeconds());
        rateLimitRule.setEnabled(request.getEnabled());

        // 3. Update timestamp
        rateLimitRule.setUpdatedAt(LocalDateTime.now());

        // 4. Save
        RateLimitRule updatedRule =
                rateLimitRuleRepository.save(rateLimitRule);

        // 5. Convert Entity -> Response DTO
        return RateLimitRuleResponse.builder()
                .id(updatedRule.getId())
                .ruleName(updatedRule.getRuleName())
                .rule(updatedRule.getRoute())
                .httpMethod(updatedRule.getHttpMethod())
                .requestLimit(updatedRule.getRequestLimit())
                .windowSeconds(updatedRule.getWindowSeconds())
                .enabled(updatedRule.getEnabled())
                .createdAt(updatedRule.getCreatedAt())
                .updatedAt(updatedRule.getUpdatedAt())
                .build();
    }

    @Override
    public void deleteRule(Long id) {

        RateLimitRule rateLimitRule =
                rateLimitRuleRepository.findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Rate limit rule not found with id: " + id
                                )
                        );

        rateLimitRuleRepository.delete(rateLimitRule);
    }

    // Find an enabled rule matching the route and HTTP method
    @Override
    public Optional<RateLimitRule> findActiveRule(
            String route,
            String httpMethod) {

        return rateLimitRuleRepository
                .findByRouteAndHttpMethodAndEnabledTrue(
                        route,
                        httpMethod
                );
    }
}