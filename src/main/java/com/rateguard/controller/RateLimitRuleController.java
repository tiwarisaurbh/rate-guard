package com.rateguard.controller;

import com.rateguard.dto.RateLimitRuleRequest;
import com.rateguard.dto.RateLimitRuleResponse;
import com.rateguard.service.RateLimitRuleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/v1/rules")
@RequiredArgsConstructor
public class RateLimitRuleController {

    private final RateLimitRuleService rateLimitRuleService;

    // CREATE
    @PostMapping
    public RateLimitRuleResponse createRule(
            @Valid @RequestBody RateLimitRuleRequest request) {

        log.info("Received request to create a new rate limit rule.");

        return rateLimitRuleService.createRule(request);
    }

    // GET ALL
    @GetMapping
    public List<RateLimitRuleResponse> getAllRules() {

        log.info("Received request to get all rate limit rules.");

        return rateLimitRuleService.getAllRules();
    }

    // GET BY ID
    @GetMapping("/{id}")
    public RateLimitRuleResponse getRuleById(
            @PathVariable Long id) {

        log.info("Received request to get rate limit rule by id: {}", id);

        return rateLimitRuleService.getRuleById(id);
    }

    // UPDATE
    @PutMapping("/{id}")
    public RateLimitRuleResponse updateRule(
            @PathVariable Long id,
            @Valid @RequestBody RateLimitRuleRequest request) {

        return rateLimitRuleService.updateRule(id, request);
    }

    // DELETE
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRule(
            @PathVariable Long id) {

        rateLimitRuleService.deleteRule(id);

        return ResponseEntity.noContent().build();
    }
}
