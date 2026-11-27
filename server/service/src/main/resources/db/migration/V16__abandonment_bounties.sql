CREATE TABLE bounty_assistance_events (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    expedition_id bigint NOT NULL,
    encounter_id bigint NOT NULL,
    account_id bigint NOT NULL,
    kind text NOT NULL CHECK (kind IN ('request', 'withdraw', 'agree')),
    observed_revision bigint NOT NULL CHECK (observed_revision >= 0),
    related_event_id bigint REFERENCES bounty_assistance_events(id),
    CHECK ((kind = 'agree') = (related_event_id IS NOT NULL)),
    recorded_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    FOREIGN KEY (expedition_id, encounter_id) REFERENCES coop_encounters(expedition_id, id),
    FOREIGN KEY (expedition_id, account_id) REFERENCES coop_expedition_members(expedition_id, account_id)
);
CREATE INDEX bounty_assistance_latest ON bounty_assistance_events (expedition_id, encounter_id, account_id, id DESC);

CREATE TABLE bounty_extraction_warnings (
    token uuid PRIMARY KEY,
    expedition_id bigint NOT NULL,
    observed_revision bigint NOT NULL CHECK (observed_revision >= 0),
    went_to_extract bigint NOT NULL,
    assistance_event_id bigint NOT NULL REFERENCES bounty_assistance_events(id),
    FOREIGN KEY (expedition_id, went_to_extract) REFERENCES coop_expedition_members(expedition_id, account_id),
    UNIQUE (expedition_id, observed_revision, assistance_event_id)
);

CREATE TABLE bounty_coop_presence (
    expedition_id bigint NOT NULL,
    account_id bigint NOT NULL,
    seen_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    PRIMARY KEY (expedition_id, account_id),
    FOREIGN KEY (expedition_id, account_id) REFERENCES coop_expedition_members(expedition_id, account_id)
);

CREATE TABLE bounty_contracts (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    expedition_id bigint NOT NULL,
    extraction_revision bigint NOT NULL,
    assistance_event_id bigint NOT NULL REFERENCES bounty_assistance_events(id),
    wanted bigint NOT NULL REFERENCES accounts(id),
    abandoned bigint NOT NULL REFERENCES accounts(id),
    recorded_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    CHECK (wanted <> abandoned),
    FOREIGN KEY (expedition_id, extraction_revision) REFERENCES coop_events(expedition_id, revision),
    UNIQUE (expedition_id, extraction_revision),
    UNIQUE (assistance_event_id)
);

CREATE TABLE bounty_hunt_presence (
    account_id bigint PRIMARY KEY REFERENCES accounts(id),
    sanctuary_visit bigint NOT NULL,
    roster jsonb NOT NULL CHECK (jsonb_typeof(roster) = 'array' AND jsonb_array_length(roster) = 2),
    until_at timestamptz NOT NULL
);

CREATE TABLE bounty_hunts (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    contract_id bigint NOT NULL REFERENCES bounty_contracts(id),
    hunter bigint NOT NULL REFERENCES accounts(id),
    wanted bigint NOT NULL REFERENCES accounts(id),
    pack_version integer NOT NULL CHECK (pack_version > 0),
    seed integer NOT NULL,
    hunter_roster jsonb NOT NULL CHECK (jsonb_typeof(hunter_roster) = 'array'),
    wanted_roster jsonb NOT NULL CHECK (jsonb_typeof(wanted_roster) = 'array'),
    hunter_after_seq bigint NOT NULL CHECK (hunter_after_seq >= 0),
    wanted_after_seq bigint NOT NULL CHECK (wanted_after_seq >= 0),
    hunter_effect bigint NOT NULL CHECK (hunter_effect >= 0),
    wanted_effect bigint NOT NULL CHECK (wanted_effect >= 0),
    revision bigint NOT NULL DEFAULT 0 CHECK (revision >= 0),
    deadline_at timestamptz,
    state text NOT NULL DEFAULT 'active' CHECK (state IN ('active', 'hunter_won', 'target_won', 'expired')),
    opened_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    CHECK (hunter <> wanted),
    CHECK ((state = 'active') = (deadline_at IS NOT NULL))
);
CREATE UNIQUE INDEX bounty_hunt_one_active_claim ON bounty_hunts (contract_id) WHERE state = 'active';
CREATE INDEX bounty_hunt_deadlines ON bounty_hunts (deadline_at) WHERE state = 'active';

CREATE TABLE bounty_hunt_actions (
    hunt_id bigint NOT NULL REFERENCES bounty_hunts(id),
    revision bigint NOT NULL CHECK (revision > 0),
    actor bigint NOT NULL REFERENCES accounts(id),
    command jsonb NOT NULL CHECK (jsonb_typeof(command) = 'object'),
    PRIMARY KEY (hunt_id, revision)
);

CREATE TABLE bounty_budget (
    version integer PRIMARY KEY CHECK (version = 1),
    remaining_ld integer NOT NULL CHECK (remaining_ld BETWEEN 0 AND 24)
);
INSERT INTO bounty_budget (version, remaining_ld) VALUES (1, 24);

CREATE TABLE bounty_payouts (
    id bigint PRIMARY KEY DEFAULT nextval('sanctuary_trade_events_id_seq'),
    contract_id bigint NOT NULL UNIQUE REFERENCES bounty_contracts(id),
    hunt_id bigint NOT NULL UNIQUE REFERENCES bounty_hunts(id),
    account_id bigint NOT NULL REFERENCES accounts(id),
    after_seq bigint NOT NULL CHECK (after_seq >= 0),
    victim_account_id bigint NOT NULL REFERENCES accounts(id),
    utc_day date NOT NULL,
    amount integer NOT NULL CHECK (amount = 4),
    ledger_tx bigint NOT NULL UNIQUE REFERENCES ledger_transactions(id),
    CHECK (account_id <> victim_account_id)
);
CREATE UNIQUE INDEX bounty_one_pair_per_utc_day ON bounty_payouts
    (LEAST(account_id, victim_account_id), GREATEST(account_id, victim_account_id), utc_day);
CREATE INDEX bounty_payout_replay ON bounty_payouts (account_id, after_seq, id);

DO $$
DECLARE ledger_table text;
BEGIN
    FOREACH ledger_table IN ARRAY ARRAY['bounty_assistance_events', 'bounty_extraction_warnings', 'bounty_contracts', 'bounty_hunt_actions', 'bounty_payouts'] LOOP
        EXECUTE format('CREATE TRIGGER %I_append_only BEFORE UPDATE OR DELETE ON %I FOR EACH ROW EXECUTE FUNCTION reject_protected_change()', ledger_table, ledger_table);
        EXECUTE format('CREATE TRIGGER %I_no_truncate BEFORE TRUNCATE ON %I FOR EACH STATEMENT EXECUTE FUNCTION reject_protected_change()', ledger_table, ledger_table);
    END LOOP;
END $$;
