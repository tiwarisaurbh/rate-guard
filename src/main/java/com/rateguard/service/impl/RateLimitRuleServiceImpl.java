package com.rateguard.service.impl;

import com.rateguard.dto.RateLimitRuleRequest;
import com.rateguard.dto.RateLimitRuleResponse;
import com.rateguard.entity.RateLimitRule;
import com.rateguard.exception.RuleNotFoundException;
import com.rateguard.repository.RateLimitRuleRepository;
import com.rateguard.service.RateLimitRuleService;

import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@RequiredArgsConstructor
@Service
public class RateLimitRuleServiceImpl implements RateLimitRuleService {

    private final RateLimitRuleRepository rateLimitRuleRepository;

    @Override
    @CacheEvict(cacheNames = "activeRules", allEntries = true)
    public RateLimitRuleResponse createRule(RateLimitRuleRequest request) {

        // 1. Create entity
        RateLimitRule rateLimitRule = new RateLimitRule();

        // 2. Copy request data -> entity
        rateLimitRule.setRuleName(request.getRuleName().trim());
        rateLimitRule.setRoute(request.getRule().trim());
        rateLimitRule.setHttpMethod(request.getHttpMethod().trim().toUpperCase());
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

        RateLimitRule savedRule = rateLimitRuleRepository.findById(id)
                .orElseThrow(() -> new RuleNotFoundException(id));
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
    @CacheEvict(cacheNames = "activeRules", allEntries = true)
    public RateLimitRuleResponse updateRule(
            Long id,
            RateLimitRuleRequest request) {

        // 1. Find existing rule
        RateLimitRule rateLimitRule =
                rateLimitRuleRepository.findById(id)
                        .orElseThrow(() -> new RuleNotFoundException(id));

        // 2. Update fields
        rateLimitRule.setRuleName(request.getRuleName().trim());
        rateLimitRule.setRoute(request.getRule().trim());
        rateLimitRule.setHttpMethod(request.getHttpMethod().trim().toUpperCase());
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
    @CacheEvict(cacheNames = "activeRules", allEntries = true)
    public void deleteRule(Long id) {

        RateLimitRule rateLimitRule =
                rateLimitRuleRepository.findById(id)
                        .orElseThrow(() -> new RuleNotFoundException(id));

        rateLimitRuleRepository.delete(rateLimitRule);
    }

    // Find an enabled rule matching the route and HTTP method
    @Override
    @Cacheable(cacheNames = "activeRules", key = "#route + '::' + #httpMethod")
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
