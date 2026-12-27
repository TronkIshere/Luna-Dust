-- #521. A region listed here has its events switched off while the service runs; the audit log keeps who and when.
CREATE TABLE world_event_stops (
    route text PRIMARY KEY,
    stopped_at timestamptz NOT NULL DEFAULT clock_timestamp()
);
