-- Shared Sanctuary (#307, ADR-09): authoritative presence, invitations and parties of two.
-- One presence row per account, ever: reconnecting replaces the position, never adds a row. Leaving or timing out only
-- ages seen_at, so the per-account move seq keeps rising across reconnects and a late move from an old connection is stale.
CREATE TABLE sanctuary_presence (
    account_id bigint PRIMARY KEY REFERENCES accounts (id),
    x          integer     NOT NULL,
    y          integer     NOT NULL,
    seq        bigint      NOT NULL DEFAULT 0,
    moved_at   timestamptz NOT NULL DEFAULT now(),
    seen_at    timestamptz NOT NULL DEFAULT now()
);
CREATE TRIGGER sanctuary_presence_no_delete BEFORE DELETE ON sanctuary_presence FOR EACH ROW EXECUTE FUNCTION reject_protected_change();
CREATE TRIGGER sanctuary_presence_no_truncate BEFORE TRUNCATE ON sanctuary_presence FOR EACH STATEMENT EXECUTE FUNCTION reject_protected_change();

-- A party groups accounts for one campaign expedition; two-player expeditions (#309) reference parties.id.
CREATE TABLE parties (
    id                bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    leader_account_id bigint      NOT NULL REFERENCES accounts (id),
    status            text        NOT NULL DEFAULT 'forming' CHECK (status IN ('forming', 'embarked', 'disbanded')),
    created_at        timestamptz NOT NULL DEFAULT now(),
    embarked_at       timestamptz,
    disbanded_at      timestamptz
);

-- An account is in at most one active party; leaving sets left_at.
CREATE TABLE party_members (
    party_id   bigint      NOT NULL REFERENCES parties (id),
    account_id bigint      NOT NULL REFERENCES accounts (id),
    joined_at  timestamptz NOT NULL DEFAULT now(),
    left_at    timestamptz,
    PRIMARY KEY (party_id, account_id)
);
CREATE UNIQUE INDEX party_members_one_active ON party_members (account_id) WHERE left_at IS NULL;

CREATE TABLE party_invitations (
    id              bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    from_account_id bigint      NOT NULL REFERENCES accounts (id),
    to_account_id   bigint      NOT NULL REFERENCES accounts (id),
    status          text        NOT NULL DEFAULT 'pending' CHECK (status IN ('pending', 'accepted', 'declined', 'cancelled')),
    party_id        bigint REFERENCES parties (id),
    created_at      timestamptz NOT NULL DEFAULT now(),
    resolved_at     timestamptz,
    CHECK (from_account_id <> to_account_id)
);
CREATE UNIQUE INDEX party_invitations_one_pending ON party_invitations (from_account_id, to_account_id) WHERE status = 'pending';

CREATE TRIGGER parties_no_delete BEFORE DELETE ON parties FOR EACH ROW EXECUTE FUNCTION reject_protected_change();
CREATE TRIGGER parties_no_truncate BEFORE TRUNCATE ON parties FOR EACH STATEMENT EXECUTE FUNCTION reject_protected_change();
CREATE TRIGGER party_members_no_delete BEFORE DELETE ON party_members FOR EACH ROW EXECUTE FUNCTION reject_protected_change();
CREATE TRIGGER party_members_no_truncate BEFORE TRUNCATE ON party_members FOR EACH STATEMENT EXECUTE FUNCTION reject_protected_change();
CREATE TRIGGER party_invitations_no_delete BEFORE DELETE ON party_invitations FOR EACH ROW EXECUTE FUNCTION reject_protected_change();
CREATE TRIGGER party_invitations_no_truncate BEFORE TRUNCATE ON party_invitations FOR EACH STATEMENT EXECUTE FUNCTION reject_protected_change();
