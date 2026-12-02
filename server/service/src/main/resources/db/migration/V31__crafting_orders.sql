-- Guild-funded crafting orders (P13 #422, phase plan §6.2). Escrow lives in the ledger account system:crafting-order-escrow.
CREATE TABLE crafting_orders (
    id               bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    funder_account   bigint      NOT NULL REFERENCES accounts(id),
    item_id          text        NOT NULL,
    quantity         int         NOT NULL CHECK (quantity BETWEEN 1 AND 99),
    price_minor      bigint      NOT NULL CHECK (price_minor > 0),
    status           text        NOT NULL DEFAULT 'open' CHECK (status IN ('open', 'settled', 'cancelled', 'expired')),
    supplier_account bigint      REFERENCES accounts(id),
    claim_expires_at timestamptz,
    created_at       timestamptz NOT NULL DEFAULT clock_timestamp(),
    expires_at       timestamptz NOT NULL,
    closed_at        timestamptz,
    fund_tx          bigint      REFERENCES ledger_transactions(id),
    close_tx         bigint      REFERENCES ledger_transactions(id),
    delivered        jsonb,
    CHECK (supplier_account IS DISTINCT FROM funder_account),
    CHECK ((status = 'open') = (closed_at IS NULL)),
    CHECK (status <> 'settled' OR (supplier_account IS NOT NULL AND close_tx IS NOT NULL AND delivered IS NOT NULL))
);
CREATE INDEX crafting_orders_open ON crafting_orders (expires_at) WHERE status = 'open';
CREATE INDEX crafting_orders_funder ON crafting_orders (funder_account, id);
CREATE INDEX crafting_orders_supplier ON crafting_orders (supplier_account, id);
