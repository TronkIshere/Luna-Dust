CREATE TABLE market_dust_bridge_control (
    id boolean PRIMARY KEY CHECK (id)
);
INSERT INTO market_dust_bridge_control (id) VALUES (true);

CREATE TABLE market_dust_bridge_accounts (
    account_id bigint PRIMARY KEY REFERENCES accounts(id)
);

CREATE TABLE market_dust_bridge_intents (
    id uuid PRIMARY KEY,
    account_id bigint NOT NULL REFERENCES accounts(id),
    wallet text NOT NULL,
    direction text NOT NULL CHECK (direction IN ('deposit', 'withdraw')),
    amount_minor bigint NOT NULL CHECK (amount_minor BETWEEN 10000 AND 100000000 AND amount_minor % 10000 = 0),
    state text NOT NULL CHECK (state IN ('quoted', 'credited', 'held', 'paid', 'refunded')),
    signature text UNIQUE,
    outbox_key text UNIQUE REFERENCES chain_outbox(intent_key),
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    CHECK ((direction = 'withdraw') = (outbox_key IS NOT NULL)),
    CHECK ((direction = 'deposit') = (state IN ('quoted', 'credited')))
);
CREATE INDEX market_dust_bridge_account ON market_dust_bridge_intents (account_id, created_at DESC);
CREATE INDEX market_dust_bridge_held ON market_dust_bridge_intents (outbox_key) WHERE state = 'held';
