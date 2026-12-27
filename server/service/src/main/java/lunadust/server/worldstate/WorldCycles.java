package lunadust.server.worldstate;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** #519.2. Server-only observation journal. The clock is opt-in. Rewards stay in QuestContracts. */
@Service
@Transactional
public class WorldCycles {
    static final Set<String> ROUTES = Set.of("canto1:root_mother", "canto1:moonwatch_beast",
            "canto1:tide_eye_matriarch", "canto1:tidewarden");
    private final JdbcClient db;
    private final String settings;
    private final Set<String> effects;

    public WorldCycles(JdbcClient db, @Value("${luna.director.effects:}") Set<String> effects) throws IOException {
        if (!ROUTES.containsAll(effects)) throw new IllegalArgumentException("Unknown route in luna.director.effects");
        this.db = db;
        this.effects = Set.copyOf(effects);
        settings = new ClassPathResource("director/trial.json").getContentAsString(StandardCharsets.UTF_8);
    }

    record Cursor(long id, long revision, long processed, double pressure, int stage, boolean outbreak) {}

    // New cycles and input cursors are serialized by the current row. A racing rollover
    // can invalidate a READ COMMITTED lookup, in which case acquire the successor.
    Cursor current(String route) {
        if (!ROUTES.contains(route)) throw new IllegalArgumentException("Unknown route");
        while (true) {
            var row = db.sql("""
                    SELECT id, revision, processed, pressure, stage, outbreak_at IS NOT NULL
                    FROM world_cycles WHERE route=? AND closed_at IS NULL FOR UPDATE
                    """).param(route).query((r,n) -> new Cursor(r.getLong(1), r.getLong(2), r.getLong(3),
                            r.getDouble(4), r.getInt(5), r.getBoolean(6))).optional();
            if (row.isPresent()) return row.get();
            db.sql("INSERT INTO world_cycles(route,settings,pressure) VALUES (?,?::jsonb,20) ON CONFLICT DO NOTHING")
                    .params(route,settings).update();
        }
    }

    public record Outbreak(long cycle, String route, OffsetDateTime deadline) {
        public String key() { return "outbreak:" + cycle; }
    }

    /** The one running outbreak. A window past its deadline is over even if the clock has not closed it yet. */
    public java.util.Optional<Outbreak> outbreak() {
        return db.sql("""
                SELECT id,route,deadline FROM world_cycles
                WHERE closed_at IS NULL AND outbreak_at IS NOT NULL AND deadline > clock_timestamp()
                """).query((r,n) -> new Outbreak(r.getLong(1),r.getString(2),r.getObject(3,OffsetDateTime.class))).optional();
    }

    public void pin(String route, List<Long> accounts, String session, Long coopRun) {
        if (!ROUTES.contains(route)) return;
        var cursor = current(route);
        String key = coopRun == null ? "solo:" + accounts.getFirst() + ":" + session : "party:" + coopRun;
        var at = db.sql("SELECT clock_timestamp()").query(java.time.OffsetDateTime.class).single();
        for (long account : accounts) {
            db.sql("""
                    INSERT INTO world_departures(account_id,expedition_id,run_key,route,cycle_id,urgent,stage,revision,departed_at)
                    SELECT ?,?,?,route,id,outbreak_at IS NOT NULL AND ?<deadline,stage,revision,?
                    FROM world_cycles WHERE id=? ON CONFLICT DO NOTHING
                    """).params(account,session,key,at,at,cursor.id()).update();
        }
    }

    // Inspect the accepted authoritative projection, never a client-supplied amount.
    public void mined(long account, String session, Map<?,?> command, Map<?,?> response) {
        if (!(command.get("deposit_id") instanceof String id) || !id.startsWith("luna_dust_vein_")
                || !(response.get("view") instanceof Map<?,?> view)
                || !(view.get("expedition") instanceof Map<?,?> room)
                || !(room.get("dust_veins") instanceof List<?> veins)) return;
        for (Object v : veins) {
            if (v instanceof Map<?,?> row && id.equals(row.get("id"))
                    && row.get("strikes") instanceof Number strikes && strikes.intValue() == 8) {
                recordInput(account,session,"vein",id);
                return;
            }
        }
    }

    public void paidContract(long account, String session) {
        db.sql("""
                SELECT c.objective FROM quest_contracts c JOIN world_departures d
                    USING(account_id,expedition_id,route)
                WHERE account_id=? AND expedition_id=? AND c.paid>0
                """).params(account,session).query(String.class).optional()
                .ifPresent(kind -> recordInput(account,session,kind,"contract"));
    }

    /** During an outbreak every boss win with a full extraction counts, with or without a paper. It pays nothing here. */
    public void bossWin(long account, String session, String boss) {
        db.sql("""
                SELECT d.route FROM world_departures d JOIN world_cycles w ON w.id=d.cycle_id
                WHERE d.account_id=? AND d.expedition_id=? AND d.route=? AND w.closed_at IS NULL
                  AND w.outbreak_at IS NOT NULL AND w.deadline > clock_timestamp()
                """).params(account,session,boss).query(String.class).optional()
                // The paid hunt uses the same source, so one party's run counts once.
                .ifPresent(route -> recordInput(account,session,"hunt","contract"));
    }

    private static final int BONUS = 25;

    /**
     * #519.3: gold for a boss that fell while its region was in outbreak, once per account and outbreak. The kill time
     * decides, not the turn-in, so a party cannot hold a kill for a later outbreak or lose it by walking out slowly.
     */
    public int bonus(long account, String session, java.time.Instant bossAt) {
        if (bossAt == null) return 0;
        var at = bossAt.atOffset(java.time.ZoneOffset.UTC);
        return db.sql("""
                INSERT INTO world_bonuses(account_id,cycle_id,expedition_id,gold,boss_at)
                SELECT d.account_id,w.id,d.expedition_id,?,?
                FROM world_departures d JOIN world_cycles w ON w.route=d.route
                WHERE d.account_id=? AND d.expedition_id=? AND w.outbreak_at<=?
                  AND w.deadline>? AND (w.closed_at IS NULL OR w.closed_at>?)
                ON CONFLICT DO NOTHING
                """).params(BONUS,at,account,session,at,at,at).update() * BONUS;
    }

    /** Whether an outbreak changes the rules of runs on this route. luna.director.effects lists the routes; none by default. */
    boolean reacts(String route) { return effects.contains(route) && !stopped(route); }

    /**
     * #521: an admin switched this region's events off. Its runs go back to the base rules from their next command and no
     * outbreak starts there. A running outbreak keeps its window, so its hunt and bonus are still paid.
     */
    boolean stopped(String route) {
        return db.sql("SELECT EXISTS (SELECT 1 FROM world_event_stops WHERE route=?)").param(route).query(Boolean.class).single();
    }

    /** Whether an outbreak changes the rules of this run's next command. */
    public boolean stirs(long account, String session) {
        return !effects.isEmpty() && db.sql("""
                SELECT EXISTS (SELECT 1 FROM world_departures d JOIN world_cycles w ON w.route=d.route
                WHERE d.account_id=? AND d.expedition_id=? AND d.route=ANY(string_to_array(?,',')) AND w.closed_at IS NULL
                  AND w.outbreak_at IS NOT NULL AND w.deadline > clock_timestamp()
                  AND NOT EXISTS (SELECT 1 FROM world_event_stops s WHERE s.route=d.route))
                """).params(account,session,String.join(",",effects)).query(Boolean.class).single();
    }

    private void recordInput(long account, String session, String kind, String source) {
        var cycle = db.sql("""
                SELECT w.id FROM world_departures d JOIN world_cycles w ON d.cycle_id=w.id
                WHERE d.account_id=? AND d.expedition_id=? AND w.closed_at IS NULL FOR UPDATE OF w
                """).params(account,session).query(Long.class).optional();
        if (cycle.isEmpty()) return; // Pre-migration or settled after rollover. Personal rewards stand.
        int inserted = db.sql("""
                INSERT INTO world_inputs(cycle_id,revision,run_key,kind,source,urgent)
                SELECT w.id,w.revision+1,d.run_key,?,?,d.urgent
                FROM world_departures d JOIN world_cycles w ON d.cycle_id=w.id
                WHERE d.account_id=? AND d.expedition_id=? AND (w.deadline IS NULL OR clock_timestamp()<w.deadline)
                  AND (?<>'vein' OR (SELECT count(*) FROM world_inputs i
                    WHERE i.run_key=d.run_key AND i.kind='vein') < (w.settings->>'oreCap')::int)
                ON CONFLICT DO NOTHING
                """).params(kind,source,account,session,kind).update();
        if (inserted == 1) db.sql("UPDATE world_cycles SET revision=revision+1 WHERE id=?")
                .param(cycle.get()).update();
    }

    // Only the batch worker selects a winner, after comparing all four updated pressures.
    // A closed window is always evaluated at the deadline, even during catch-up.
    boolean apply(String route, long expectedId, long expectedRevision, double pressure,
                  OffsetDateTime at, boolean admit, double scale, double hours) {
        if (!Double.isFinite(pressure) || pressure < 0 || pressure > 100)
            throw new IllegalArgumentException("Invalid pressure");
        var cursor = current(route);
        if (cursor.id()!=expectedId || cursor.revision()!=expectedRevision) return false;
        var now = db.sql("SELECT least(?, deadline) FROM world_cycles WHERE id=?")
                .params(at,expectedId).query(OffsetDateTime.class).single();
        String cause = db.sql("""
                SELECT CASE
                  WHEN outbreak_at IS NOT NULL THEN CASE
                    WHEN ? <= (settings->>'exit')::float8
                      AND ? >= outbreak_at + (settings->>'minHours')::float8 * interval '1 hour'
                      AND EXISTS (SELECT 1 FROM world_inputs WHERE cycle_id=w.id AND kind='hunt'
                        AND recorded_at>=w.outbreak_at AND recorded_at<?)
                      THEN 'cleared'
                    WHEN ? >= deadline THEN 'expired' ELSE 'tick' END
                  WHEN ? AND ? >= (settings->>'entry')::float8
                    AND NOT EXISTS (SELECT 1 FROM world_cycles WHERE closed_at IS NULL AND outbreak_at IS NOT NULL)
                    AND NOT EXISTS (SELECT 1 FROM world_cycles WHERE closed_at >
                        ?::timestamptz - (w.settings->>'globalPause')::float8 * interval '1 hour')
                    THEN 'outbreak'
                  ELSE 'tick' END
                FROM world_cycles w WHERE id=?
                """).params(pressure,now,now,now,admit,pressure,now,expectedId).query(String.class).single();
        // Retain the old level inside each dead band. A closed cycle retains its final outbreak.
        db.sql("""
                UPDATE world_cycles w SET pressure=?,revision=revision+1,
                    processed=coalesce((SELECT min(i.revision)-1 FROM world_inputs i
                        WHERE i.cycle_id=w.id AND i.recorded_at>=?),revision+1),
                    ready_since=CASE WHEN outbreak_at IS NOT NULL OR ?='outbreak' OR ?<(settings->>'entry')::float8
                        THEN NULL ELSE coalesce(ready_since,?) END,
                    stage=CASE WHEN outbreak_at IS NOT NULL OR ?='outbreak' THEN 3
                        WHEN ? >= (settings->'stages'->>'wake')::int
                          OR (stage=2 AND ? > (settings->'stages'->>'settle')::int) THEN 2
                        WHEN ? >= (settings->'stages'->>'stir')::int
                          OR (stage>=1 AND ? > (settings->'stages'->>'calm')::int) THEN 1
                        ELSE 0 END WHERE id=?
                """).params(pressure,now,cause,pressure,now,cause,pressure,pressure,pressure,pressure,expectedId).update();
        db.sql("""
                INSERT INTO world_checkpoints(cycle_id,revision,pressure,stage,cause,effective_at)
                SELECT id,revision,pressure,stage,?,? FROM world_cycles WHERE id=?
                """).params(cause,now,expectedId).update();
        if ("outbreak".equals(cause)) {
            db.sql("""
                    UPDATE world_cycles SET outbreak_at=?,deadline=?::timestamptz + interval '1 hour' * ?,
                        outbreak_scale=? WHERE id=?
                    """).params(now,now,hours,scale,expectedId).update();
        } else if (!"tick".equals(cause)) {
            boolean win = "cleared".equals(cause);
            db.sql("UPDATE world_cycles SET result=?,closed_at=? WHERE id=?").params(cause,now,expectedId).update();
            db.sql("""
                    INSERT INTO world_cycles(route,settings,pressure,stage,recovery,recovery_until,opened_at)
                    SELECT route,?::jsonb,(settings->>?)::float8,?,?,
                        ?::timestamptz + (settings->>?)::float8 * interval '1 hour',?
                    FROM world_cycles WHERE id=?
                    """).params(settings,win ? "winReset" : "lossReset",win ? 0 : 1,win ? "grace" : "scar",
                            now,win ? "graceHours" : "scarHours",now,expectedId).update();
        }
        return true;
    }
}
