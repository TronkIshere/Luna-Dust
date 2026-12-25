package lunadust.server.worldstate;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** #519: what a signed-in player sees of the four regions. Read only. Pressure and thresholds stay on the server. */
@RestController
class WorldStatusController {
    private final JdbcClient db;
    private final boolean running;

    WorldStatusController(JdbcClient db, @Value("${luna.director.cron:-}") String cron) {
        this.db = db;
        running = !"-".equals(cron);
    }

    @GetMapping("/sanctuary/world/v1")
    Map<String,Object> status() {
        // Without the clock the stages never move, so there is nothing true to show.
        return Map.of("active", running, "regions", running ? regions() : List.of());
    }

    List<Map<String,Object>> regions() {
        return db.sql("""
                SELECT w.route, w.id::text || '.' || w.revision AS revision, w.stage, w.deadline,
                    CASE WHEN w.recovery_until > now() THEN w.recovery END AS recovery,
                    count(*) FILTER (WHERE i.kind='vein') AS veins,
                    count(*) FILTER (WHERE i.kind IN ('hunt','rescue')) AS victories
                FROM world_cycles w LEFT JOIN world_inputs i ON i.cycle_id=w.id
                    AND i.recorded_at > now() - interval '24 hours'
                WHERE w.closed_at IS NULL GROUP BY w.id ORDER BY w.route
                """).query((r,n) -> {
                    var row = new LinkedHashMap<String,Object>();
                    row.put("route", r.getString("route"));
                    row.put("revision", r.getString("revision"));
                    row.put("stage", r.getInt("stage"));
                    var deadline = r.getObject("deadline", OffsetDateTime.class);
                    row.put("deadline", deadline == null ? null : deadline.toInstant().toString());
                    row.put("recovery", r.getString("recovery"));
                    row.put("veins", r.getInt("veins"));
                    row.put("victories", r.getInt("victories"));
                    return (Map<String,Object>) row;
                }).list();
    }
}
