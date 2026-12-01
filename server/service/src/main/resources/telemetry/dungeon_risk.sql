-- Parameters :since and :until are timestamps for a half-open settlement window.
-- Co-op is counted once, after both accounts finish. One survivor can secure full extraction for the expedition.
WITH solo_run AS (
    SELECT start.data->>'scenario' AS dungeon, start.data->>'tier' AS tier,
           'solo' AS mode, settled.settled_at AS ended_at,
           jsonb_array_length(settled.receipt->'deaths') > 0 AS had_death,
           settled.ending = 'full_extraction' AS full_clear,
           settled.ending = 'partial_extraction' AS early_exit
    FROM settlements settled
    JOIN telemetry_events start ON start.account_id = settled.account_id
        AND start.session_id = settled.expedition_id AND start.event = 'expedition_started'
    WHERE start.data->>'scenario' IS NOT NULL
), coop_run AS (
    SELECT run.pinned_inputs->>'scenario' AS dungeon, run.pinned_inputs->>'difficulty' AS tier,
           'coop' AS mode, max(settled.settled_at) AS ended_at,
           bool_or(jsonb_array_length(settled.receipt->'deaths') > 0) AS had_death,
           bool_or(settled.ending = 'full_extraction') AS full_clear,
           bool_or(settled.ending = 'partial_extraction') AND NOT bool_or(settled.ending = 'full_extraction') AS early_exit
    FROM coop_expeditions run
    JOIN settlements settled ON settled.expedition_id = run.pinned_inputs->>'session_id'
    WHERE run.phase = 'settled'
    GROUP BY run.id
)
SELECT dungeon, tier, mode, count(*) AS runs,
       count(*) FILTER (WHERE had_death) AS casualty_runs,
       count(*) FILTER (WHERE full_clear) AS full_clears,
       count(*) FILTER (WHERE early_exit) AS early_exits,
       count(*) FILTER (WHERE NOT (full_clear OR early_exit)) AS failed_runs,
       round(100.0 * avg(had_death::int), 1) AS casualty_percent,
       round(100.0 * avg(full_clear::int), 1) AS full_clear_percent
FROM (SELECT * FROM solo_run UNION ALL SELECT * FROM coop_run) runs
WHERE ended_at >= :since AND ended_at < :until
  AND dungeon IN ('canto1:root_mother', 'canto1:moonwatch_beast', 'canto1:tide_eye_matriarch', 'canto1:tidewarden')
GROUP BY dungeon, tier, mode
ORDER BY dungeon, mode, CASE tier WHEN 'easy' THEN 1 WHEN 'medium' THEN 2 WHEN 'hard' THEN 3 ELSE 4 END;
