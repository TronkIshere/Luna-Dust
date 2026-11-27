CREATE TABLE fallen_recovery_contracts (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    account_id bigint NOT NULL REFERENCES accounts(id),
    expedition_id text NOT NULL,
    coop_expedition_id bigint REFERENCES coop_expeditions(id),
    pack_version integer NOT NULL CHECK (pack_version > 0),
    seed integer NOT NULL,
    scenario text NOT NULL,
    difficulty text NOT NULL,
    modifier jsonb NOT NULL CHECK (jsonb_typeof(modifier) = 'object'),
    layout jsonb NOT NULL CHECK (jsonb_typeof(layout) = 'object'),
    expires_at timestamptz,
    room_id text,
    UNIQUE NULLS NOT DISTINCT (account_id, expedition_id, coop_expedition_id)
);

CREATE INDEX fallen_contract_expiry ON fallen_recovery_contracts (expires_at) WHERE expires_at IS NOT NULL;

CREATE TABLE fallen_recovery_items (
    contract_id bigint NOT NULL REFERENCES fallen_recovery_contracts(id),
    item_id text NOT NULL,
    template_id text NOT NULL,
    kind text NOT NULL CHECK (kind IN ('WEAPON', 'ARMOR', 'TRINKET')),
    member_id text NOT NULL,
    room_id text NOT NULL,
    state text NOT NULL DEFAULT 'fallen' CHECK (state IN ('fallen', 'looted', 'recovered', 'burned')),
    PRIMARY KEY (contract_id, item_id)
);

CREATE TABLE fallen_recovery_events (
    contract_id bigint NOT NULL,
    item_id text NOT NULL,
    state text NOT NULL CHECK (state IN ('fallen', 'looted', 'recovered', 'burned')),
    account_id bigint REFERENCES accounts(id),
    occurred_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    PRIMARY KEY (contract_id, item_id, state),
    FOREIGN KEY (contract_id, item_id) REFERENCES fallen_recovery_items(contract_id, item_id)
);

CREATE TABLE fallen_recovery_effects (
    id bigint PRIMARY KEY DEFAULT nextval('sanctuary_trade_events_id_seq'),
    contract_id bigint NOT NULL,
    item_id text NOT NULL,
    account_id bigint NOT NULL REFERENCES accounts(id),
    after_seq bigint NOT NULL CHECK (after_seq >= 0),
    effect jsonb NOT NULL CHECK (jsonb_typeof(effect) = 'object'),
    UNIQUE (contract_id, item_id, account_id),
    FOREIGN KEY (contract_id, item_id) REFERENCES fallen_recovery_items(contract_id, item_id)
);

CREATE INDEX fallen_effects_replay ON fallen_recovery_effects (account_id, after_seq, id);
CREATE TRIGGER fallen_events_append_only BEFORE UPDATE OR DELETE ON fallen_recovery_events FOR EACH ROW EXECUTE FUNCTION reject_protected_change();
CREATE TRIGGER fallen_events_no_truncate BEFORE TRUNCATE ON fallen_recovery_events FOR EACH STATEMENT EXECUTE FUNCTION reject_protected_change();
CREATE TRIGGER fallen_effects_append_only BEFORE UPDATE OR DELETE ON fallen_recovery_effects FOR EACH ROW EXECUTE FUNCTION reject_protected_change();
CREATE TRIGGER fallen_effects_no_truncate BEFORE TRUNCATE ON fallen_recovery_effects FOR EACH STATEMENT EXECUTE FUNCTION reject_protected_change();
