package lunadust.server.telemetry;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lunadust.content.ContentJson;
import lunadust.server.ApiClient;
import lunadust.server.TestDatabase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

/** #112: server-side telemetry events, their validation, and every metric query of telemetry/metrics.sql. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestDatabase.class)
class TelemetryTest {

    @Value("${local.server.port}") int port;
    @Autowired Telemetry telemetry;
    @Autowired JdbcClient jdbc;
    @Autowired TransactionTemplate tx;

    private static final Map<String, Object> VERSIONS = Map.of("contract", "v2", "rules", "p3", "content", "p3");

    private static String command(String id, String session, int revision, Map<String, Object> command) {
        return ContentJson.write(Map.of("type", "command_request", "request_id", id, "session_id", session, "versions", VERSIONS,
                "expected_revision", revision, "idempotency_key", id, "command", command));
    }

    private List<String> rows(long account) {
        return jdbc.sql("SELECT event || ' ' || data::text FROM telemetry_events WHERE account_id = ? ORDER BY id")
                .param(account).query(String.class).list();
    }

    @Test
    void anExpeditionThroughTheApiRecordsItsStartAndOutcomeOnce() {
        ApiClient api = new ApiClient(port);
        String email = UUID.randomUUID() + "@example.test";
        HttpResponse<String> login = api.signUp(email);
        String auth = "Bearer " + read(login, "$.accessToken");
        long account = Long.parseLong(read(login, "$.accountId"));
        String start = command("s", "run", 0, Map.of("type", "start_run", "scenario_id", "expedition",
                "party_roles", List.of("knight", "rogue", "barber_surgeon", "dustreader")));
        String retreat = command("r", "run", 1, Map.of("type", "desperate_retreat"));
        assertEquals(200, api.post("/expeditions/run/commands", "{\"seq\":1,\"command\":" + start + "}", "Authorization", auth).statusCode());
        String body = "{\"seq\":2,\"command\":" + retreat + "}";
        assertEquals(200, api.post("/expeditions/run/commands", body, "Authorization", auth).statusCode());
        api.post("/expeditions/run/commands", body, "Authorization", auth);  // duplicate delivery: stored reply

        List<String> rows = rows(account);
        assertEquals(2, rows.size(), rows.toString());
        Map<?, ?> started = (Map<?, ?>) ContentJson.read(rows.get(0).substring("expedition_started ".length()));
        assertEquals(List.of("knight", "rogue", "barber_surgeon", "dustreader"), started.get("roles"));
        assertEquals("easy", started.get("tier"));
        Map<?, ?> outcome = (Map<?, ?>) ContentJson.read(rows.get(1).substring("expedition_outcome ".length()));
        assertEquals("desperate_retreat", outcome.get("ending"));
        assertEquals(0L, ((Number) outcome.get("dust_awarded")).longValue());
        // AC2: no personal data, only the pseudonymous account id column and game ids.
        rows.forEach(row -> assertTrue(!row.contains(email) && !row.contains("@"), row));
    }

    @Test
    void breaksAndSpendingAreDerivedFromTheReply() {
        Map<String, Object> breakReply = Map.of("type", "command_result", "session_id", "unit-run",
                "events", List.of(Map.of("type", "stress_break", "member_id", "knight_1", "source", "combat", "affliction", "paranoid"),
                        Map.of("type", "room_entered", "room_id", "r2")),
                "view", Map.of("type", "exploration"));
        Map<String, Object> rest = Map.of("type", "command_result", "session_id", "hub", "events", List.of(),
                "view", Map.of("type", "sanctuary", "dust", 5));
        Map<String, Object> rejected = Map.of("type", "error", "session_id", "hub");
        long account = 900_000_001L;
        tx.executeWithoutResult(s -> {
            telemetry.observe(account, 1, Map.of("command", Map.of("type", "move")), breakReply, 0, id -> List.of());
            telemetry.observe(account, 1, Map.of("command", Map.of("type", "rest")), rest, -10, id -> List.of());
            telemetry.observe(account, 1, Map.of("command", Map.of("type", "rest")), rejected, -10, id -> List.of());
        });
        assertEquals(List.of("stress_break {\"result\": \"paranoid\", \"source\": \"combat\"}",
                "dust_changed {\"delta\": -10, \"source\": \"rest\"}"), rows(account));
    }

    @Test
    void invalidEventsAreRejectedWithDocumentedErrors() {
        IllegalArgumentException unknown = assertThrows(IllegalArgumentException.class,
                () -> telemetry.record(1, "player_email", "s", Map.of()));
        assertEquals("unknown telemetry event: player_email", unknown.getMessage());
        IllegalArgumentException large = assertThrows(IllegalArgumentException.class,
                () -> telemetry.record(1, "dust_changed", "s", Map.of("source", "x".repeat(Telemetry.MAX_DATA_BYTES))));
        assertEquals("telemetry data over 2048 bytes: dust_changed", large.getMessage());
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.sql(
                "INSERT INTO telemetry_events (event, account_id, session_id, data) VALUES ('page_view', 1, 's', '{}')").update(),
                "the table's CHECK mirrors the allow-list");
    }

    /** Named queries of metrics.sql, in file order. */
    static Map<String, String> queries() throws IOException {
        String file = new ClassPathResource("telemetry/metrics.sql").getContentAsString(StandardCharsets.UTF_8);
        Map<String, String> queries = new LinkedHashMap<>();
        for (String part : file.split("-- name: ")) {
            if (!part.startsWith("--")) {
                String name = part.substring(0, part.indexOf('\n')).trim();
                queries.put(name, part.substring(part.indexOf('\n')).replaceAll("(?m)^--.*$", "").trim());
            }
        }
        return queries;
    }

    private void insert(long account, String event, String session, String data, String at) {
        jdbc.sql("INSERT INTO telemetry_events (event, account_id, session_id, data, occurred_at) VALUES (?, ?, ?, ?::jsonb, ?::timestamptz)")
                .params(event, account, session, data, at).update();
    }

    @Test
    void everyCoreMetricIsComputedFromRecordedEvents() throws IOException {
        // A fixed past window no other test writes into. Player 1: a full extraction, then a wipe, then embarks again.
        // Player 2: a partial extraction with one death who never returns. Player 3 spent dust earlier in the window.
        insert(2_000_000_001L, "expedition_started", "a", "{\"pack_version\":1,\"tier\":\"easy\",\"roles\":[\"knight\",\"rogue\"]}", "2001-01-01T10:00:00Z");
        insert(2_000_000_001L, "stress_break", "a", "{\"source\":\"combat\",\"result\":\"paranoid\"}", "2001-01-01T10:05:00Z");
        insert(2_000_000_001L, "expedition_outcome", "a", "{\"ending\":\"full_extraction\",\"dust_awarded\":30,\"deaths\":0,\"survivors\":2,\"burns\":0,\"causes\":[]}", "2001-01-01T10:10:00Z");
        insert(2_000_000_001L, "dust_changed", "a", "{\"delta\":30,\"source\":\"settlement\"}", "2001-01-01T10:10:00Z");
        insert(2_000_000_001L, "expedition_started", "b", "{\"pack_version\":1,\"tier\":\"easy\",\"roles\":[\"knight\",\"dustreader\"]}", "2001-01-01T11:00:00Z");
        insert(2_000_000_001L, "expedition_outcome", "b", "{\"ending\":\"party_wipe\",\"dust_awarded\":0,\"deaths\":2,\"survivors\":0,\"burns\":2,\"causes\":[\"combat\",\"combat\"]}", "2001-01-01T11:20:00Z");
        insert(2_000_000_001L, "dust_changed", "hub", "{\"delta\":-10,\"source\":\"recruit\"}", "2001-01-01T11:30:00Z");
        insert(2_000_000_001L, "expedition_started", "c", "{\"pack_version\":1,\"tier\":\"easy\",\"roles\":[\"rogue\",\"barber_surgeon\"]}", "2001-01-01T12:00:00Z");
        insert(2_000_000_002L, "expedition_started", "a", "{\"pack_version\":1,\"tier\":\"easy\",\"roles\":[\"knight\",\"rogue\"]}", "2001-01-01T10:00:00Z");
        insert(2_000_000_002L, "expedition_outcome", "a", "{\"ending\":\"partial_extraction\",\"dust_awarded\":12,\"deaths\":1,\"survivors\":1,\"burns\":1,\"causes\":[\"trap\"]}", "2001-01-01T10:30:00Z");
        insert(2_000_000_002L, "dust_changed", "a", "{\"delta\":12,\"source\":\"settlement\"}", "2001-01-01T10:30:00Z");
        insert(2_000_000_003L, "dust_changed", "x", "{\"delta\":50,\"source\":\"settlement\"}", "2000-12-31T10:00:00Z");  // before the window
        insert(2_000_000_003L, "dust_changed", "hub", "{\"delta\":-5,\"source\":\"rest\"}", "2001-01-01T09:00:00Z");

        Map<String, Object> expected = new LinkedHashMap<>();
        expected.put("active_players", 3L);
        expected.put("expeditions", 4L);
        expected.put("extraction_rate", new BigDecimal("0.6667"));
        expected.put("wipe_rate", new BigDecimal("0.3333"));
        expected.put("character_death_rate", new BigDecimal("0.5000"));      // 3 of 6 characters
        expected.put("expedition_length_seconds", new BigDecimal("1200.000")); // 600, 1200, 1800
        expected.put("class_usage", "barber_surgeon=0.1250,dustreader=0.1250,knight=0.3750,rogue=0.3750");
        expected.put("break_frequency", new BigDecimal("0.2500"));
        expected.put("return_after_death_rate", new BigDecimal("0.5000"));   // player 1 returned, player 2 did not
        expected.put("dust_emitted", 42L);
        expected.put("dust_burned", 15L);
        expected.put("net_supply_change", 27L);
        expected.put("median_balance", 20.0);                                // balances 12, 20, 45
        expected.put("sink_mix", "recruit=10,rest=5");

        Map<String, String> queries = queries();
        assertEquals(expected.keySet(), queries.keySet(), "every query in metrics.sql is checked here");
        Map<String, Object> window = Map.of("since", OffsetDateTime.parse("2001-01-01T00:00:00Z"),
                "until", OffsetDateTime.parse("2001-01-02T00:00:00Z"));
        queries.forEach((name, sql) -> {
            Object value = jdbc.sql(sql).params(window).query().singleValue();
            assertEquals(expected.get(name), value, name);
        });
    }
}
