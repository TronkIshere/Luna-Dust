-- The ledger and the journal commit in the same expedition transaction.
CREATE TABLE canto_journal (
    account_id bigint NOT NULL,
    expedition_id bigint NOT NULL,
    route text NOT NULL,
    story boolean NOT NULL,
    boss_defeated boolean NOT NULL,
    objective_done boolean NOT NULL,
    ending text NOT NULL,
    advanced boolean NOT NULL,
    first_gold integer NOT NULL CHECK (first_gold >= 0),
    recorded_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    PRIMARY KEY (account_id, expedition_id),
    FOREIGN KEY (expedition_id, account_id) REFERENCES coop_expedition_members(expedition_id,account_id),
    CHECK (advanced = (story AND boss_defeated AND objective_done AND ending='full_extraction')),
    CHECK (advanced OR first_gold=0)
);
CREATE UNIQUE INDEX canto_first_clear ON canto_journal(account_id,route) WHERE advanced;

-- Only the authenticated player's narrative selections. No inventory or local save blobs.
CREATE TABLE canto_choices (
    account_id bigint NOT NULL REFERENCES guild_profiles(account_id),
    scene text NOT NULL,
    answer integer NOT NULL CHECK(answer BETWEEN 0 AND 2),
    PRIMARY KEY (account_id,scene)
);
