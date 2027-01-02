-- Read-only. Count each account's starts on each active local date, including unfinished runs.
WITH days AS (
    SELECT account_id, (departed_at AT TIME ZONE 'Asia/Ho_Chi_Minh')::date AS local_day, count(*) AS trips
    FROM world_departures
    WHERE departed_at < date_trunc('day', now(), 'Asia/Ho_Chi_Minh')
      AND departed_at >= date_trunc('day', now(), 'Asia/Ho_Chi_Minh') - interval '28 days'
    GROUP BY 1,2
)
SELECT count(*) AS active_account_days, round(avg(trips),2) AS trips_per_active_day,
       percentile_disc(0.5) WITHIN GROUP (ORDER BY trips) AS median_trips,
       percentile_disc(0.9) WITHIN GROUP (ORDER BY trips) AS p90_trips,
       count(*) FILTER (WHERE trips>=3) AS days_with_three_or_more
FROM days;

-- Wall time per participant including idle time, not an estimate of active play.
-- Keep withdrawals, wipes and runs still in progress separate from full completions.
WITH sample AS (
    SELECT d.route, CASE WHEN d.run_key LIKE 'solo:%' THEN 'solo' ELSE 'coop' END AS mode,
           coalesce(s.ending,'unsettled') AS ending,
           extract(epoch FROM s.settled_at-d.departed_at)/60 AS minutes
    FROM world_departures d LEFT JOIN settlements s USING(account_id, expedition_id)
    WHERE d.departed_at < date_trunc('day', now(), 'Asia/Ho_Chi_Minh')
      AND d.departed_at >= date_trunc('day', now(), 'Asia/Ho_Chi_Minh') - interval '28 days'
)
SELECT route, mode, ending, count(*) AS participants,
       percentile_cont(0.5) WITHIN GROUP (ORDER BY minutes) AS median_minutes,
       percentile_cont(0.9) WITHIN GROUP (ORDER BY minutes) AS p90_minutes
FROM sample GROUP BY 1,2,3 ORDER BY 1,2,3;
