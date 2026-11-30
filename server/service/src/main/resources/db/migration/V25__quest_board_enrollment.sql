CREATE TABLE quest_event_enrollment (
    paper_id uuid NOT NULL REFERENCES quest_board_posts(id),
    account_id bigint NOT NULL REFERENCES accounts(id),
    state text NOT NULL CHECK (state IN ('confirmed', 'waitlisted', 'withdrawn')),
    entered_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    PRIMARY KEY (paper_id, account_id)
);
CREATE INDEX quest_event_waitlist ON quest_event_enrollment (paper_id, state, entered_at, account_id);

CREATE TABLE quest_party_applications (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    paper_id uuid NOT NULL REFERENCES quest_board_posts(id),
    party_id bigint NOT NULL REFERENCES parties(id),
    account_id bigint NOT NULL REFERENCES accounts(id),
    state text NOT NULL CHECK (state IN ('pending', 'held', 'confirmed', 'rejected', 'withdrawn', 'expired')),
    deadline_at timestamptz,
    CHECK ((state = 'held') = (deadline_at IS NOT NULL))
);
CREATE UNIQUE INDEX quest_party_application_active ON quest_party_applications (paper_id, account_id)
    WHERE state IN ('pending', 'held');
CREATE UNIQUE INDEX quest_party_one_hold ON quest_party_applications (party_id) WHERE state = 'held';
CREATE UNIQUE INDEX quest_player_one_hold ON quest_party_applications (account_id) WHERE state = 'held';
CREATE INDEX quest_party_application_view ON quest_party_applications (party_id, id);
CREATE INDEX quest_player_application_view ON quest_party_applications (account_id, id);
