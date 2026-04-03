CREATE TABLE rule_definitions (
    id              BIGSERIAL PRIMARY KEY,
    code            VARCHAR(100)  NOT NULL UNIQUE,
    type            VARCHAR(20)   NOT NULL,
    executor_key    VARCHAR(100)  NOT NULL,
    params          JSONB         NOT NULL DEFAULT '{}',
    message         TEXT          NOT NULL,
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

CREATE TABLE rule_sets (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(200)  NOT NULL,
    flag            VARCHAR(50)   NOT NULL,
    operation       VARCHAR(100)  NOT NULL,
    published_at    TIMESTAMPTZ   NOT NULL,
    active          BOOLEAN       NOT NULL DEFAULT TRUE
);

CREATE INDEX idx_rule_sets_lookup ON rule_sets (flag, operation, active, published_at DESC);

CREATE TABLE rule_set_items (
    id                   BIGSERIAL PRIMARY KEY,
    rule_set_id          BIGINT NOT NULL REFERENCES rule_sets (id) ON DELETE CASCADE,
    rule_definition_id   BIGINT NOT NULL REFERENCES rule_definitions (id),
    sort_order           INT    NOT NULL,
    UNIQUE (rule_set_id, sort_order)
);

CREATE INDEX idx_rule_set_items_set ON rule_set_items (rule_set_id);
