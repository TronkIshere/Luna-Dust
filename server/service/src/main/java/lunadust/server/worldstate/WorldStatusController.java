package lunadust.server.worldstate;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** #519: what a signed-in player sees of the four regions. Read only. Pressure and thresholds stay on the server. */
@RestController
class WorldStatusController {
    private final JdbcClient db;
    private final boolean running;
    private final boolean effects;

    WorldStatusController(JdbcClient db, @Value("${luna.director.cron:-}") String cron,
                          @Value("${luna.director.effects:false}") boolean effects) {
        this.db = db;
        this.effects = effects;
        running = !"-".equals(cron);
    }

    @GetMapping("/sanctuary/world/v1")
    Map<String,Object> status() {
        // Without the clock the stages never move, so there is nothing true to show.
        return Map.of("active", running, "regions", running ? regions() : List.of());
    }

    /** The region of the caller's run in progress. Every party member reads the same cycle and revision. */
    @GetMapping("/sanctuary/world/v1/run")
    Map<String,Object> run(@AuthenticationPrincipal Jwt user) {
        return Map.of("active", running, "regions", running ? during(Long.parseLong(user.getSubject())) : List.of());
    }

    List<Map<String,Object>> during(long account) {
        String route = db.sql("""
                SELECT d.route FROM world_departures d WHERE d.account_id=? AND NOT EXISTS (
                    SELECT 1 FROM settlements s WHERE s.account_id=d.account_id AND s.expedition_id=d.expedition_id)
                ORDER BY d.departed_at DESC LIMIT 1
                """).param(account).query(String.class).optional().orElse("");
        // 08A: only the Ossuary Well reacts during a run until the pilot is accepted.
        return WorldCycles.PILOT.equals(route) ? regions().stream().filter(r -> route.equals(r.get("route"))).toList() : List.of();
    }

    List<Map<String,Object>> regions() {
        return db.sql("""
                SELECT w.route, w.id AS cycle, w.revision, w.stage, w.deadline,
                    CASE WHEN w.recovery_until > now() THEN w.recovery END AS recovery,
                    count(*) FILTER (WHERE i.kind='vein') AS veins,
                    count(*) FILTER (WHERE i.kind IN ('hunt','rescue')) AS victories
                FROM world_cycles w LEFT JOIN world_inputs i ON i.cycle_id=w.id
                    AND i.recorded_at > now() - interval '24 hours'
                WHERE w.closed_at IS NULL GROUP BY w.id ORDER BY w.route
                """).query((r,n) -> {
                    var row = new LinkedHashMap<String,Object>();
                    row.put("route", r.getString("route"));
                    row.put("cycle", r.getLong("cycle"));
                    row.put("revision", r.getLong("revision"));
                    row.put("stage", r.getInt("stage"));
                    var deadline = r.getObject("deadline", OffsetDateTime.class);
                    row.put("deadline", deadline == null ? null : deadline.toInstant().toString());
                    row.put("recovery", r.getString("recovery"));
                    // Whether the outbreak changes the rules of a run there, so the client can say so.
                    row.put("effects", effects && deadline != null && WorldCycles.PILOT.equals(row.get("route")));
                    row.put("veins", r.getInt("veins"));
                    row.put("victories", r.getInt("victories"));
                    return (Map<String,Object>) row;
                }).list();
    }
}
