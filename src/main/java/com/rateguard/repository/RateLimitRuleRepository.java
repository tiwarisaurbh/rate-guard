package com.rateguard.repository;

import com.rateguard.entity.RateLimitRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RateLimitRuleRepository extends JpaRepository<RateLimitRule, Long> {

    Optional<RateLimitRule> findByRouteAndHttpMethodAndEnabledTrue(
            String route,
            String httpMethod
    );
}