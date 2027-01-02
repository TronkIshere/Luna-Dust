-- The departure log already contains one row per participant per run.
ALTER TABLE world_cycles ADD COLUMN ready_since timestamptz,
    ADD COLUMN outbreak_scale double precision CHECK (outbreak_scale >= 1);
ALTER TABLE world_checkpoints ADD COLUMN effective_at timestamptz;
CREATE INDEX world_inputs_time ON world_inputs(cycle_id, recorded_at);
CREATE INDEX world_departures_time ON world_departures(departed_at, account_id);
CREATE TABLE world_director_clock (
    singleton boolean PRIMARY KEY DEFAULT true CHECK (singleton),
    through_at timestamptz NOT NULL
);
-- Older observation cycles had no opening policy. Preserve all their numerical settings.
UPDATE world_cycles SET settings=settings || '{"opening":{"minimum":8,"crowd":30,"presence":1.5,"from":10,"to":18,"zone":"Asia/Ho_Chi_Minh"}}'::jsonb
    WHERE closed_at IS NULL AND NOT (settings ? 'opening');
