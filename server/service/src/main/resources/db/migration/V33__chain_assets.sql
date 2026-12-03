-- P14 ADAPTER-01 (#446): canonical Core custody of game items (ADR-13). Operations are persisted before any custody or
-- gameplay change; receipts are keyed by (signature, event index) and applied once; the cursor makes indexing restartable.
ALTER TABLE chain_outbox DROP CONSTRAINT chain_outbox_kind_check;
ALTER TABLE chain_outbox ADD CONSTRAINT chain_outbox_kind_check
    CHECK (kind IN ('mint','freeze','thaw','burn','transfer','weapon_mint','devnet_sol','asset_export','asset_release'));

CREATE TABLE chain_assets (
    item_id    text PRIMARY KEY,
    item_key   text NOT NULL UNIQUE,          -- hex sha256("luna:item:" + item_id)
    asset      text NOT NULL UNIQUE,          -- canonical PDA ["asset", item_key]
    locked_by  bigint NOT NULL REFERENCES accounts,
    lock_id    text,                          -- the open export operation holding the game lock
    state      text NOT NULL CHECK (state IN ('exporting','at_wallet','in_game','quarantine')),
    holder     text,
    updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE asset_operations (
    id              uuid PRIMARY KEY,
    account_id      bigint NOT NULL REFERENCES accounts,
    request_key     text NOT NULL,
    kind            text NOT NULL CHECK (kind IN ('export','release','return')),
    item_id         text NOT NULL REFERENCES chain_assets,
    wallet          text NOT NULL,
    dest_commitment text,
    status          text NOT NULL DEFAULT 'pending' CHECK (status IN ('pending','applied','quarantine','abandoned')),
    signature       text,
    detail          text,
    created_at      timestamptz NOT NULL DEFAULT now(),
    updated_at      timestamptz NOT NULL DEFAULT now(),
    UNIQUE (account_id, request_key)
);
CREATE INDEX asset_operations_item ON asset_operations (item_id, status);

CREATE TABLE chain_receipts (
    signature   text   NOT NULL,
    event_index int    NOT NULL,
    slot        bigint NOT NULL,
    name        text   NOT NULL,
    op_id       uuid,
    payload     jsonb  NOT NULL,
    outcome     text CHECK (outcome IN ('applied','recorded','quarantine')),
    applied_at  timestamptz,
    PRIMARY KEY (signature, event_index)
);
CREATE INDEX chain_receipts_unapplied ON chain_receipts (slot, signature, event_index) WHERE applied_at IS NULL;
CREATE TRIGGER chain_receipts_no_delete BEFORE DELETE ON chain_receipts FOR EACH ROW EXECUTE FUNCTION reject_protected_change();

CREATE TABLE chain_cursors (
    name       text PRIMARY KEY,
    signature  text NOT NULL,
    slot       bigint NOT NULL,
    updated_at timestamptz NOT NULL DEFAULT now()
);
