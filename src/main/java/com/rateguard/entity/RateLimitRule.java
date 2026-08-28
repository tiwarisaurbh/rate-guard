package com.rateguard.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(
        name = "rate_limit_rules",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_rate_limit_route_method",
                columnNames = {"route", "http_method"}
        )
)
public class RateLimitRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "rule_name", nullable = false, length = 100)
    private String ruleName;

    @Column(name = "route", nullable = false, length = 255)
    private String route;

    @Column(name = "http_method", nullable = false, length = 10)
    private String httpMethod;

    @Column(name = "request_limit", nullable = false)
    private Integer requestLimit;

    @Column(name = "window_seconds", nullable = false)
    private Integer windowSeconds;

    @Column(name = "enabled", nullable = false)
    private Boolean enabled;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
