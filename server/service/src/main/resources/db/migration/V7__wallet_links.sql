-- Wallet linking (#139, ADR-10): one-time challenges and account-wallet links. Links are never deleted; unlinking
-- sets unlinked_at. At most one active link per account and per wallet address.
CREATE TABLE wallet_challenges (
    id          text PRIMARY KEY,
    account_id  bigint      NOT NULL REFERENCES accounts (id),
    message     text        NOT NULL,
    expires_at  timestamptz NOT NULL,
    consumed_at timestamptz
);

CREATE TABLE wallet_links (
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    account_id  bigint      NOT NULL REFERENCES accounts (id),
    address     text        NOT NULL,
    linked_at   timestamptz NOT NULL DEFAULT now(),
    unlinked_at timestamptz
);
CREATE UNIQUE INDEX wallet_links_active_account ON wallet_links (account_id) WHERE unlinked_at IS NULL;
CREATE UNIQUE INDEX wallet_links_active_address ON wallet_links (address) WHERE unlinked_at IS NULL;
CREATE TRIGGER wallet_links_no_delete BEFORE DELETE ON wallet_links FOR EACH ROW EXECUTE FUNCTION reject_protected_change();
CREATE TRIGGER wallet_links_no_truncate BEFORE TRUNCATE ON wallet_links FOR EACH STATEMENT EXECUTE FUNCTION reject_protected_change();
