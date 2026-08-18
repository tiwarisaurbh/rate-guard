package com.rateguard.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
public class RateLimitRuleRequest {

    private String ruleName;

    private String rule;

    private  String httpMethod;

    private Integer requestLimit;

    private Integer windowSeconds;

    private Boolean enabled;



}
