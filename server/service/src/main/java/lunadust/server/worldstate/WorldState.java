package lunadust.server.worldstate;

import java.util.Map;
import java.util.Set;
import lunadust.content.ContentJson;
import lunadust.runtime.HostedAuthority;
import lunadust.server.audit.AuditLog;
import lunadust.server.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Server-held world state (#111, LIVE_OPERATIONS §7): the World Director modifier in force per region. An Embark pins
 * the region's modifier (ADR-12), so an activation affects only expeditions embarked afterwards.
 */
@Service
public class WorldState {

    // shortcut: the only playable region is the Ruins slice; add regions here as Canto I regions become playable (#114).
    public static final Set<String> REGIONS = Set.of("ruins");

    private final JdbcClient jdbc;
    private final TransactionTemplate tx;
    private final AuditLog audit;

    WorldState(JdbcClient jdbc, TransactionTemplate tx, AuditLog audit) {
        this.jdbc = jdbc;
        this.tx = tx;
        this.audit = audit;
    }

    /** The world-modifier-v1 definition activated for {@code region}, or null for the pack's modifier file. */
    public Map<?, ?> activeModifier(String region) {
        return (Map<?, ?>) ContentJson.read(jdbc.sql("""
                SELECT coalesce((SELECT definition::text FROM world_modifier_activations WHERE region = ? ORDER BY id DESC LIMIT 1), 'null')""")
                .param(region).query(String.class).single());
    }

    /**
     * Puts {@code definition} (null clears) in force for {@code region}, audited in the same transaction. The value must
     * pass ADR-12 (format, fields, 1–100); a changed value needs a new revision of its ID.
     */
    public void activate(String region, Object definition, long actor) {
        if (!REGIONS.contains(region)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "region_not_found", "This region has no world state.");
        }
        String snapshot = null;
        if (definition != null) {
            try {
                snapshot = ContentJson.write(HostedAuthority.worldModifier(definition));
            } catch (IllegalArgumentException e) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_modifier",
                        "The modifier must be world-modifier-v1 with light_decay_per_move from 1 to 100 and no other fields.");
            }
        }
        String json = snapshot;
        tx.executeWithoutResult(status -> {
            // Serialize the rare admin writes so the revision check sees the previous committed activation.
            jdbc.sql("LOCK TABLE world_modifier_activations IN SHARE ROW EXCLUSIVE MODE").update();
            if (json != null && jdbc.sql("""
                    SELECT count(*) FROM world_modifier_activations WHERE definition->>'id' = ?::jsonb->>'id'
                    AND definition->'revision' = ?::jsonb->'revision' AND definition <> ?::jsonb""")
                    .params(json, json, json).query(Long.class).single() > 0) {
                throw new ApiException(HttpStatus.CONFLICT, "modifier_revision_conflict",
                        "This modifier revision was activated with another value. Use a new revision.");
            }
            jdbc.sql("INSERT INTO world_modifier_activations (region, definition, activated_by) VALUES (?, ?::jsonb, ?)")
                    .params(region, json, actor).update();
            audit.record(actor, "world.modifier_activated", "region:" + region, "{\"modifier\":" + (json == null ? "null" : json) + "}");
        });
    }

    /** #521: switches one dungeon's outbreaks off or on without a restart, audited in the same transaction. */
    public void stopEvents(String route, boolean stopped, long actor) {
        if (!WorldCycles.ROUTES.contains(route)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "region_not_found", "This region has no events.");
        }
        tx.executeWithoutResult(status -> {
            jdbc.sql(stopped ? "INSERT INTO world_event_stops (route) VALUES (?) ON CONFLICT DO NOTHING"
                    : "DELETE FROM world_event_stops WHERE route = ?").param(route).update();
            audit.record(actor, stopped ? "world.events_stopped" : "world.events_resumed", "route:" + route);
        });
    }

    /** Every region's modifier in force (null = the pack's file), and the dungeons whose events are off. */
    public Map<String, Object> view() {
        var regions = new java.util.TreeMap<String, Object>();
        REGIONS.forEach(region -> regions.put(region, java.util.Collections.singletonMap("modifier", activeModifier(region))));
        return Map.of("regions", regions, "stopped_events",
                jdbc.sql("SELECT route FROM world_event_stops ORDER BY route").query(String.class).list());
    }
}
