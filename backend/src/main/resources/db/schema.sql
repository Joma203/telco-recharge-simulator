-- Initial schema for the telco recharge and usage simulator (SQLite).

CREATE TABLE IF NOT EXISTS customers (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    full_name       TEXT    NOT NULL,
    document_number TEXT    NOT NULL UNIQUE,
    email           TEXT,
    status          TEXT    NOT NULL DEFAULT 'ACTIVE',
    created_at      TEXT    NOT NULL
);

CREATE TABLE IF NOT EXISTS phone_lines (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    customer_id  INTEGER NOT NULL REFERENCES customers (id),
    msisdn       TEXT    NOT NULL UNIQUE,
    line_status  TEXT    NOT NULL DEFAULT 'ACTIVE',
    is_primary   INTEGER NOT NULL DEFAULT 0,
    activated_at TEXT    NOT NULL
);

CREATE TABLE IF NOT EXISTS line_balances (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    phone_line_id INTEGER NOT NULL UNIQUE REFERENCES phone_lines (id),
    balance_usd   REAL    NOT NULL DEFAULT 0,
    data_mb       INTEGER NOT NULL DEFAULT 0,
    updated_at    TEXT    NOT NULL
);

CREATE TABLE IF NOT EXISTS rate_tariffs (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    transaction_type TEXT    NOT NULL,
    unit_label       TEXT    NOT NULL,
    cost_usd         REAL    NOT NULL,
    active           INTEGER NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS usage_transactions (
    id                 INTEGER PRIMARY KEY AUTOINCREMENT,
    phone_line_id      INTEGER NOT NULL REFERENCES phone_lines (id),
    transaction_type   TEXT    NOT NULL,
    quantity           REAL    NOT NULL,
    charged_usd        REAL    NOT NULL DEFAULT 0,
    data_mb_consumed   REAL    NOT NULL DEFAULT 0,
    status             TEXT    NOT NULL,
    failure_reason     TEXT,
    created_at         TEXT    NOT NULL
);

CREATE TABLE IF NOT EXISTS recharge_operations (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    phone_line_id INTEGER NOT NULL REFERENCES phone_lines (id),
    recharge_type TEXT    NOT NULL,
    amount_input  REAL    NOT NULL,
    converted_usd REAL,
    converted_mb  REAL,
    created_at    TEXT    NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_phone_lines_customer ON phone_lines (customer_id);
CREATE INDEX IF NOT EXISTS idx_usage_transactions_line ON usage_transactions (phone_line_id);
CREATE INDEX IF NOT EXISTS idx_recharge_operations_line ON recharge_operations (phone_line_id);
CREATE INDEX IF NOT EXISTS idx_rate_tariffs_type ON rate_tariffs (transaction_type);
