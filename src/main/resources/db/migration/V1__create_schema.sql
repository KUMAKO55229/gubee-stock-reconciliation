-- Stock balance: current state per (accountId, sku)
CREATE TABLE IF NOT EXISTS stock_balance (
    id               BIGSERIAL PRIMARY KEY,
    account_id       VARCHAR(255) NOT NULL,
    sku              VARCHAR(255) NOT NULL,
    available_quantity INTEGER     NOT NULL DEFAULT 0,
    last_updated_at  TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_stock_balance_account_sku UNIQUE (account_id, sku)
);

-- Stock event: every received event with its processing status
CREATE TABLE IF NOT EXISTS stock_event (
    event_id         VARCHAR(255) PRIMARY KEY,
    type             VARCHAR(64)  NOT NULL,
    occurred_at      TIMESTAMPTZ  NOT NULL,
    received_at      TIMESTAMPTZ  NOT NULL,
    account_id       VARCHAR(255) NOT NULL,
    sku              VARCHAR(255) NOT NULL,
    marketplace      VARCHAR(128),
    external_order_id VARCHAR(255),
    quantity         INTEGER,
    available        INTEGER,
    quantity_sent    INTEGER,
    reason           VARCHAR(255),
    status           VARCHAR(32)  NOT NULL,
    status_reason    VARCHAR(512)
);

CREATE INDEX IF NOT EXISTS idx_stock_event_status ON stock_event (status);
CREATE INDEX IF NOT EXISTS idx_stock_event_account_sku ON stock_event (account_id, sku);

-- Stock history: full audit trail of balance changes
CREATE TABLE IF NOT EXISTS stock_history (
    id               BIGSERIAL PRIMARY KEY,
    account_id       VARCHAR(255) NOT NULL,
    sku              VARCHAR(255) NOT NULL,
    event_id         VARCHAR(255) NOT NULL,
    event_type       VARCHAR(64)  NOT NULL,
    marketplace      VARCHAR(128),
    quantity_before  INTEGER      NOT NULL,
    quantity_after   INTEGER      NOT NULL,
    delta            INTEGER      NOT NULL,
    description      VARCHAR(512),
    occurred_at      TIMESTAMPTZ  NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_stock_history_account_sku ON stock_history (account_id, sku, occurred_at);

-- Order tracking: tracks orders to prevent duplicate restorations
CREATE TABLE IF NOT EXISTS order_tracking (
    id               BIGSERIAL PRIMARY KEY,
    marketplace      VARCHAR(128) NOT NULL,
    account_id       VARCHAR(255) NOT NULL,
    external_order_id VARCHAR(255) NOT NULL,
    sku              VARCHAR(255) NOT NULL,
    quantity         INTEGER      NOT NULL,
    status           VARCHAR(32)  NOT NULL,
    stock_restored   BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at       TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_order_tracking UNIQUE (account_id, external_order_id, sku)
);

CREATE INDEX IF NOT EXISTS idx_order_tracking_lookup ON order_tracking (account_id, external_order_id, sku);
