package lunadust.server.expeditions;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lunadust.content.ContentJson;
import lunadust.server.ApiClient;
import lunadust.server.TestDatabase;
import lunadust.wire.WireContract;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** #90: the expedition authority over the online API, on real PostgreSQL. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestDatabase.class)
class ExpeditionApiTest {

    static final Map<String, Object> VERSIONS = Map.of("contract", "v2", "rules", "p3", "content", "p3");
    static final Map<String, Object> START = Map.of("type", "start_run", "scenario_id", "expedition",
            "party_roles", List.of("knight", "rogue", "barber_surgeon", "dustreader"));

    @Value("${local.server.port}") int port;
    @Autowired Expeditions expeditions;
    @Autowired org.springframework.jdbc.core.simple.JdbcClient jdbc;
    ApiClient api;
    String token;
    long account;
    final List<String> bodies = new ArrayList<>();
    static WireContract wire;

    @BeforeEach
    void logIn() throws Exception {
        api = new ApiClient(port);
        HttpResponse<String> login = api.signUp(UUID.randomUUID() + "@example.test");
        token = read(login, "$.accessToken");
        account = Long.parseLong(read(login, "$.accountId"));
        if (wire == null) {
            wire = new WireContract(Path.of("../../contracts/wire/schema.json"));
        }
    }

    private static String envelope(String session, long revision, String key, Map<String, Object> action) {
        return ContentJson.write(Map.of("type", "command_request", "request_id", key, "session_id", session,
                "versions", VERSIONS, "expected_revision", revision, "idempotency_key", key, "command", action));
    }

    private HttpResponse<String> send(String session, long seq, String envelope) {
        HttpResponse<String> response = api.post("/expeditions/" + session + "/commands",
                "{\"seq\":" + seq + ",\"command\":" + envelope + "}", "Authorization", "Bearer " + token);
        bodies.add(response.body());
        return response;
    }

    private Map<?, ?> view(HttpResponse<String> response) {
        assertEquals(200, response.statusCode(), response.body());
        Object parsed = ContentJson.read(response.body());
        assertTrue(wire.validResponse(parsed), "v2 contract: " + response.body());
        return (Map<?, ?>) ((Map<?, ?>) parsed).get("view");
    }

    private static String route(Map<?, ?> view, String from, String to) {
        List<?> cells = (List<?>) ((Map<?, ?>) view.get("expedition")).get("map");
        Map<?, ?> a = cells.stream().map(c -> (Map<?, ?>) c).filter(c -> from.equals(c.get("room_id"))).findFirst().orElseThrow();
        Map<?, ?> b = cells.stream().map(c -> (Map<?, ?>) c).filter(c -> to.equals(c.get("room_id"))).findFirst().orElseThrow();
        long dx = ((Number) b.get("x")).longValue() - ((Number) a.get("x")).longValue();
        long dy = ((Number) b.get("y")).longValue() - ((Number) a.get("y")).longValue();
        return dx != 0 ? (dx > 0 ? "east" : "west") : (dy > 0 ? "south" : "north");
    }

    @Test
    void aScriptedExpeditionRunsThroughTheApiAndResumesAfterARestart() {
        Map<?, ?> start = view(send("one", 1, envelope("one", 0, "start", START)));
        assertEquals("room-0", start.get("room_id"));
        Map<String, Object> move = Map.of("type", "move", "exit_id", route(start, "room-0", "room-1"));
        Map<?, ?> moved = view(send("one", 2, envelope("one", 1, "move", move)));
        assertEquals("room-1", moved.get("room_id"));

        // Server restart: the cached authority is dropped and rebuilt by replaying the command log.
        expeditions.evict(account);
        HttpResponse<String> active = api.call("GET", "/expeditions/active", null, "Authorization", "Bearer " + token);
        assertEquals("2", (String) read(active, "$.last_seq"));
        String refresh = ContentJson.write(Map.of("type", "query_request", "request_id", "refresh", "session_id", "one",
                "versions", VERSIONS, "query", Map.of("type", "get_view")));
        HttpResponse<String> resumed = api.post("/expeditions/queries", refresh, "Authorization", "Bearer " + token);
        bodies.add(resumed.body());
        assertEquals(moved, view(resumed), "the resumed view equals the last committed one");

        Map<?, ?> ended = view(send("one", 3, envelope("one", 2, "retreat", Map.of("type", "desperate_retreat"))));
        assertEquals("desperate_retreat", ended.get("ending"));
        assertHiddenInformationNeverSent();
    }

    @Test
    void duplicateAndStaleSequenceNumbersBehaveAsDocumented() {
        String start = envelope("dup", 0, "start", START);
        HttpResponse<String> first = send("dup", 1, start);
        assertEquals(first.body(), send("dup", 1, start).body(), "a duplicate seq returns the stored reply");
        HttpResponse<String> gap = send("dup", 5, envelope("dup", 1, "retreat", Map.of("type", "desperate_retreat")));
        assertEquals(409, gap.statusCode());
        assertEquals("seq_gap", (String) read(gap, "$.code"));
        assertEquals("1", (String) read(gap, "$.last_seq"));
        // A rule-level stale revision is an authoritative reply, not a transport error.
        HttpResponse<String> stale = send("dup", 2, envelope("dup", 7, "stale", Map.of("type", "desperate_retreat")));
        assertEquals(200, stale.statusCode());
        assertEquals("stale_revision", (String) read(stale, "$.error.code"));
        expeditions.evict(account);
        assertEquals(200, send("dup", 3, envelope("dup", 1, "retreat", Map.of("type", "desperate_retreat"))).statusCode(),
                "the rebuilt authority continues after a rejected command");
    }

    @Test
    void layoutHistorySurvivesRestartAndUsesEveryVariantBeforeReset() {
        int size = lunadust.runtime.DungeonRotation.count("expedition");
        long seq = 0;
        for (int draw = 0; draw <= size; draw++) {
            String session = "cycle-" + draw;
            var start = new java.util.HashMap<>(START);
            start.put("tier", draw % 2 == 0 ? "medium" : "hard");
            String request = envelope(session, 0, "start", start);
            assertEquals("exploration", view(send(session, ++seq, request)).get("type"));
            if (draw == 0) assertEquals("exploration", view(send(session, ++seq, request)).get("type"));
            assertEquals("desperate_retreat", view(send(session, ++seq, envelope(session, 1, "leave",
                    Map.of("type", "desperate_retreat")))).get("ending"));
            if (draw == size / 2) expeditions.evict(account);
        }
        var pinned = jdbc.sql("""
                SELECT (command->>'layout_variant')::integer FROM command_log
                WHERE resource_type = 'expedition' AND resource_id = ? AND command->>'layout_history_key' = 'expedition'
                ORDER BY seq
                """).param(Long.toString(account)).query(Integer.class).list();
        assertEquals(size + 1, pinned.size());
        assertEquals(size, new java.util.HashSet<>(pinned.subList(0, size)).size());
    }

    @Test
    void matriarchUsesThePublishedCavernsAfterServerRestart() {
        String session = "riptide";
        var start = Map.<String, Object>of("type", "start_run", "scenario_id", "canto1:tide_eye_matriarch",
                "tier", "easy", "party_ids", List.of("knight_1", "rogue_2", "barber_surgeon_3", "dustreader_4"));
        var opening = view(send(session, 1, envelope(session, 0, "start", start)));
        assertEquals("a1", opening.get("room_id"));
        var dungeon = (Map<?, ?>) opening.get("expedition");
        assertEquals("canto1:riptide.a1", dungeon.get("room_template"));
        assertEquals(23, ((List<?>) dungeon.get("map")).size());
        expeditions.evict(account);
        var ended = view(send(session, 2, envelope(session, 1, "retreat", Map.of("type", "desperate_retreat"))));
        assertEquals("desperate_retreat", ended.get("ending"));
        expeditions.evict(account);
        send(session, 2, envelope(session, 1, "retreat", Map.of("type", "desperate_retreat")));
        assertEquals(4, jdbc.sql("""
                SELECT count(*) FROM character_journeys
                WHERE account_id=? AND expedition_id=? AND route='canto1:tide_eye_matriarch'
                  AND victories=0 AND boss='' AND jsonb_array_length(company)=3
                """).params(account,session).query(Integer.class).single());
    }

    @Test
    void tidewardenUsesTheThreeMooringDungeonAfterServerRestart() {
        String session = "warden";
        var start = Map.<String, Object>of("type", "start_run", "scenario_id", "canto1:tidewarden",
                "tier", "easy", "party_ids", List.of("knight_1", "rogue_2", "barber_surgeon_3", "dustreader_4"));
        var opening = view(send(session, 1, envelope(session, 0, "start", start)));
        assertEquals("a1", opening.get("room_id"));
        var dungeon = (Map<?, ?>) opening.get("expedition");
        assertEquals("canto1:warden_grotto.a1", dungeon.get("room_template"));
        assertEquals(24, ((List<?>) dungeon.get("map")).size());
        expeditions.evict(account);
        var ended = view(send(session, 2, envelope(session, 1, "retreat", Map.of("type", "desperate_retreat"))));
        assertEquals("desperate_retreat", ended.get("ending"));
    }

    @Test
    void errorsAreDocumented() {
        assertEquals(401, api.post("/expeditions/x/commands", "{}").statusCode());
        HttpResponse<String> malformed = api.post("/expeditions/x/commands", "{\"seq\":1}", "Authorization", "Bearer " + token);
        assertEquals("invalid_request", (String) read(malformed, "$.code"));
        HttpResponse<String> mismatch = send("other", 1, envelope("one", 0, "start", START));
        assertEquals(400, mismatch.statusCode());
        assertEquals("invalid_request", (String) read(mismatch, "$.code"));
        HttpResponse<String> zero = send("one", 0, envelope("one", 0, "start", START));
        assertEquals("invalid_request", (String) read(zero, "$.code"));
        HttpResponse<String> unknown = api.post("/expeditions/queries", ContentJson.write(Map.of("type", "query_request",
                "request_id", "q", "session_id", "nope", "versions", VERSIONS, "query", Map.of("type", "get_view"))),
                "Authorization", "Bearer " + token);
        assertEquals("unknown_session", (String) read(unknown, "$.error.code"));
    }

    @Test
    void accountsAreIsolated() {
        send("mine", 1, envelope("mine", 0, "start", START));
        String other = read(api.signUp(UUID.randomUUID() + "@example.test"), "$.accessToken");
        HttpResponse<String> active = api.call("GET", "/expeditions/active", null, "Authorization", "Bearer " + other);
        assertEquals("0", (String) read(active, "$.last_seq"));
        HttpResponse<String> peek = api.post("/expeditions/queries", ContentJson.write(Map.of("type", "query_request",
                "request_id", "q", "session_id", "mine", "versions", VERSIONS, "query", Map.of("type", "get_view"))),
                "Authorization", "Bearer " + other);
        assertEquals("unknown_session", (String) read(peek, "$.error.code"), "another account cannot see this run");
    }

    private void assertHiddenInformationNeverSent() {
        for (String body : bodies) {
            for (String hidden : List.of("\"seed\"", "rng_state", "\"layout\"", "\"secret\"")) {
                assertFalse(body.contains(hidden), hidden + " leaked in " + body);
            }
        }
    }
}
