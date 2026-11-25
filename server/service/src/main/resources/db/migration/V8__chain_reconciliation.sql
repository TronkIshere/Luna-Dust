-- Chain reconciliation reports (#140): every comparison of game records with chain state is kept (append-only).
CREATE TABLE chain_reconciliations (
    id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    at         timestamptz NOT NULL DEFAULT now(),
    mismatches int         NOT NULL CHECK (mismatches >= 0),
    report     jsonb       NOT NULL
);
CREATE TRIGGER chain_reconciliations_append_only BEFORE UPDATE OR DELETE ON chain_reconciliations FOR EACH ROW EXECUTE FUNCTION reject_protected_change();
CREATE TRIGGER chain_reconciliations_no_truncate BEFORE TRUNCATE ON chain_reconciliations FOR EACH STATEMENT EXECUTE FUNCTION reject_protected_change();
