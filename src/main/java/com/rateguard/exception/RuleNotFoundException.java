package com.rateguard.exception;

public class RuleNotFoundException extends RuntimeException {

    public RuleNotFoundException(Long id) {
        super("Rate limit rule not found with id: " + id);
    }
}
