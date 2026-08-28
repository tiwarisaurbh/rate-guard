package com.rateguard.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RateLimitRuleRequestValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void acceptsValidRule() {
        RateLimitRuleRequest request = new RateLimitRuleRequest(
                "Login limit", "/api/v1/login", "POST", 10, 60, true
        );

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void rejectsBlankRouteInvalidMethodAndNonPositiveLimits() {
        RateLimitRuleRequest request = new RateLimitRuleRequest(
                "", "login", "TRACE", 0, -1, null
        );

        assertEquals(6, validator.validate(request).size());
    }
}
