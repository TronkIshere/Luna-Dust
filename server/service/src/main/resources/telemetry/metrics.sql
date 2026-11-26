-- Core metrics of LIVE_OPERATIONS §6 (gameplay and economy) from telemetry_events (#112).
-- Each query starts with a "name" comment line and takes :since and :until (timestamptz, half-open window).
-- Run on staging with psql (replace the parameters) or through TelemetryTest, which executes every query here.
-- Rates are null when there is nothing to divide by.

-- name: active_players
SELECT count(DISTINCT account_id) AS value FROM telemetry_events
WHERE occurred_at >= :since AND occurred_at < :until;

-- name: expeditions
SELECT count(*) AS value FROM telemetry_events
WHERE event = 'expedition_started' AND occurred_at >= :since AND occurred_at < :until;

-- name: extraction_rate
SELECT round(avg(CASE WHEN data->>'ending' IN ('full_extraction', 'partial_extraction') THEN 1.0 ELSE 0 END), 4) AS value
FROM telemetry_events WHERE event = 'expedition_outcome' AND occurred_at >= :since AND occurred_at < :until;

-- name: wipe_rate
SELECT round(avg(CASE WHEN data->>'ending' = 'party_wipe' THEN 1.0 ELSE 0 END), 4) AS value
FROM telemetry_events WHERE event = 'expedition_outcome' AND occurred_at >= :since AND occurred_at < :until;

-- name: character_death_rate
-- Deaths per character that came home or died (survivors + deaths) in settled expeditions.
SELECT round(sum((data->>'deaths')::int)::numeric / nullif(sum((data->>'deaths')::int + (data->>'survivors')::int), 0), 4) AS value
FROM telemetry_events WHERE event = 'expedition_outcome' AND occurred_at >= :since AND occurred_at < :until;

-- name: expedition_length_seconds
-- Median wall-clock time from start to outcome of the expeditions settled in the window.
SELECT round(percentile_cont(0.5) WITHIN GROUP (ORDER BY extract(epoch FROM o.occurred_at - s.occurred_at))::numeric, 3) AS value
FROM telemetry_events o
JOIN telemetry_events s ON s.event = 'expedition_started' AND s.account_id = o.account_id AND s.session_id = o.session_id
WHERE o.event = 'expedition_outcome' AND o.occurred_at >= :since AND o.occurred_at < :until;

-- name: class_usage
-- Share of embarked characters per class, as "class=share" pairs.
SELECT string_agg(role || '=' || round(share, 4), ',' ORDER BY role) AS value FROM (
    SELECT role, count(*)::numeric / sum(count(*)) OVER () AS share
    FROM telemetry_events, jsonb_array_elements_text(data->'roles') AS role
    WHERE event = 'expedition_started' AND occurred_at >= :since AND occurred_at < :until
    GROUP BY role) usage;

-- name: break_frequency
-- Stress breaks per expedition started in the window.
SELECT round(count(*) FILTER (WHERE event = 'stress_break')::numeric
             / nullif(count(*) FILTER (WHERE event = 'expedition_started'), 0), 4) AS value
FROM telemetry_events WHERE occurred_at >= :since AND occurred_at < :until;

-- name: return_after_death_rate
-- Of the players who lost a character in the window, the share who embarked again afterwards (at any later time).
SELECT round(avg(CASE WHEN EXISTS (
        SELECT 1 FROM telemetry_events s WHERE s.event = 'expedition_started' AND s.account_id = d.account_id
        AND s.occurred_at > d.first_loss) THEN 1.0 ELSE 0 END), 4) AS value
FROM (SELECT account_id, min(occurred_at) AS first_loss FROM telemetry_events
      WHERE event = 'expedition_outcome' AND (data->>'deaths')::int > 0 AND occurred_at >= :since AND occurred_at < :until
      GROUP BY account_id) d;

-- name: dust_emitted
SELECT coalesce(sum((data->>'delta')::bigint) FILTER (WHERE (data->>'delta')::bigint > 0), 0)::bigint AS value
FROM telemetry_events WHERE event = 'dust_changed' AND occurred_at >= :since AND occurred_at < :until;

-- name: dust_burned
SELECT coalesce(-sum((data->>'delta')::bigint) FILTER (WHERE (data->>'delta')::bigint < 0), 0)::bigint AS value
FROM telemetry_events WHERE event = 'dust_changed' AND occurred_at >= :since AND occurred_at < :until;

-- name: net_supply_change
SELECT coalesce(sum((data->>'delta')::bigint), 0)::bigint AS value
FROM telemetry_events WHERE event = 'dust_changed' AND occurred_at >= :since AND occurred_at < :until;

-- name: median_balance
-- Median Luna Dust balance at :until of the players active in the window (all changes up to :until count).
SELECT percentile_cont(0.5) WITHIN GROUP (ORDER BY balance) AS value FROM (
    SELECT account_id, sum((data->>'delta')::bigint) AS balance FROM telemetry_events
    WHERE event = 'dust_changed' AND occurred_at < :until
      AND account_id IN (SELECT account_id FROM telemetry_events WHERE occurred_at >= :since AND occurred_at < :until)
    GROUP BY account_id) balances;

-- name: sink_mix
-- Burned Luna Dust per spending command, as "command=amount" pairs.
SELECT string_agg(source || '=' || burned, ',' ORDER BY source) AS value FROM (
    SELECT data->>'source' AS source, -sum((data->>'delta')::bigint) AS burned FROM telemetry_events
    WHERE event = 'dust_changed' AND (data->>'delta')::bigint < 0 AND occurred_at >= :since AND occurred_at < :until
    GROUP BY data->>'source') sinks;
