CREATE TABLE gold_expedition_awards (
    account_id bigint NOT NULL,
    expedition_id text NOT NULL,
    amount bigint NOT NULL CHECK (amount > 0),
    ledger_tx bigint NOT NULL REFERENCES ledger_transactions (id),
    PRIMARY KEY (account_id, expedition_id),
    FOREIGN KEY (account_id, expedition_id) REFERENCES settlements (account_id, expedition_id)
);
CREATE TRIGGER gold_expedition_awards_append_only BEFORE UPDATE OR DELETE ON gold_expedition_awards
    FOR EACH ROW EXECUTE FUNCTION reject_protected_change();
CREATE TRIGGER gold_expedition_awards_no_truncate BEFORE TRUNCATE ON gold_expedition_awards
    FOR EACH STATEMENT EXECUTE FUNCTION reject_protected_change();
