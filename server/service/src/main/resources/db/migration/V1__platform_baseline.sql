-- Platform baseline (ADR-06, #83): generic tables only. Game-specific tables arrive with #90/#91.
-- Protected tables are append-only or delete-free, enforced here so no code path can bypass it.

CREATE TABLE accounts (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email         text        NOT NULL,
    password_hash text        NOT NULL,
    roles         text[]      NOT NULL DEFAULT '{}',
    status        text        NOT NULL DEFAULT 'active' CHECK (status IN ('active', 'disabled')),
    created_at    timestamptz NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX accounts_email_key ON accounts (lower(email));

CREATE TABLE audit_log (
    id               bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    at               timestamptz NOT NULL DEFAULT now(),
    actor_account_id bigint REFERENCES accounts (id),
    action           text        NOT NULL,
    subject          text,
    details          jsonb       NOT NULL DEFAULT '{}'
);

-- Idempotency-Key records (ADR-07 part 2): one row per (account, operation, key), kept 7 days (#85).
CREATE TABLE idempotency_records (
    account_id      bigint      NOT NULL REFERENCES accounts (id),
    scope           text        NOT NULL,
    idempotency_key text        NOT NULL CHECK (length(idempotency_key) BETWEEN 1 AND 128),
    request_hash    text        NOT NULL,
    response_status int,
    response_body   jsonb,
    created_at      timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (account_id, scope, idempotency_key)
);

-- Per-resource sequence numbers and the append-only command log (ADR-06).
CREATE TABLE sequenced_resources (
    resource_type text   NOT NULL,
    resource_id   text   NOT NULL,
    last_seq      bigint NOT NULL DEFAULT 0 CHECK (last_seq >= 0),
    PRIMARY KEY (resource_type, resource_id)
);
CREATE TABLE command_log (
    resource_type text        NOT NULL,
    resource_id   text        NOT NULL,
    seq           bigint      NOT NULL CHECK (seq > 0),
    command       jsonb       NOT NULL,
    response      jsonb       NOT NULL,
    created_at    timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (resource_type, resource_id, seq),
    FOREIGN KEY (resource_type, resource_id) REFERENCES sequenced_resources
);

-- Double-entry ledger in integer minor units (ADR-06). Corrections are reversal transactions.
CREATE TABLE ledger_accounts (
    id               bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code             text        NOT NULL UNIQUE,
    kind             text        NOT NULL CHECK (kind IN ('player', 'system')),
    owner_account_id bigint REFERENCES accounts (id),
    balance          bigint      NOT NULL DEFAULT 0,
    created_at       timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT player_balance_non_negative CHECK (kind <> 'player' OR balance >= 0)
);
CREATE TABLE ledger_transactions (
    id              bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    idempotency_key text        NOT NULL UNIQUE,
    reversal_of     bigint REFERENCES ledger_transactions (id),
    memo            text,
    created_at      timestamptz NOT NULL DEFAULT now()
);
CREATE TABLE ledger_entries (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    transaction_id bigint NOT NULL REFERENCES ledger_transactions (id),
    account_id     bigint NOT NULL REFERENCES ledger_accounts (id),
    amount         bigint NOT NULL CHECK (amount <> 0)
);
CREATE INDEX ledger_entries_transaction_idx ON ledger_entries (transaction_id);
CREATE INDEX ledger_entries_account_idx ON ledger_entries (account_id);

-- SQLSTATE LD001 = protected-table violation (documented in DEVELOPMENT_ENVIRONMENT §4.7).
CREATE FUNCTION reject_protected_change() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION '% on protected table % is not allowed', TG_OP, TG_TABLE_NAME USING ERRCODE = 'LD001';
END
$$;

DO $$
DECLARE t text;
BEGIN
    -- Append-only: no UPDATE, DELETE or TRUNCATE.
    FOREACH t IN ARRAY ARRAY['audit_log', 'command_log', 'ledger_transactions', 'ledger_entries'] LOOP
        EXECUTE format('CREATE TRIGGER %I_append_only BEFORE UPDATE OR DELETE ON %I FOR EACH ROW EXECUTE FUNCTION reject_protected_change()', t, t);
        EXECUTE format('CREATE TRIGGER %I_no_truncate BEFORE TRUNCATE ON %I FOR EACH STATEMENT EXECUTE FUNCTION reject_protected_change()', t, t);
    END LOOP;
    -- Status changes only: UPDATE allowed, no DELETE or TRUNCATE.
    FOREACH t IN ARRAY ARRAY['accounts', 'ledger_accounts', 'sequenced_resources'] LOOP
        EXECUTE format('CREATE TRIGGER %I_no_delete BEFORE DELETE ON %I FOR EACH ROW EXECUTE FUNCTION reject_protected_change()', t, t);
        EXECUTE format('CREATE TRIGGER %I_no_truncate BEFORE TRUNCATE ON %I FOR EACH STATEMENT EXECUTE FUNCTION reject_protected_change()', t, t);
    END LOOP;
END
$$;
