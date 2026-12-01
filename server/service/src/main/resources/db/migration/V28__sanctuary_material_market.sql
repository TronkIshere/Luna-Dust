-- Existing values stay exact. The new LD market can settle in millionths on the same ledger.
ALTER TABLE ledger_accounts ALTER COLUMN balance TYPE numeric;
ALTER TABLE ledger_entries ALTER COLUMN amount TYPE numeric;
ALTER TABLE ledger_accounts ADD CONSTRAINT ledger_balance_precision
    CHECK (balance = trunc(balance, 6) AND balance BETWEEN -9223372036854775808 AND 9223372036854775807);
ALTER TABLE ledger_entries ADD CONSTRAINT ledger_amount_precision CHECK (amount = trunc(amount, 6));

CREATE TABLE sanctuary_market_listings (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    seller_account bigint NOT NULL REFERENCES accounts(id),
    item_id text NOT NULL,
    quantity integer NOT NULL CHECK (quantity BETWEEN 1 AND 99),
    price_minor bigint NOT NULL CHECK (price_minor BETWEEN 10000 AND 100000000000000 AND price_minor % 10000 = 0),
    posted_at timestamptz NOT NULL,
    expires_at timestamptz NOT NULL,
    status text NOT NULL DEFAULT 'open' CHECK (status IN ('open', 'sold', 'cancelled', 'expired')),
    closed_at timestamptz,
    buyer_account bigint REFERENCES accounts(id),
    ledger_tx bigint UNIQUE REFERENCES ledger_transactions(id),
    CHECK (expires_at - posted_at = interval '24 hours'),
    CHECK (buyer_account IS DISTINCT FROM seller_account),
    CHECK ((status = 'open') = (closed_at IS NULL)),
    CHECK ((status = 'sold') = (buyer_account IS NOT NULL)),
    CHECK ((status = 'sold') = (ledger_tx IS NOT NULL))
);
CREATE INDEX sanctuary_market_open ON sanctuary_market_listings (expires_at, id) WHERE status = 'open';
CREATE INDEX sanctuary_market_seller ON sanctuary_market_listings (seller_account, id DESC);
CREATE INDEX sanctuary_market_buyer ON sanctuary_market_listings (buyer_account, id DESC) WHERE buyer_account IS NOT NULL;

INSERT INTO ledger_accounts (code, kind)
VALUES ('system:materials-market-fees', 'system'), ('system:materials-market-burn', 'system')
ON CONFLICT (code) DO NOTHING;
