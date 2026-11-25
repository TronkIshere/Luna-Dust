-- Settlement projection (#91): the authoritative expedition receipt, recorded once per (account, expedition) in the same
-- transaction as the command that ended the run. All tables are append-only.

CREATE TABLE settlements (
    account_id     bigint      NOT NULL REFERENCES accounts (id),
    expedition_id  text        NOT NULL,
    ending         text        NOT NULL CHECK (ending IN ('full_extraction', 'partial_extraction', 'desperate_retreat', 'party_wipe')),
    dust_awarded   bigint      NOT NULL CHECK (dust_awarded >= 0),
    ledger_tx      bigint REFERENCES ledger_transactions (id),
    receipt        jsonb       NOT NULL,
    settled_at     timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (account_id, expedition_id)
);

CREATE TABLE chronicle_entries (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    account_id    bigint      NOT NULL REFERENCES accounts (id),
    expedition_id text        NOT NULL,
    member_id     text        NOT NULL,
    kind          text        NOT NULL CHECK (kind IN ('death')),
    entry         jsonb       NOT NULL,
    created_at    timestamptz NOT NULL DEFAULT now(),
    UNIQUE (account_id, expedition_id, member_id, kind)
);

CREATE TABLE item_burns (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    account_id    bigint      NOT NULL REFERENCES accounts (id),
    expedition_id text        NOT NULL,
    item_id       text        NOT NULL,
    template_id   text        NOT NULL,
    source        text        NOT NULL,
    quantity      int         NOT NULL CHECK (quantity > 0),
    member_id     text,
    created_at    timestamptz NOT NULL DEFAULT now(),
    UNIQUE (account_id, expedition_id, item_id)
);

DO $$
DECLARE t text;
BEGIN
    FOREACH t IN ARRAY ARRAY['settlements', 'chronicle_entries', 'item_burns'] LOOP
        EXECUTE format('CREATE TRIGGER %I_append_only BEFORE UPDATE OR DELETE ON %I FOR EACH ROW EXECUTE FUNCTION reject_protected_change()', t, t);
        EXECUTE format('CREATE TRIGGER %I_no_truncate BEFORE TRUNCATE ON %I FOR EACH STATEMENT EXECUTE FUNCTION reject_protected_change()', t, t);
    END LOOP;
END
$$;
