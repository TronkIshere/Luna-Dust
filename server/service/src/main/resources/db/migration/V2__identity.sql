-- Identity (ADR-11, #84): rotating refresh-token families and per-account+IP login lockout.

CREATE TABLE refresh_tokens (
    id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    family_id  uuid        NOT NULL,
    account_id bigint      NOT NULL REFERENCES accounts (id),
    token_hash text        NOT NULL UNIQUE,  -- SHA-256 hex; the token itself is never stored
    status     text        NOT NULL DEFAULT 'active' CHECK (status IN ('active', 'rotated', 'revoked')),
    expires_at timestamptz NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX refresh_tokens_family_idx ON refresh_tokens (family_id);

CREATE TABLE login_attempts (
    account_id   bigint      NOT NULL REFERENCES accounts (id),
    ip           text        NOT NULL,
    failures     int         NOT NULL DEFAULT 0,
    locked_until timestamptz,
    PRIMARY KEY (account_id, ip)
);

CREATE TRIGGER refresh_tokens_no_delete BEFORE DELETE ON refresh_tokens FOR EACH ROW EXECUTE FUNCTION reject_protected_change();
CREATE TRIGGER refresh_tokens_no_truncate BEFORE TRUNCATE ON refresh_tokens FOR EACH STATEMENT EXECUTE FUNCTION reject_protected_change();
