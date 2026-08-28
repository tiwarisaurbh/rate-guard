CREATE TABLE rate_limit_rules (
    id BIGINT NOT NULL AUTO_INCREMENT,
    rule_name VARCHAR(100) NOT NULL,
    route VARCHAR(255) NOT NULL,
    http_method VARCHAR(10) NOT NULL,
    request_limit INTEGER NOT NULL,
    window_seconds INTEGER NOT NULL,
    enabled BOOLEAN NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT pk_rate_limit_rules PRIMARY KEY (id),
    CONSTRAINT uk_rate_limit_route_method UNIQUE (route, http_method),
    CONSTRAINT chk_rate_limit_request_limit CHECK (request_limit > 0),
    CONSTRAINT chk_rate_limit_window_seconds CHECK (window_seconds > 0)
);

CREATE INDEX idx_rate_limit_rule_lookup
    ON rate_limit_rules (route, http_method, enabled);
