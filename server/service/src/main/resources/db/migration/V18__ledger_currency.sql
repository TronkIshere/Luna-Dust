ALTER TABLE ledger_accounts
    ADD COLUMN currency text NOT NULL DEFAULT 'luna_dust'
    CHECK (currency IN ('luna_dust', 'gold'));
