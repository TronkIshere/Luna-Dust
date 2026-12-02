-- Third-party integration keys (P13 #423, phase plan §6.4). Only a SHA-256 hash of the key is stored.
CREATE TABLE integration_keys (
    id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    account_id   bigint      NOT NULL REFERENCES accounts(id),
    name         text        NOT NULL CHECK (length(name) BETWEEN 1 AND 60),
    key_hash     bytea       NOT NULL UNIQUE,
    limit_minor  bigint      NOT NULL CHECK (limit_minor > 0),
    created_at   timestamptz NOT NULL DEFAULT clock_timestamp(),
    revoked_at   timestamptz
);
CREATE INDEX integration_keys_account ON integration_keys (account_id);

ALTER TABLE crafting_orders ADD COLUMN integration_key bigint REFERENCES integration_keys(id);
-- Settlement events for integrations are read in closing order with this cursor.
CREATE SEQUENCE crafting_order_events;
ALTER TABLE crafting_orders ADD COLUMN event_seq bigint UNIQUE;
UPDATE crafting_orders SET event_seq = nextval('crafting_order_events') WHERE status <> 'open';
CREATE INDEX crafting_orders_integration ON crafting_orders (integration_key) WHERE integration_key IS NOT NULL;
