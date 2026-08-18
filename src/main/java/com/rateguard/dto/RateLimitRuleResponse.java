package com.rateguard.dto;


import lombok.*;

import java.time.LocalDateTime;

@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RateLimitRuleResponse {


    private  Long id;

    private String ruleName;

    private String rule;

    private String  httpMethod;

    private Integer requestLimit;

    private Integer windowSeconds;

    private Boolean enabled;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

}

