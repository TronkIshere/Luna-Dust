-- Server writs have no player publisher. An actual casualty can sponsor one anonymous request.
ALTER TABLE quest_board_posts ALTER COLUMN publisher_id DROP NOT NULL;
ALTER TABLE quest_board_posts ADD COLUMN issue_key text UNIQUE;
ALTER TABLE quest_board_posts ADD COLUMN rescue_origin bigint UNIQUE REFERENCES chronicle_entries(id);
ALTER TABLE quest_board_posts ADD CHECK (publisher_id IS NOT NULL OR
    (kind='expedition' AND audience='public' AND issue_key IS NOT NULL));
CREATE TABLE quest_contracts (
    account_id bigint NOT NULL REFERENCES accounts(id),
    expedition_id text NOT NULL,
    paper_id uuid NOT NULL REFERENCES quest_board_posts(id),
    route text NOT NULL,
    objective text NOT NULL CHECK (objective IN ('hunt','rescue')),
    amount integer NOT NULL CHECK (amount>0),
    tier text NOT NULL,
    departed_at timestamptz NOT NULL,
    paid integer CHECK (paid IN (0,amount)),
    PRIMARY KEY (account_id,expedition_id),
    UNIQUE (paper_id,account_id)
);
CREATE INDEX quest_active ON quest_contracts(account_id,departed_at DESC);
CREATE INDEX quest_pressure ON settlements(settled_at) WHERE dust_awarded>0;
