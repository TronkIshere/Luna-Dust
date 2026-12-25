-- #519.3. One bonus per account and outbreak, for a boss that fell inside the window.
CREATE TABLE world_bonuses (
    account_id bigint NOT NULL REFERENCES accounts(id),
    cycle_id bigint NOT NULL REFERENCES world_cycles(id),
    expedition_id text NOT NULL,
    gold integer NOT NULL CHECK (gold > 0),
    boss_at timestamptz NOT NULL,
    PRIMARY KEY (account_id, cycle_id)
);
