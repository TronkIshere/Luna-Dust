-- #503 (D-71): sign-in is required to play, so every account gets a player profile and the browser save lives here.

-- The in-game name, the date of birth checked against the minimum age, and the accepted terms version.
CREATE TABLE player_profiles (
    account_id        bigint PRIMARY KEY REFERENCES accounts (id),
    display_name      text        NOT NULL CHECK (char_length(display_name) BETWEEN 3 AND 24),
    name_key          text COLLATE "C" NOT NULL UNIQUE,
    birth_date        date        NOT NULL,
    terms_version     text        NOT NULL,
    terms_accepted_at timestamptz NOT NULL DEFAULT now()
);

-- The single-player save (the browser `luna-local-save` record as text): current and previous slots, written
-- together with a compare-and-set revision so two devices cannot overwrite each other unseen.
CREATE TABLE player_saves (
    account_id    bigint PRIMARY KEY REFERENCES accounts (id),
    revision      bigint      NOT NULL CHECK (revision > 0),
    current_save  text,
    previous_save text,
    updated_at    timestamptz NOT NULL DEFAULT now()
);
