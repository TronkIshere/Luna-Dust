-- P14 MIG-01 (#447): legacy P9 weapon assets become canonical records via register_legacy; migration runs are kept.
ALTER TABLE chain_outbox DROP CONSTRAINT chain_outbox_kind_check;
ALTER TABLE chain_outbox ADD CONSTRAINT chain_outbox_kind_check
    CHECK (kind IN ('mint','freeze','thaw','burn','transfer','weapon_mint','devnet_sol','asset_export','asset_release','asset_register_legacy'));
ALTER TABLE chain_assets ADD COLUMN legacy boolean NOT NULL DEFAULT false;
ALTER TABLE asset_operations DROP CONSTRAINT asset_operations_kind_check;
ALTER TABLE asset_operations ADD CONSTRAINT asset_operations_kind_check CHECK (kind IN ('export','release','return','import'));

CREATE TABLE migration_runs (
    id         bigserial PRIMARY KEY,
    mode       text NOT NULL CHECK (mode IN ('dry_run','cutover','reconcile')),
    outcome    text NOT NULL CHECK (outcome IN ('ok','aborted')),
    report     jsonb NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now()
);
