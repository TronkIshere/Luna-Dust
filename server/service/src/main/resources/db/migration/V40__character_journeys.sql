-- One observation per persistent recruit and committed expedition. Never restored into the roster.
CREATE TABLE character_journeys (
    account_id bigint NOT NULL,
    expedition_id text NOT NULL,
    member_id text NOT NULL,
    role text NOT NULL,
    level integer,
    route text NOT NULL,
    tier text NOT NULL,
    company jsonb NOT NULL DEFAULT '[]',
    fought_together jsonb NOT NULL DEFAULT '[]',
    victories integer NOT NULL DEFAULT 0,
    boss text NOT NULL DEFAULT '',
    rescues integer NOT NULL DEFAULT 0,
    recoveries integer NOT NULL DEFAULT 0,
    relief integer NOT NULL DEFAULT 0 CHECK (relief BETWEEN 0 AND 2),
    PRIMARY KEY(account_id, expedition_id, member_id),
    FOREIGN KEY(account_id, expedition_id) REFERENCES settlements(account_id, expedition_id)
);
CREATE INDEX character_history ON character_journeys(account_id,member_id);

-- Only recover known facts from pre-journal receipts. Never invent a boss, a rescue or a route.
INSERT INTO character_journeys(account_id,expedition_id,member_id,role,route,tier)
SELECT s.account_id,s.expedition_id,m.id,regexp_replace(m.id,'_[0-9]+$',''),'',''
FROM settlements s CROSS JOIN LATERAL (
    SELECT jsonb_array_elements_text(s.receipt->'survivors') AS id
    UNION
    SELECT d->>'member_id' FROM jsonb_array_elements(s.receipt->'deaths') AS d
) m WHERE m.id ~ '^(knight|rogue|barber_surgeon|dustreader|priestess)_[0-9]+$';

CREATE TABLE character_shares (
    account_id bigint NOT NULL REFERENCES accounts(id),
    member_id text NOT NULL,
    kind text NOT NULL CHECK (kind IN ('boss','rescue','escape','memorial')),
    PRIMARY KEY(account_id,member_id,kind)
);
