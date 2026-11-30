CREATE TABLE quest_board_posts (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    publisher_id bigint NOT NULL REFERENCES accounts(id),
    kind text NOT NULL CHECK (kind IN ('expedition', 'recruitment', 'event', 'bounty', 'notice')),
    audience text NOT NULL CHECK (audience IN ('public', 'party')),
    party_id bigint REFERENCES parties(id),
    subject_id text,
    content jsonb NOT NULL,
    terms jsonb NOT NULL DEFAULT '{}',
    pinned boolean NOT NULL DEFAULT false,
    urgent boolean NOT NULL DEFAULT false,
    status text NOT NULL DEFAULT 'open' CHECK (status IN ('open', 'closed', 'cancelled', 'withdrawn')),
    published_at timestamptz NOT NULL,
    expires_at timestamptz NOT NULL CHECK (expires_at > published_at),
    CHECK ((party_id IS NOT NULL) = (audience = 'party' OR kind = 'recruitment')),
    CHECK (kind NOT IN ('expedition', 'bounty', 'recruitment') OR subject_id IS NOT NULL)
);
CREATE UNIQUE INDEX quest_board_one_recruitment ON quest_board_posts(party_id)
    WHERE kind = 'recruitment' AND status = 'open';
CREATE INDEX quest_board_audience_read ON quest_board_posts(audience, party_id, kind, published_at)
    WHERE status = 'open';
