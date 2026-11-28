ALTER TABLE chain_outbox ADD COLUMN signed_wire text, ADD COLUMN last_valid_height bigint;
ALTER TABLE chain_outbox DROP CONSTRAINT chain_outbox_kind_check;
ALTER TABLE chain_outbox ADD CHECK (kind IN ('mint','freeze','thaw','burn','transfer','weapon_mint','devnet_sol'));

ALTER TABLE item_lock_events DROP CONSTRAINT item_lock_events_action_check;
ALTER TABLE item_lock_events ADD CHECK (action IN ('lock','unlock','send','receive','equip'));

CREATE TABLE weapon_withdrawals (
    id uuid PRIMARY KEY, account_id bigint NOT NULL REFERENCES accounts,
    request_key text NOT NULL, item_id text NOT NULL, asset text NOT NULL UNIQUE,
    issuer text NOT NULL, expected_owner text NOT NULL, deposited_to bigint REFERENCES accounts,
    UNIQUE(account_id, request_key)
);
CREATE UNIQUE INDEX weapon_active_custody ON weapon_withdrawals(item_id) WHERE deposited_to IS NULL;

CREATE TABLE weapon_listings (
    id uuid PRIMARY KEY, withdrawal uuid NOT NULL REFERENCES weapon_withdrawals,
    seller text NOT NULL, price bigint NOT NULL CHECK (price BETWEEN 100 AND 1000000000),
    buyer text, signature text UNIQUE, cancelled boolean NOT NULL DEFAULT false,
    CHECK ((buyer IS NULL) = (signature IS NULL))
);
CREATE UNIQUE INDEX weapon_open_listing ON weapon_listings(withdrawal) WHERE buyer IS NULL AND NOT cancelled;
CREATE TABLE devnet_conversions (
    signature text PRIMARY KEY, account_id bigint NOT NULL REFERENCES accounts, wallet text NOT NULL,
    tld bigint NOT NULL CHECK (tld > 0), lamports bigint NOT NULL CHECK (lamports = tld * 100000)
);
