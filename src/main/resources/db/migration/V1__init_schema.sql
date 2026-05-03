CREATE EXTENSION IF NOT EXISTS "pgcrypto";

CREATE TABLE tenants (
    id          UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(255) NOT NULL,
    api_key     VARCHAR(255) NOT NULL UNIQUE,
    active      BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE cost_policies (
    id               UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id        UUID         NOT NULL REFERENCES tenants(id),
    cost_unit        VARCHAR(20)  NOT NULL DEFAULT 'TOKENS',
    extractor_type   VARCHAR(20)  NOT NULL DEFAULT 'OPENAI',
    limit_per_minute BIGINT       NOT NULL DEFAULT 10000,
    limit_per_hour   BIGINT       NOT NULL DEFAULT 100000,
    limit_per_day    BIGINT       NOT NULL DEFAULT 1000000,
    upstream_url     VARCHAR(500) NOT NULL,
    CONSTRAINT uq_cost_policy_tenant UNIQUE (tenant_id)
);

CREATE TABLE usage_records (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id   UUID         NOT NULL REFERENCES tenants(id),
    user_id     VARCHAR(255),
    cost        BIGINT       NOT NULL,
    cost_unit   VARCHAR(20)  NOT NULL,
    endpoint    VARCHAR(500),
    recorded_at TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_usage_tenant_time ON usage_records (tenant_id, recorded_at DESC);
CREATE INDEX idx_tenants_api_key   ON tenants (api_key) WHERE active = TRUE;
