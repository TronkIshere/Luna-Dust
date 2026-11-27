CREATE TABLE coop_roster_choices (
    party_id bigint NOT NULL,
    account_id bigint NOT NULL,
    roster jsonb NOT NULL CHECK (jsonb_typeof(roster) = 'array' AND jsonb_array_length(roster) = 2),
    PRIMARY KEY (party_id, account_id),
    FOREIGN KEY (party_id, account_id) REFERENCES party_members (party_id, account_id)
);

CREATE TABLE coop_expeditions (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sanctuary_party_id bigint NOT NULL REFERENCES parties (id),
    content_version integer NOT NULL CHECK (content_version > 0),
    layout_seed integer NOT NULL,
    pinned_inputs jsonb NOT NULL CHECK (jsonb_typeof(pinned_inputs) = 'object'),
    revision bigint NOT NULL DEFAULT 0 CHECK (revision >= 0),
    phase text NOT NULL DEFAULT 'exploring' CHECK (phase IN ('exploring', 'settled')),
    created_at timestamptz NOT NULL DEFAULT clock_timestamp()
);

CREATE UNIQUE INDEX coop_expeditions_active_party ON coop_expeditions (sanctuary_party_id) WHERE phase = 'exploring';

CREATE TABLE coop_expedition_members (
    expedition_id bigint NOT NULL REFERENCES coop_expeditions (id),
    account_id bigint NOT NULL REFERENCES accounts (id),
    roster jsonb NOT NULL CHECK (jsonb_typeof(roster) = 'array' AND jsonb_array_length(roster) = 2),
    account_after_seq bigint NOT NULL CHECK (account_after_seq >= 0),
    account_effect_id bigint NOT NULL CHECK (account_effect_id >= 0),
    released_at timestamptz,
    PRIMARY KEY (expedition_id, account_id)
);

CREATE UNIQUE INDEX coop_member_one_active_run ON coop_expedition_members (account_id) WHERE released_at IS NULL;

CREATE TABLE coop_encounters (
    id bigint NOT NULL CHECK (id > 0),
    expedition_id bigint NOT NULL REFERENCES coop_expeditions (id),
    room_id text NOT NULL,
    triggering_account bigint NOT NULL,
    frozen_actors jsonb NOT NULL CHECK (jsonb_typeof(frozen_actors) = 'array' AND jsonb_array_length(frozen_actors) BETWEEN 1 AND 4),
    decision_id bigint CHECK (decision_id > 0),
    battle_sequence bigint CHECK (battle_sequence >= 0),
    deciding_actor text,
    controller_account bigint,
    deadline_at timestamptz,
    PRIMARY KEY (expedition_id, id),
    FOREIGN KEY (expedition_id, triggering_account) REFERENCES coop_expedition_members (expedition_id, account_id),
    FOREIGN KEY (expedition_id, controller_account) REFERENCES coop_expedition_members (expedition_id, account_id),
    CHECK (num_nonnulls(decision_id, battle_sequence, deciding_actor, controller_account, deadline_at) IN (0, 5))
);

CREATE INDEX coop_ready_deadlines ON coop_encounters (deadline_at, id) WHERE deadline_at IS NOT NULL;

CREATE TABLE coop_events (
    expedition_id bigint NOT NULL REFERENCES coop_expeditions (id),
    revision bigint NOT NULL CHECK (revision > 0),
    encounter_id bigint,
    decision_id bigint CHECK (decision_id > 0),
    source text NOT NULL CHECK (source IN ('exploration', 'manual', 'timeout', 'forced_rules')),
    event jsonb NOT NULL CHECK (jsonb_typeof(event) = 'object'),
    committed_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    PRIMARY KEY (expedition_id, revision),
    UNIQUE (expedition_id, encounter_id, decision_id),
    FOREIGN KEY (expedition_id, encounter_id) REFERENCES coop_encounters (expedition_id, id),
    CHECK ((decision_id IS NULL) = (source = 'exploration')),
    CHECK (decision_id IS NULL OR encounter_id IS NOT NULL)
);

CREATE TRIGGER coop_events_append_only BEFORE UPDATE OR DELETE ON coop_events FOR EACH ROW EXECUTE FUNCTION reject_protected_change();
CREATE TRIGGER coop_events_no_truncate BEFORE TRUNCATE ON coop_events FOR EACH STATEMENT EXECUTE FUNCTION reject_protected_change();

CREATE TABLE coop_company_settlements (
    -- Trade and co-op effects can share the same client sequence boundary. Give them one replay order.
    id bigint PRIMARY KEY DEFAULT nextval('sanctuary_trade_events_id_seq'),
    expedition_id bigint NOT NULL,
    encounter_id bigint,
    account_id bigint NOT NULL,
    after_seq bigint NOT NULL CHECK (after_seq >= 0),
    effect jsonb NOT NULL CHECK (jsonb_typeof(effect) = 'object'),
    UNIQUE NULLS NOT DISTINCT (expedition_id, encounter_id, account_id),
    FOREIGN KEY (expedition_id, encounter_id) REFERENCES coop_encounters (expedition_id, id),
    FOREIGN KEY (expedition_id, account_id) REFERENCES coop_expedition_members (expedition_id, account_id)
);

CREATE INDEX coop_settlements_replay ON coop_company_settlements (account_id, after_seq, id);
CREATE TRIGGER coop_settlements_append_only BEFORE UPDATE OR DELETE ON coop_company_settlements FOR EACH ROW EXECUTE FUNCTION reject_protected_change();
CREATE TRIGGER coop_settlements_no_truncate BEFORE TRUNCATE ON coop_company_settlements FOR EACH STATEMENT EXECUTE FUNCTION reject_protected_change();
