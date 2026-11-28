CREATE TABLE provision_purchases (
    id bigint PRIMARY KEY DEFAULT nextval('sanctuary_trade_events_id_seq'),
    account_id bigint NOT NULL REFERENCES accounts (id),
    after_seq bigint NOT NULL CHECK (after_seq >= 0),
    request_key text NOT NULL CHECK (length(request_key) BETWEEN 1 AND 128),
    item_id text NOT NULL,
    quantity integer NOT NULL CHECK (quantity BETWEEN 1 AND 99),
    total bigint NOT NULL CHECK (total > 0),
    effect jsonb NOT NULL CHECK (jsonb_typeof(effect) = 'object'),
    UNIQUE (account_id, request_key)
);
CREATE INDEX provision_purchases_replay ON provision_purchases (account_id, after_seq, id);
CREATE TRIGGER provision_purchases_append_only BEFORE UPDATE OR DELETE ON provision_purchases
    FOR EACH ROW EXECUTE FUNCTION reject_protected_change();
CREATE TRIGGER provision_purchases_no_truncate BEFORE TRUNCATE ON provision_purchases
    FOR EACH STATEMENT EXECUTE FUNCTION reject_protected_change();
