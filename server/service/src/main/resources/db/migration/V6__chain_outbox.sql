-- Chain outbox (#136, ADR-10): intents written in the game transaction, submitted later by the adapter worker.
-- Status changes only; rows are never deleted.
CREATE TABLE chain_outbox (
    id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    intent_key   text        NOT NULL UNIQUE,
    kind         text        NOT NULL CHECK (kind IN ('mint', 'freeze', 'thaw', 'burn', 'transfer')),
    payload      jsonb       NOT NULL,
    status       text        NOT NULL DEFAULT 'created'
                 CHECK (status IN ('created', 'submitting', 'submitted', 'confirmed', 'finalized', 'failed', 'expired', 'unknown')),
    attempts     int         NOT NULL DEFAULT 0,
    attempt_id   text,
    last_error   text,
    created_at   timestamptz NOT NULL DEFAULT now(),
    updated_at   timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX chain_outbox_status_idx ON chain_outbox (status, id);
CREATE TRIGGER chain_outbox_no_delete BEFORE DELETE ON chain_outbox FOR EACH ROW EXECUTE FUNCTION reject_protected_change();
CREATE TRIGGER chain_outbox_no_truncate BEFORE TRUNCATE ON chain_outbox FOR EACH STATEMENT EXECUTE FUNCTION reject_protected_change();
