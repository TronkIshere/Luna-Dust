package lunadust.server.worldstate;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lunadust.content.ContentJson;
import lunadust.server.ApiClient;
import lunadust.server.TestDatabase;
import lunadust.server.audit.AdminGrant;
import lunadust.server.expeditions.Expeditions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * #111: a World Director modifier activated for a region through the admin API is pinned only by expeditions embarked
 * afterwards, shown in the Sanctuary risk preview, audited, replayed unchanged, and rejected outside ADR-12's range.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestDatabase.class)
class WorldStateTest {

    static final Map<String, Object> VERSIONS = Map.of("contract", "v2", "rules", "p3", "content", "p3");
    static final Map<String, Object> START = Map.of("type", "start_run", "scenario_id", "expedition",
            "party_roles", List.of("knight", "rogue", "barber_surgeon", "dustreader"));
    static final String DIM = "{\"modifier\":{\"format\":\"world-modifier-v1\",\"id\":\"ruins_dim\",\"revision\":1,\"light_decay_per_move\":9}}";

    @Value("${local.server.port}") int port;
    @Autowired Expeditions expeditions;
    @Autowired AdminGrant grant;
    @Autowired JdbcClient jdbc;
    ApiClient api;
    String admin;

    record Player(ApiClient api, String token, long account) {
        Map<?, ?> command(String session, long seq, long revision, Map<String, Object> action) {
            String envelope = ContentJson.write(Map.of("type", "command_request", "request_id", "r" + seq, "session_id", session,
                    "versions", VERSIONS, "expected_revision", revision, "idempotency_key", session + seq, "command", action));
            HttpResponse<String> reply = api.post("/expeditions/" + session + "/commands", "{\"seq\":" + seq + ",\"command\":" + envelope + "}",
                    "Authorization", "Bearer " + token);
            assertEquals(200, reply.statusCode(), reply.body());
            return (Map<?, ?>) ((Map<?, ?>) ContentJson.read(reply.body())).get("view");
        }

        Map<?, ?> query(String session, String type) {
            HttpResponse<String> reply = api.post("/expeditions/queries", ContentJson.write(Map.of("type", "query_request",
                    "request_id", "q", "session_id", session, "versions", VERSIONS, "query", Map.of("type", type))),
                    "Authorization", "Bearer " + token);
            assertEquals(200, reply.statusCode(), reply.body());
            return (Map<?, ?>) ((Map<?, ?>) ContentJson.read(reply.body())).get("view");
        }

        /** Embarks, then moves to the first neighbouring room; returns the light spent by that move. */
        long embarkAndMove(String session) {
            Map<?, ?> start = command(session, 1, 0, START);
            return spentOnMove(session, start, 2, 1);
        }

        long spentOnMove(String session, Map<?, ?> from, long seq, long revision) {
            Map<?, ?> moved = command(session, seq, revision, Map.of("type", "move", "exit_id", exit(from)));
            return ((Number) from.get("light")).longValue() - ((Number) moved.get("light")).longValue();
        }
    }

    /** Any exit of the current room on the known map. */
    static String exit(Map<?, ?> view) {
        List<?> cells = (List<?>) ((Map<?, ?>) view.get("expedition")).get("map");
        Map<?, ?> here = cells.stream().map(c -> (Map<?, ?>) c).filter(c -> view.get("room_id").equals(c.get("room_id"))).findFirst().orElseThrow();
        for (Object cell : cells) {
            Map<?, ?> other = (Map<?, ?>) cell;
            long dx = ((Number) other.get("x")).longValue() - ((Number) here.get("x")).longValue();
            long dy = ((Number) other.get("y")).longValue() - ((Number) here.get("y")).longValue();
            if (Math.abs(dx) + Math.abs(dy) == 1) {
                return dx != 0 ? (dx > 0 ? "east" : "west") : (dy > 0 ? "south" : "north");
            }
        }
        throw new AssertionError("no neighbouring room is known");
    }

    private Player player() {
        ApiClient client = new ApiClient(port);
        HttpResponse<String> login = client.signUp(UUID.randomUUID() + "@example.test");
        return new Player(client, read(login, "$.accessToken"), Long.parseLong(read(login, "$.accountId")));
    }

    private HttpResponse<String> activate(String region, String body) {
        return api.post("/admin/world/regions/" + region + "/modifier", body, "Authorization", "Bearer " + admin);
    }

    private long count(String sql) {
        return jdbc.sql(sql).query(Long.class).single();
    }

    private void logInAdmin() {
        String email = UUID.randomUUID() + "@example.test";
        api = new ApiClient(port);
        api.signUp(email);
        grant.grant(email);
        admin = read(api.post("/auth/login", "{\"email\":\"" + email + "\",\"password\":\"correct horse battery\"}"), "$.accessToken");
    }

    @AfterEach
    void returnToThePackModifier() {
        if (admin != null) {
            assertEquals(200, activate("ruins", "{\"modifier\":null}").statusCode());  // the test database is shared
        }
    }

    @Test
    void activationAffectsOnlyExpeditionsEmbarkedAfterwardsAndIsShownAndAudited() {
        logInAdmin();
        Player running = player();
        Map<?, ?> runningStart = running.command("a1", 1, 0, START);
        long audits = count("SELECT count(*) FROM audit_log WHERE action = 'world.modifier_activated'");

        HttpResponse<String> activated = activate("ruins", DIM);
        assertEquals(200, activated.statusCode(), activated.body());
        assertEquals("ruins_dim", (String) read(activated, "$.regions.ruins.modifier.id"));
        assertEquals("ruins_dim", (String) read(api.call("GET", "/admin/world", null, "Authorization", "Bearer " + admin),
                "$.regions.ruins.modifier.id"));

        // AC 1: the expedition embarked before the activation keeps the pack's 4; one embarked afterwards pins 9.
        assertEquals(4, running.spentOnMove("a1", runningStart, 2, 1), "a running expedition stays pinned");
        Player fresh = player();
        Map<?, ?> preview = (Map<?, ?>) fresh.query("b1", "get_sanctuary").get("modifier");
        assertEquals(Map.of("format", "world-modifier-v1", "id", "ruins_dim", "revision", 1L, "light_decay_per_move", 9L), preview,
                "the risk preview shows the modifier the next Embark pins");
        assertEquals(9, fresh.embarkAndMove("b1"));

        // AC 3: the activation is audited with its value, and the admin request itself.
        assertEquals(audits + 1, count("SELECT count(*) FROM audit_log WHERE action = 'world.modifier_activated'"));
        assertEquals("{\"modifier\": {\"id\": \"ruins_dim\", \"format\": \"world-modifier-v1\", \"revision\": 1, \"light_decay_per_move\": 9}}",
                jdbc.sql("SELECT details::text FROM audit_log WHERE action = 'world.modifier_activated' ORDER BY id DESC LIMIT 1")
                        .query(String.class).single());

        // Replay after a restart pins the logged modifier, not the one in force now.
        assertEquals(200, activate("ruins", "{\"modifier\":null}").statusCode());
        Map<?, ?> runningView = running.query("a1", "get_view");
        Map<?, ?> freshView = fresh.query("b1", "get_view");
        expeditions.evict(running.account());
        expeditions.evict(fresh.account());
        assertEquals(runningView, running.query("a1", "get_view"));
        assertEquals(freshView, fresh.query("b1", "get_view"));
        assertEquals(9, fresh.spentOnMove("b1", freshView, 3, 2), "still pinned after the clear and the rebuild");
        assertEquals("default_light", ((Map<?, ?>) player().query("c1", "get_sanctuary").get("modifier")).get("id"),
                "a cleared region previews the pack's modifier again");
    }

    @Test
    void invalidActivationsAreRejectedWithDocumentedErrorsAndChangeNothing() {
        logInAdmin();
        assertEquals(200, activate("ruins", DIM).statusCode());
        long rows = count("SELECT count(*) FROM world_modifier_activations");
        long audits = count("SELECT count(*) FROM audit_log WHERE action = 'world.modifier_activated'");
        String valid = "{\"format\":\"world-modifier-v1\",\"id\":\"ruins_dim\",\"revision\":2,\"light_decay_per_move\":9}";
        // AC 2: outside the approved range or the ADR-12 shape.
        for (String modifier : List.of(valid.replace(":9}", ":0}"), valid.replace(":9}", ":101}"), valid.replace(":9}", ":-3}"),
                valid.replace("\"revision\":2", "\"revision\":0"), valid.replace("world-modifier-v1", "world-modifier-v2"),
                valid.replace("}", ",\"enemy_weight\":2}"), valid.replace("\"ruins_dim\"", "\"bad id\""), "\"dim\"", "7")) {
            HttpResponse<String> rejected = activate("ruins", "{\"modifier\":" + modifier + "}");
            assertEquals(400, rejected.statusCode(), modifier);
            assertEquals("invalid_modifier", (String) read(rejected, "$.code"), modifier);
        }
        // AC 5: the other documented errors.
        HttpResponse<String> region = activate("atlantis", "{\"modifier\":" + valid + "}");
        assertEquals(404, region.statusCode());
        assertEquals("region_not_found", (String) read(region, "$.code"));
        for (String body : List.of("{}", "not json", "{\"modifier\":null,\"extra\":1}")) {
            HttpResponse<String> malformed = activate("ruins", body);
            assertEquals(400, malformed.statusCode(), body);
            assertEquals("invalid_request", (String) read(malformed, "$.code"), body);
        }
        HttpResponse<String> reused = activate("ruins", DIM.replace(":9}", ":10}"));
        assertEquals(409, reused.statusCode());
        assertEquals("modifier_revision_conflict", (String) read(reused, "$.code"));
        Player player = player();
        HttpResponse<String> forbidden = player.api().post("/admin/world/regions/ruins/modifier", DIM, "Authorization", "Bearer " + player.token());
        assertEquals(403, forbidden.statusCode());
        assertEquals("forbidden", (String) read(forbidden, "$.code"));
        assertEquals(401, new ApiClient(port).post("/admin/world/regions/ruins/modifier", DIM).statusCode());

        assertEquals(rows, count("SELECT count(*) FROM world_modifier_activations"), "a rejection activates nothing");
        assertEquals(audits, count("SELECT count(*) FROM audit_log WHERE action = 'world.modifier_activated'"));
        assertTrue(count("SELECT count(*) FROM audit_log WHERE action = 'admin.request' AND subject LIKE 'POST /admin/world/%'") > 0,
                "every admin request, rejected or not, is audited");
        assertEquals(200, activate("ruins", DIM).statusCode(), "re-activating the same revision and value is allowed");
    }

    @Test
    void anAdminStopsAndResumesTheEventsOfOneDungeon() {
        logInAdmin();
        String path = "/admin/world/events/canto1:root_mother";
        long audits = count("SELECT count(*) FROM audit_log WHERE action LIKE 'world.events_%'");
        String[] admins = {"Authorization", "Bearer " + admin};
        assertEquals(List.of("canto1:root_mother"), (List<?>) read(api.post(path, "{\"stopped\":true}", admins), "$.stopped_events"));
        assertEquals(List.of("canto1:root_mother"), (List<?>) read(api.post(path, "{\"stopped\":true}", admins), "$.stopped_events"));
        assertEquals(List.of(), (List<?>) read(api.post(path, "{\"stopped\":false}", admins), "$.stopped_events"));
        for (String body : List.of("{}", "not json", "{\"stopped\":1}", "{\"stopped\":true,\"extra\":1}")) {
            assertEquals(400, api.post(path, body, admins).statusCode(), body);
        }
        assertEquals(404, api.post("/admin/world/events/canto1:atlantis", "{\"stopped\":true}", admins).statusCode());
        Player player = player();
        assertEquals(403, api.post(path, "{\"stopped\":true}", "Authorization", "Bearer " + player.token()).statusCode());
        assertEquals(audits + 3, count("SELECT count(*) FROM audit_log WHERE action LIKE 'world.events_%'"));
    }
}
