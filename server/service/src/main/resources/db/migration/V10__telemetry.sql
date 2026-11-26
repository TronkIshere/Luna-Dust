-- Basic telemetry (#112): gameplay and economy events the server emits from authoritative command replies, in the same
-- transaction as the command, so each is recorded exactly once. Only a pseudonymous account id and game ids are stored:
-- no email, name, address, IP or free text (LIVE_OPERATIONS §6). Not a source of truth, so rows may be deleted for
-- retention (no append-only trigger and no foreign key to accounts).
CREATE TABLE telemetry_events (
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    event       text        NOT NULL CHECK (event IN ('expedition_started', 'expedition_outcome', 'stress_break', 'dust_changed')),
    account_id  bigint      NOT NULL,
    session_id  text        NOT NULL,
    data        jsonb       NOT NULL CHECK (octet_length(data::text) <= 2048),
    occurred_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX telemetry_events_event_time ON telemetry_events (event, occurred_at);
