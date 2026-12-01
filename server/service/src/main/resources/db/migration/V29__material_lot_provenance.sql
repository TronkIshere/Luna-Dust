CREATE INDEX settlements_account_day ON settlements (account_id, settled_at)
    WHERE ending IN ('partial_extraction', 'full_extraction');

CREATE TABLE material_lots (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    origin_account bigint NOT NULL REFERENCES accounts(id),
    item_id text NOT NULL,
    quantity bigint NOT NULL CHECK (quantity > 0),
    origin text NOT NULL CHECK (origin IN ('extraction', 'forge', 'salvage', 'legacy')),
    origin_ref text,
    deposit_id text,
    coop_run bigint REFERENCES coop_expeditions(id),
    created_at timestamptz NOT NULL,
    trade_at timestamptz NOT NULL,
    needs_proof boolean NOT NULL,
    market_allowed boolean NOT NULL,
    daily_allowed boolean NOT NULL,
    run_number bigint CHECK (run_number > 0),
    CHECK (NOT market_allowed OR needs_proof),
    CHECK (NOT daily_allowed OR market_allowed)
);
CREATE INDEX material_lots_extraction ON material_lots (origin_account, origin_ref) WHERE origin = 'extraction';
CREATE INDEX material_lots_day ON material_lots (created_at, item_id) WHERE origin = 'extraction';

CREATE TABLE material_lot_inputs (
    output_lot bigint NOT NULL REFERENCES material_lots(id),
    input_lot bigint NOT NULL REFERENCES material_lots(id),
    quantity bigint NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (output_lot, input_lot),
    CHECK (input_lot < output_lot)
);

CREATE TABLE material_lot_stock (
    account_id bigint NOT NULL REFERENCES accounts(id),
    lot_id bigint NOT NULL REFERENCES material_lots(id),
    quantity bigint NOT NULL CHECK (quantity >= 0),
    PRIMARY KEY (account_id, lot_id)
);

CREATE TABLE material_listing_lots (
    listing_id bigint NOT NULL REFERENCES sanctuary_market_listings(id),
    lot_id bigint NOT NULL REFERENCES material_lots(id),
    quantity bigint NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (listing_id, lot_id)
);
CREATE INDEX material_listing_lots_source ON material_listing_lots (lot_id, listing_id);

DO $$
DECLARE t text;
BEGIN
    FOREACH t IN ARRAY ARRAY['material_lots', 'material_lot_inputs', 'material_listing_lots'] LOOP
        EXECUTE format('CREATE TRIGGER immutable_rows BEFORE UPDATE OR DELETE ON %I '
            'FOR EACH ROW EXECUTE FUNCTION reject_protected_change()', t);
        EXECUTE format('CREATE TRIGGER no_truncate BEFORE TRUNCATE ON %I '
            'FOR EACH STATEMENT EXECUTE FUNCTION reject_protected_change()', t);
    END LOOP;
END $$;
