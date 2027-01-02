package lunadust.server.worldstate;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Half-hour simulation time, independent of worker polling time. Disabled until 519.1 approval. */
@Service
@Transactional
public class WorldDirector {
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private final JdbcClient db;
    private final WorldCycles cycles;

    WorldDirector(JdbcClient db, WorldCycles cycles) {
        this.db = db;
        this.cycles = cycles;
    }

    @Scheduled(cron = "${luna.director.cron:-}")
    public void tick() {
        advance(db.sql("SELECT clock_timestamp()").query(OffsetDateTime.class).single());
    }

    // Bound the transaction if a server was offline. A subsequent poll continues at the saved cut.
    int advance(OffsetDateTime until) {
        db.sql("SELECT pg_advisory_xact_lock(124519)").query((r,n) -> true).single();
        db.sql("""
                INSERT INTO world_director_clock(through_at)
                VALUES (date_bin(interval '30 min', ?::timestamptz, timestamptz 'epoch') - interval '30 min')
                ON CONFLICT DO NOTHING
                """).param(until).update();
        var from = db.sql("SELECT through_at FROM world_director_clock FOR UPDATE").query(OffsetDateTime.class).single();
        int steps = 0;
        while (steps<48 && !from.plusMinutes(30).isAfter(until)) {
            var end = from.plusMinutes(30);
            step(from,end);
            from=end;
            steps++;
        }
        if (steps>0) db.sql("UPDATE world_director_clock SET through_at=?").param(from).update();
        return steps;
    }

    record Activity(double population, double visitors, double departures, boolean present) {}

    // Seven completed local dates. A returning player counts once per day for population,
    // but every departure contributes to the pressure divisor.
    Activity activity(String route, OffsetDateTime at, ZoneId zone, double presenceHours) {
        var day = at.atZoneSameInstant(zone).toLocalDate();
        return db.sql("""
                WITH days AS (
                    SELECT account_id, (departed_at AT TIME ZONE ?)::date AS day,
                           count(*) FILTER (WHERE route=?) AS visits
                    FROM world_departures WHERE departed_at>=? AND departed_at<?
                    GROUP BY 1,2
                )
                SELECT count(*)/7.0, count(*) FILTER (WHERE visits>0)/7.0, coalesce(sum(visits),0)/7.0,
                       EXISTS (SELECT 1 FROM world_departures WHERE route=? AND departed_at>=? AND departed_at<?)
                FROM days
                """).params(zone.getId(),route,day.minusDays(7).atStartOfDay(zone).toOffsetDateTime(),
                        day.atStartOfDay(zone).toOffsetDateTime(),route,at.minusSeconds(Math.round(3600*presenceHours)),at)
                .query((r,n) -> new Activity(r.getDouble(1),r.getDouble(2),r.getDouble(3),r.getBoolean(4))).single();
    }

    record Region(String route, WorldCycles.Cursor cursor, JsonNode config, OffsetDateTime ready,
                  OffsetDateTime outbreak, OffsetDateTime deadline, double frozen, String recovery,
                  OffsetDateTime recoveryUntil, OffsetDateTime lastStart) {}
    record Proposal(Region region, double pressure, double scale, double hours, boolean allowed,
                    OffsetDateTime queued) {}

    private Region lock(String route) {
        var cursor = cycles.current(route);
        return db.sql("""
                SELECT settings::text, ready_since, outbreak_at, deadline, coalesce(outbreak_scale,1),
                       recovery,recovery_until,
                       (SELECT max(outbreak_at) FROM world_cycles WHERE route=w.route) AS last_start
                FROM world_cycles w WHERE id=?
                """).param(cursor.id()).query((r,n) -> new Region(route,cursor,JSON.readTree(r.getString(1)),
                        r.getObject(2,OffsetDateTime.class),r.getObject(3,OffsetDateTime.class),
                        r.getObject(4,OffsetDateTime.class),r.getDouble(5),r.getString(6),
                        r.getObject(7,OffsetDateTime.class),r.getObject(8,OffsetDateTime.class))).single();
    }

    private void step(OffsetDateTime from, OffsetDateTime end) {
        List<Region> regions = WorldCycles.ROUTES.stream().sorted().map(this::lock).toList();
        var batch = regions.stream().map(r -> propose(r,from,end)).toList();
        // Only a continuous crossing counts. Break ties by least recently served, then stable route.
        var winner = batch.stream().filter(p -> p.allowed && p.queued!=null)
                .min(Comparator.comparing(Proposal::queued)
                        .thenComparing(p -> p.region.lastStart, Comparator.nullsFirst(Comparator.naturalOrder()))
                        .thenComparing(p -> p.region.route)).orElse(null);
        for (var p : batch) {
            var r = p.region;
            if (!cycles.apply(r.route,r.cursor.id(),r.cursor.revision(),p.pressure,end,p==winner,p.scale,p.hours))
                throw new IllegalStateException("World changed while locked");
        }
    }

    private Proposal propose(Region r, OffsetDateTime from, OffsetDateTime end) {
        var cfg = r.config;
        var gate = cfg.required("opening");
        var zone = ZoneId.of(gate.required("zone").asString());
        var stats = activity(r.route,end,zone,gate.required("presence").asDouble());
        double hour = end.atZoneSameInstant(zone).toLocalTime().toSecondOfDay()/3600.0;
        boolean allowed = !cycles.stopped(r.route) && stats.population>=gate.required("minimum").asInt()
                && (stats.population<gate.required("crowd").asInt() ? stats.present
                : hour>=gate.required("from").asDouble() && hour<=gate.required("to").asDouble());
        double scale = Math.max(1,stats.departures/cfg.required("popBase").asDouble());
        double hours = cfg.required(stats.visitors<cfg.required("lowDAU").asDouble() ? "lowHours":"maxHours").asDouble();
        var cut = r.deadline!=null && r.deadline.isBefore(end) ? r.deadline : end;
        double dt = Math.max(0,Duration.between(from,cut).toMillis()/3600000.0);
        double p = r.cursor.pressure();
        if (r.outbreak!=null) {
            double window = Duration.between(r.outbreak,r.deadline).toMillis()/3600000.0;
            p = Math.max(0,p-cfg.required("decay").asDouble()*dt/window);
        } else {
            double pace = r.recoveryUntil!=null && from.isBefore(r.recoveryUntil)
                    ? cfg.required(r.recovery+"Rate").asDouble() : 1;
            p = Math.min(100,p+cfg.required("growth").asDouble()*(1-p/140)*pace*dt);
        }
        // Half-open intervals. A late poll must not use later decay or turn-ins to win retroactively.
        var recent = from.minusSeconds(Math.round(3600*cfg.required("recentHours").asDouble()));
        int hunts = 0, rescues = 0, prior = 0;
        var events = db.sql("""
                SELECT kind, recorded_at FROM world_inputs
                WHERE cycle_id=? AND recorded_at>? AND recorded_at<? ORDER BY revision
                """).params(r.cursor.id(),recent,cut)
                .query((rs,i) -> java.util.Map.entry(rs.getString(1),rs.getObject(2,OffsetDateTime.class))).list();
        for (var event : events) {
            String kind = event.getKey();
            if (event.getValue().isBefore(from)) {
                if (kind.equals("hunt")) prior++;
            } else if (kind.equals("vein")) {
                p += cfg.required("ore").asDouble()*(1-p/100)/scale;
            } else if (kind.equals("rescue")) rescues++;
            else hunts++;
        }
        double s = r.outbreak==null ? scale : r.frozen;
        double delta = rescues*cfg.required("rescue").asDouble()/s;
        double weight = r.outbreak==null ? cfg.required("hunt").asDouble()/s
                : cfg.required("impact").asDouble()/Math.pow(s,cfg.required("exponent").asDouble());
        for (int i=0;i<hunts;i++) delta += weight/(1+cfg.required("repeat").asDouble()*(prior+i));
        p = Math.max(0,p-delta*p/80);
        OffsetDateTime queued = r.outbreak==null && p>=cfg.required("entry").asDouble()
                ? (r.ready==null ? end:r.ready) : null;
        return new Proposal(r,p,scale,hours,allowed,queued);
    }
}
