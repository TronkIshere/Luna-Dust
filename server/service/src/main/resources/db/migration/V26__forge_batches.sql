CREATE TABLE forge_batches (
    account_id bigint NOT NULL REFERENCES accounts(id),
    request_key text NOT NULL,
    recipe text NOT NULL,
    batches integer NOT NULL CHECK (batches BETWEEN 1 AND 10),
    receipt jsonb NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (account_id, request_key)
);

CREATE TRIGGER forge_batches_append_only BEFORE UPDATE OR DELETE ON forge_batches
    FOR EACH ROW EXECUTE FUNCTION reject_protected_change();
CREATE TRIGGER forge_batches_no_truncate BEFORE TRUNCATE ON forge_batches
    FOR EACH STATEMENT EXECUTE FUNCTION reject_protected_change();
