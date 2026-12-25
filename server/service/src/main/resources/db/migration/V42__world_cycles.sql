-- #519.2. An open cycle starts with recovery and ends with exactly one outbreak result.
CREATE TABLE world_cycles (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    route text NOT NULL,
    settings jsonb NOT NULL,
    stage smallint NOT NULL DEFAULT 0 CHECK (stage BETWEEN 0 AND 3),
    opened_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    pressure double precision NOT NULL CHECK (pressure BETWEEN 0 AND 100),
    revision bigint NOT NULL DEFAULT 0,
    processed bigint NOT NULL DEFAULT 0 CHECK (processed BETWEEN 0 AND revision),
    recovery text CHECK (recovery IN ('grace','scar')),
    recovery_until timestamptz,
    outbreak_at timestamptz,
    deadline timestamptz,
    closed_at timestamptz,
    result text CHECK (result IN ('cleared','expired')),
    CHECK ((recovery IS NULL) = (recovery_until IS NULL)),
    CHECK ((outbreak_at IS NULL) = (deadline IS NULL)),
    CHECK ((closed_at IS NULL) = (result IS NULL)),
    CHECK (closed_at IS NULL OR outbreak_at IS NOT NULL),
    UNIQUE(id,route)
);
CREATE UNIQUE INDEX one_current_cycle ON world_cycles(route) WHERE closed_at IS NULL;
CREATE UNIQUE INDEX one_world_outbreak ON world_cycles((1)) WHERE closed_at IS NULL AND outbreak_at IS NOT NULL;
CREATE INDEX last_outbreak_end ON world_cycles(closed_at DESC) WHERE closed_at IS NOT NULL;

CREATE TABLE world_departures (
    account_id bigint NOT NULL REFERENCES accounts(id),
    expedition_id text NOT NULL,
    run_key text NOT NULL,
    route text NOT NULL,
    cycle_id bigint NOT NULL,
    urgent boolean NOT NULL,
    stage smallint NOT NULL,
    revision bigint NOT NULL,
    departed_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    PRIMARY KEY (account_id, expedition_id),
    FOREIGN KEY(cycle_id,route) REFERENCES world_cycles(id,route)
);
CREATE INDEX world_activity ON world_departures(route,departed_at,account_id);

-- Serialized per cycle. No global identity cursor that could skip an uncommitted input.
CREATE TABLE world_inputs (
    cycle_id bigint NOT NULL REFERENCES world_cycles(id),
    revision bigint NOT NULL,
    run_key text NOT NULL,
    kind text NOT NULL CHECK (kind IN ('vein','hunt','rescue')),
    source text NOT NULL,
    urgent boolean NOT NULL,
    recorded_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    PRIMARY KEY(cycle_id,revision),
    UNIQUE(run_key,kind,source)
);
CREATE TABLE world_checkpoints (
    cycle_id bigint NOT NULL REFERENCES world_cycles(id),
    revision bigint NOT NULL,
    pressure double precision NOT NULL,
    stage smallint NOT NULL,
    cause text NOT NULL CHECK (cause IN ('tick','outbreak','cleared','expired')),
    recorded_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    PRIMARY KEY(cycle_id,revision)
);
