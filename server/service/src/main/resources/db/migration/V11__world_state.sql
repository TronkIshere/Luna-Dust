-- World state (#111, LIVE_OPERATIONS §7 Canto I foundation): the World Director modifier in force per region.
-- Append-only: the latest row of a region is in force, and every activation is kept as history. A null definition
-- returns the region to the pack's modifier file.
CREATE TABLE world_modifier_activations (
    id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    region       text        NOT NULL,
    definition   jsonb,
    activated_by bigint REFERENCES accounts (id),
    activated_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX world_modifier_activations_region ON world_modifier_activations (region, id DESC);
CREATE TRIGGER world_modifier_activations_append_only BEFORE UPDATE OR DELETE ON world_modifier_activations FOR EACH ROW EXECUTE FUNCTION reject_protected_change();
CREATE TRIGGER world_modifier_activations_no_truncate BEFORE TRUNCATE ON world_modifier_activations FOR EACH STATEMENT EXECUTE FUNCTION reject_protected_change();
