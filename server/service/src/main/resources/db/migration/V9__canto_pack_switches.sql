-- Canto pack activation (#104, ADR-04 part 2): a Canto pack is switched on at a version or off. Append-only: the
-- latest row per pack is its state (version NULL = off), and every switch is kept as history. The core pack stays in
-- pack_activations (V5): it is always on.
CREATE TABLE canto_pack_switches (
    id          bigserial   PRIMARY KEY,
    pack        text        NOT NULL CHECK (pack ~ '^[a-z][a-z0-9_]*$' AND pack <> 'core'),
    version     int         CHECK (version IS NULL OR version > 0),
    switched_by bigint REFERENCES accounts (id),
    switched_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX canto_pack_switches_latest ON canto_pack_switches (pack, id DESC);
CREATE TRIGGER canto_pack_switches_append_only BEFORE UPDATE OR DELETE ON canto_pack_switches FOR EACH ROW EXECUTE FUNCTION reject_protected_change();
CREATE TRIGGER canto_pack_switches_no_truncate BEFORE TRUNCATE ON canto_pack_switches FOR EACH STATEMENT EXECUTE FUNCTION reject_protected_change();
