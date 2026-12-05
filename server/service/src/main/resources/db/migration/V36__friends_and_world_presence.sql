-- #505: friends, and where players are on the Canto I story maps.

-- One row per pair (low < high). Pending until the other side accepts; a declined, cancelled or removed pair is deleted.
CREATE TABLE friendships (
    low_account_id  bigint      NOT NULL REFERENCES accounts (id),
    high_account_id bigint      NOT NULL REFERENCES accounts (id),
    requested_by    bigint      NOT NULL REFERENCES accounts (id),
    status          text        NOT NULL CHECK (status IN ('pending', 'accepted')),
    created_at      timestamptz NOT NULL DEFAULT now(),
    accepted_at     timestamptz,
    PRIMARY KEY (low_account_id, high_account_id),
    CHECK (low_account_id < high_account_id),
    CHECK (requested_by IN (low_account_id, high_account_id))
);
CREATE INDEX friendships_high ON friendships (high_account_id);

-- The last position a player reported on a story map zone; present while seen in the last 15 seconds.
CREATE TABLE world_presence (
    account_id bigint      PRIMARY KEY REFERENCES accounts (id),
    zone       text        NOT NULL CHECK (char_length(zone) BETWEEN 1 AND 64),
    x          int         NOT NULL,
    y          int         NOT NULL,
    seq        bigint      NOT NULL DEFAULT 0,
    seen_at    timestamptz NOT NULL DEFAULT clock_timestamp()
);
CREATE INDEX world_presence_zone ON world_presence (zone, seen_at);
