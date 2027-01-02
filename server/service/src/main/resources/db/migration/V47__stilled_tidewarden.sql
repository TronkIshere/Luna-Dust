-- #519. The Tidewarden can be stilled instead of killed, with the same reward. The records keep which it was.
ALTER TABLE canto_journal ADD COLUMN stilled boolean NOT NULL DEFAULT false CHECK (boss_defeated OR NOT stilled);
ALTER TABLE character_journeys ADD COLUMN stilled boolean NOT NULL DEFAULT false CHECK (boss <> '' OR NOT stilled);
