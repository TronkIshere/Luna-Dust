package lunadust.server.telemetry;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import lunadust.content.ContentJson;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

/**
 * Basic telemetry (#112, LIVE_OPERATIONS §6). Events are derived on the server from the authoritative request and reply
 * of an accepted command and written in that command's transaction: a rolled-back command records nothing and a
 * replayed seq (stored reply) records nothing again. The client sends no telemetry. Rows carry the pseudonymous account
 * id and game ids only. The metric queries are in {@code telemetry/metrics.sql}.
 */
@Service
public class Telemetry {

    /** The allow-list, mirrored by the table's CHECK. Names follow the playtest log and the v2 wire events. */
    public static final Set<String> EVENTS = Set.of("expedition_started", "expedition_outcome", "stress_break", "dust_changed");
    public static final int MAX_DATA_BYTES = 2048;

    private final JdbcClient jdbc;

    public Telemetry(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Records one event. An unknown event or oversized data is a programming error: it throws
     * {@link IllegalArgumentException}, which fails the command's transaction (a 500 {@code internal_error}), never a
     * silent drop.
     */
    public void record(long account, String event, String session, Map<String, ?> data) {
        if (!EVENTS.contains(event)) {
            throw new IllegalArgumentException("unknown telemetry event: " + event);
        }
        String json = ContentJson.write(data);
        if (json.getBytes(StandardCharsets.UTF_8).length > MAX_DATA_BYTES) {
            throw new IllegalArgumentException("telemetry data over " + MAX_DATA_BYTES + " bytes: " + event);
        }
        jdbc.sql("INSERT INTO telemetry_events (event, account_id, session_id, data) VALUES (?, ?, ?, ?::jsonb)")
                .params(event, account, Objects.requireNonNull(session), json).update();
    }

    /**
     * Derives the events of one command. {@code dustDelta} is the Sanctuary balance change the ledger mirrored for this
     * command; {@code roles} gives the classes that embarked on a session.
     */
    public void observe(long account, int packVersion, Map<?, ?> request, Map<?, ?> reply, long dustDelta,
                        Function<String, List<String>> roles) {
        if (!"command_result".equals(reply.get("type"))) {
            return;  // rejections and errors change nothing
        }
        String session = Objects.toString(reply.get("session_id"));
        Map<?, ?> command = (Map<?, ?>) request.get("command");
        String kind = Objects.toString(command.get("type"));
        if ("start_run".equals(kind)) {
            record(account, "expedition_started", session, Map.of("pack_version", packVersion,
                    "tier", Objects.toString(command.get("tier"), "easy"), "scenario", command.get("scenario_id"),
                    "roles", roles.apply(session)));
        }
        if (reply.get("events") instanceof List<?> events) {
            for (Object item : events) {
                Map<?, ?> event = (Map<?, ?>) item;
                if ("stress_break".equals(event.get("type"))) {
                    record(account, "stress_break", session, Map.of("source", event.get("source"),
                            "result", event.containsKey("affliction") ? event.get("affliction") : event.get("clarity")));
                }
            }
        }
        if (reply.get("view") instanceof Map<?, ?> view && view.get("settlement") instanceof Map<?, ?> receipt) {
            long award = ((Number) receipt.get("dust_awarded")).longValue();
            List<?> deaths = (List<?>) receipt.get("deaths");
            record(account, "expedition_outcome", session, Map.of("ending", receipt.get("ending"), "dust_awarded", award,
                    "deaths", deaths.size(), "survivors", ((List<?>) receipt.get("survivors")).size(),
                    "burns", ((List<?>) receipt.get("burns")).size(),
                    "causes", deaths.stream().map(death -> ((Map<?, ?>) death).get("cause")).toList()));
            if (award > 0) {
                record(account, "dust_changed", session, Map.of("delta", award, "source", "settlement"));
            }
        }
        if (dustDelta != 0) {
            record(account, "dust_changed", session, Map.of("delta", dustDelta, "source", kind));
        }
    }
}
