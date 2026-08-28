package com.rateguard.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
public class RateLimitRuleRequest {

    @NotBlank(message = "ruleName is required")
    private String ruleName;

    @NotBlank(message = "route is required")
    @Pattern(regexp = "^/.*", message = "route must start with /")
    private String rule;

    @NotBlank(message = "httpMethod is required")
    @Pattern(
            regexp = "(?i)GET|POST|PUT|PATCH|DELETE|HEAD|OPTIONS",
            message = "httpMethod must be a valid HTTP method"
    )
    private String httpMethod;

    @NotNull(message = "requestLimit is required")
    @Positive(message = "requestLimit must be greater than zero")
    private Integer requestLimit;

    @NotNull(message = "windowSeconds is required")
    @Positive(message = "windowSeconds must be greater than zero")
    private Integer windowSeconds;

    @NotNull(message = "enabled is required")
    private Boolean enabled;
}
