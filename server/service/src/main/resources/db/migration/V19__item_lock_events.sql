CREATE TABLE item_lock_events (
    id bigint PRIMARY KEY DEFAULT nextval('sanctuary_trade_events_id_seq'),
    account_id bigint NOT NULL REFERENCES accounts (id),
    after_seq bigint NOT NULL CHECK (after_seq >= 0),
    operation_id text NOT NULL CHECK (length(operation_id) BETWEEN 1 AND 128),
    item_id text NOT NULL CHECK (length(item_id) BETWEEN 1 AND 256),
    action text NOT NULL CHECK (action IN ('lock', 'unlock')),
    effect jsonb NOT NULL CHECK (jsonb_typeof(effect) = 'object'),
    UNIQUE (account_id, operation_id, action)
);
CREATE INDEX item_lock_events_replay ON item_lock_events (account_id, after_seq, id);
CREATE TRIGGER item_lock_events_append_only BEFORE UPDATE OR DELETE ON item_lock_events
    FOR EACH ROW EXECUTE FUNCTION reject_protected_change();
CREATE TRIGGER item_lock_events_no_truncate BEFORE TRUNCATE ON item_lock_events
    FOR EACH STATEMENT EXECUTE FUNCTION reject_protected_change();
