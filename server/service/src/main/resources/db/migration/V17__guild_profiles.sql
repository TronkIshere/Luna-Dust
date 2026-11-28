CREATE TABLE guild_profiles (
    account_id bigint PRIMARY KEY REFERENCES accounts (id),
    display_name text NOT NULL CHECK (char_length(display_name) BETWEEN 3 AND 24),
    name_key text COLLATE "C" NOT NULL UNIQUE,
    emblem text NOT NULL CHECK (emblem IN ('royal', 'aeloria', 'church', 'adventurers', 'earthfolk',
        'ancients', 'fishfolk', 'blood_basin', 'mine_brothers')),
    last_rename timestamptz
);

CREATE TRIGGER guild_profiles_no_delete BEFORE DELETE ON guild_profiles FOR EACH ROW EXECUTE FUNCTION reject_protected_change();
CREATE TRIGGER guild_profiles_no_truncate BEFORE TRUNCATE ON guild_profiles FOR EACH STATEMENT EXECUTE FUNCTION reject_protected_change();
