-- Existing two-member departures replay with their original rosters.
ALTER TABLE coop_roster_choices
    DROP CONSTRAINT coop_roster_choices_roster_check,
    ADD CHECK (jsonb_typeof(roster) = 'array' AND jsonb_array_length(roster) IN (2, 4)),
    ADD COLUMN preferred jsonb CHECK (jsonb_typeof(preferred) = 'array' AND jsonb_array_length(preferred) = 2);
ALTER TABLE coop_expedition_members
    DROP CONSTRAINT coop_expedition_members_roster_check,
    ADD CHECK (jsonb_typeof(roster) = 'array' AND jsonb_array_length(roster) IN (2, 4));
