-- Forge writes use the same account command boundary as purchases and equipment changes.
CREATE TABLE forge_inventory_events (
    id bigint PRIMARY KEY DEFAULT nextval('sanctuary_trade_events_id_seq'),
    account_id bigint NOT NULL REFERENCES accounts(id),
    after_seq bigint NOT NULL CHECK (after_seq >= 0),
    request_key text NOT NULL,
    operation text NOT NULL,
    receipt jsonb NOT NULL,
    effect jsonb NOT NULL,
    UNIQUE (account_id, request_key)
);
CREATE INDEX forge_inventory_account_sequence ON forge_inventory_events (account_id, after_seq, id);
CREATE TRIGGER forge_inventory_append_only BEFORE UPDATE OR DELETE ON forge_inventory_events
    FOR EACH ROW EXECUTE FUNCTION reject_protected_change();
CREATE TRIGGER forge_inventory_no_truncate BEFORE TRUNCATE ON forge_inventory_events
    FOR EACH STATEMENT EXECUTE FUNCTION reject_protected_change();
ALTER TABLE coop_roster_choices ADD COLUMN packed_supplies jsonb;
ALTER TABLE fallen_recovery_items ADD COLUMN gear_condition jsonb;
