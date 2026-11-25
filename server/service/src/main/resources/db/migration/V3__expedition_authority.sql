-- Expedition authority (#90): a per-account secret from which the RNG seed of every command is derived, so the
-- authority can be rebuilt by replaying the command log without storing or exposing seeds.
CREATE TABLE expedition_authority (
    account_id bigint PRIMARY KEY REFERENCES accounts (id),
    secret     bytea       NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now()
);
CREATE TRIGGER expedition_authority_append_only BEFORE UPDATE OR DELETE ON expedition_authority FOR EACH ROW EXECUTE FUNCTION reject_protected_change();
CREATE TRIGGER expedition_authority_no_truncate BEFORE TRUNCATE ON expedition_authority FOR EACH STATEMENT EXECUTE FUNCTION reject_protected_change();
