-- Pack activation (#97, ADR-04 part 2): the server-held active version of each pack. Append-only: the active version
-- is the highest activated one, and every activation is kept as history.
CREATE TABLE pack_activations (
    pack         text        NOT NULL,
    version      int         NOT NULL CHECK (version > 0),
    activated_by bigint REFERENCES accounts (id),
    activated_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (pack, version)
);
CREATE TRIGGER pack_activations_append_only BEFORE UPDATE OR DELETE ON pack_activations FOR EACH ROW EXECUTE FUNCTION reject_protected_change();
CREATE TRIGGER pack_activations_no_truncate BEFORE TRUNCATE ON pack_activations FOR EACH STATEMENT EXECUTE FUNCTION reject_protected_change();
