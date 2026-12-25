ALTER TABLE parties ADD COLUMN departure_plan jsonb;

CREATE TABLE sanctuary_messages (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sender bigint NOT NULL REFERENCES accounts(id),
    channel text NOT NULL CHECK (channel IN ('area','world','party')),
    party_id bigint REFERENCES parties(id),
    danger boolean NOT NULL,
    body text NOT NULL CHECK (char_length(body) BETWEEN 1 AND 240),
    sent_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    CHECK ((channel = 'party') = (party_id IS NOT NULL)),
    CHECK (NOT danger OR channel = 'party')
);
CREATE INDEX sanctuary_chat_feed ON sanctuary_messages(channel, party_id, id DESC);
CREATE INDEX sanctuary_chat_rate ON sanctuary_messages(sender, sent_at);
CREATE TABLE sanctuary_chat_blocks (
    viewer bigint NOT NULL REFERENCES accounts(id),
    sender bigint NOT NULL REFERENCES accounts(id),
    PRIMARY KEY (viewer, sender),
    CHECK (viewer <> sender)
);
CREATE TABLE sanctuary_chat_reports (
    viewer bigint NOT NULL REFERENCES accounts(id),
    message_id bigint NOT NULL REFERENCES sanctuary_messages(id),
    reported_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    PRIMARY KEY (viewer, message_id)
);
