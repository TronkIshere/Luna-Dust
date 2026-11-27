ALTER TABLE sanctuary_presence ADD COLUMN trade_visit bigint NOT NULL DEFAULT 0 CHECK (trade_visit >= 0);

CREATE TABLE sanctuary_trades (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sender_id bigint NOT NULL REFERENCES accounts (id),
    recipient_id bigint NOT NULL REFERENCES accounts (id),
    sender_visit bigint NOT NULL DEFAULT 0,
    recipient_visit bigint NOT NULL DEFAULT 0,
    revision bigint NOT NULL DEFAULT 0 CHECK (revision >= 0),
    phase text NOT NULL DEFAULT 'invited' CHECK (phase IN ('invited', 'open', 'committed', 'cancelled', 'invalidated')),
    sender_confirmed boolean NOT NULL DEFAULT false,
    recipient_confirmed boolean NOT NULL DEFAULT false,
    sender_offer jsonb NOT NULL DEFAULT '{"gear":[],"supplies":[],"ld":0}',
    recipient_offer jsonb NOT NULL DEFAULT '{"gear":[],"supplies":[],"ld":0}',
    invalid_reason text CHECK (invalid_reason IN ('stale_ownership', 'ineligible_item', 'insufficient_capacity',
        'insufficient_balance', 'empty_trade', 'presence_lost')),
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    CHECK (sender_id <> recipient_id),
    CHECK ((phase = 'invalidated') = (invalid_reason IS NOT NULL)),
    CHECK ((phase = 'committed') = (sender_confirmed AND recipient_confirmed)),
    CHECK (phase IN ('open', 'committed') OR (NOT sender_confirmed AND NOT recipient_confirmed))
);

CREATE INDEX sanctuary_trades_sender ON sanctuary_trades (sender_id, id);
CREATE INDEX sanctuary_trades_recipient ON sanctuary_trades (recipient_id, id);

-- Server-owned effects share the account lock with client commands, without consuming a client sequence.
CREATE TABLE sanctuary_trade_events (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    account_id bigint NOT NULL REFERENCES accounts (id),
    trade_id bigint NOT NULL REFERENCES sanctuary_trades (id),
    after_seq bigint NOT NULL CHECK (after_seq >= 0),
    effect jsonb NOT NULL CHECK (jsonb_typeof(effect) = 'object'),
    UNIQUE (account_id, trade_id)
);

CREATE INDEX sanctuary_trade_events_replay ON sanctuary_trade_events (account_id, after_seq, id);
CREATE INDEX sanctuary_trade_events_tail ON sanctuary_trade_events (account_id, id DESC);
CREATE TRIGGER sanctuary_trade_events_append_only
    BEFORE UPDATE OR DELETE ON sanctuary_trade_events FOR EACH ROW EXECUTE FUNCTION reject_protected_change();
CREATE TRIGGER sanctuary_trade_events_no_truncate
    BEFORE TRUNCATE ON sanctuary_trade_events FOR EACH STATEMENT EXECUTE FUNCTION reject_protected_change();
