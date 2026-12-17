-- Seed data. Every statement is idempotent so a persisted volume can be restarted.

INSERT OR IGNORE INTO customers (id, full_name, document_number, email, status, created_at) VALUES
    (1, 'Ana Rivera', '04512345-7', 'ana.rivera@example.com', 'ACTIVE', '2024-01-15T09:00:00Z'),
    (2, 'Carlos Mejia', '06123456-3', 'carlos.mejia@example.com', 'ACTIVE', '2024-02-02T14:30:00Z'),
    (3, 'Lucia Pineda', '07234567-1', 'lucia.pineda@example.com', 'BLOCKED', '2024-03-11T08:15:00Z');

INSERT OR IGNORE INTO phone_lines (id, customer_id, msisdn, line_status, is_primary, activated_at) VALUES
    (1, 1, '50370001111', 'ACTIVE', 1, '2024-01-15T09:05:00Z'),
    (2, 1, '50370002222', 'SUSPENDED', 0, '2024-01-15T09:06:00Z'),
    (3, 2, '50370003333', 'ACTIVE', 1, '2024-02-02T14:35:00Z'),
    (4, 3, '50370004444', 'ACTIVE', 1, '2024-03-11T08:20:00Z'),
    (5, 2, '50370005555', 'ACTIVE', 0, '2024-02-02T14:36:00Z');

INSERT OR IGNORE INTO line_balances (id, phone_line_id, balance_usd, data_mb, updated_at) VALUES
    (1, 1, 10.50, 2048, '2024-04-01T08:00:00Z'),
    (2, 2, 2.00, 512, '2024-04-01T08:00:00Z'),
    (3, 3, 0.75, 100, '2024-04-01T08:00:00Z'),
    (4, 4, 5.00, 1024, '2024-04-01T08:00:00Z');

INSERT OR IGNORE INTO rate_tariffs (id, transaction_type, unit_label, cost_usd, active) VALUES
    (1, 'CALL_MIN', 'minuto', 0.50, 0),
    (2, 'CALL_MIN', 'minuto', 0.15, 1),
    (3, 'SMS', 'sms', 0.05, 1),
    (4, 'NAVIGATION_MB', 'MB fuera de paquete', 0.01, 1);
