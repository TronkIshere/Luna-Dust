package lunadust.server.qa;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import lunadust.content.ContentJson;
import lunadust.server.ApiClient;
import lunadust.server.TestDatabase;
import lunadust.server.audit.AdminGrant;
import lunadust.server.economy.Ledger;
import lunadust.server.expeditions.Expeditions;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * P5-QA-01 (#94): online failure, security and consistency scenarios over HTTP and real PostgreSQL. Every response
 * body is collected and scanned for hidden fields; the ledger is reconciled after the whole suite.
 * Plan and results: docs/planning/phases/evidence/P5_ONLINE_QA.md.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestDatabase.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class OnlineFailureSuiteTest {

    static final Map<String, Object> VERSIONS = Map.of("contract", "v2", "rules", "p3", "content", "p3");
    static final List<String> HIDDEN = List.of("\"seed\"", "rng_state", "\"layout\"", "\"secret\"", "password_hash",
            "token_hash", "\"refresh_tokens\"", "request_hash", "argon2");
    static final List<String> BODIES = new ArrayList<>();
    static Ledger ledgerForAfterAll;

    @Value("${local.server.port}") int port;
    @Autowired Expeditions expeditions;
    @Autowired Ledger ledger;
    @Autowired AdminGrant grant;
    @Autowired @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping mappings;
    ApiClient api;
    String token;
    long account;

    @BeforeEach
    void signIn() {
        ledgerForAfterAll = ledger;
        api = new ApiClient(port);
        HttpResponse<String> login = keep(api.signUp(UUID.randomUUID() + "@example.test"));
        token = read(login, "$.accessToken");
        account = Long.parseLong(read(login, "$.accountId"));
    }

    private static HttpResponse<String> keep(HttpResponse<String> response) {
        synchronized (BODIES) {
            BODIES.add(response.body());
        }
        return response;
    }

    private static String envelope(String session, long revision, String key, Map<String, Object> action) {
        return ContentJson.write(Map.of("type", "command_request", "request_id", key, "session_id", session,
                "versions", VERSIONS, "expected_revision", revision, "idempotency_key", key, "command", action));
    }

    private HttpResponse<String> command(String session, long seq, String envelope) {
        return keep(api.post("/expeditions/" + session + "/commands", "{\"seq\":" + seq + ",\"command\":" + envelope + "}",
                "Authorization", "Bearer " + token));
    }

    private HttpResponse<String> view(String session) {
        return keep(api.post("/expeditions/queries", ContentJson.write(Map.of("type", "query_request", "request_id", "v",
                "session_id", session, "versions", VERSIONS, "query", Map.of("type", "get_view"))), "Authorization", "Bearer " + token));
    }

    private static Map<String, Object> start() {
        return Map.of("type", "start_run", "scenario_id", "expedition", "party_roles", List.of("knight", "rogue", "barber_surgeon", "dustreader"));
    }

    @Test
    @Order(1)
    void duplicateReplayedAndConcurrentCommandsHaveOneEffect() throws Exception {
        String start = envelope("dup", 0, "s", start());
        String first = command("dup", 1, start).body();
        assertEquals(first, command("dup", 1, start).body(), "replayed seq");
        String retreat = envelope("dup", 1, "r", Map.of("type", "desperate_retreat"));
        CompletableFuture<HttpResponse<String>> a = CompletableFuture.supplyAsync(() -> command("dup", 2, retreat));
        CompletableFuture<HttpResponse<String>> b = CompletableFuture.supplyAsync(() -> command("dup", 2, retreat));
        assertEquals(a.get().body(), b.get().body(), "concurrent duplicates get one stored reply");
        assertEquals("2", (String) read(keep(api.call("GET", "/expeditions/active", null, "Authorization", "Bearer " + token)), "$.last_seq"));
        HttpResponse<String> gap = command("dup", 9, retreat);
        assertEquals(409, gap.statusCode());
        assertEquals("seq_gap", (String) read(gap, "$.code"));
    }

    @Test
    @Order(2)
    void aDisconnectAtEveryLifecycleStateResumesTheCommittedView() {
        // Lifecycle states: Sanctuary (before Embark), exploration after Embark, exploration after a move, ending.
        expeditions.evict(account);
        HttpResponse<String> sanctuary = keep(api.post("/expeditions/queries", ContentJson.write(Map.of("type", "query_request",
                "request_id", "s", "session_id", "life", "versions", VERSIONS, "query", Map.of("type", "get_sanctuary"))),
                "Authorization", "Bearer " + token));
        assertEquals("sanctuary", (String) read(sanctuary, "$.view.type"));
        long seq = 0;
        List<String> commands = List.of(envelope("life", 0, "a", start()));
        String last = null;
        for (String next : commands) {
            last = command("life", ++seq, next).body();
        }
        for (String state : List.of("embarked", "moved", "ended")) {
            Map<?, ?> committed = (Map<?, ?>) ((Map<?, ?>) ContentJson.read(last)).get("view");
            expeditions.evict(account);  // the server restarts or the client reconnects to another process
            assertEquals(String.valueOf(seq), (String) read(keep(api.call("GET", "/expeditions/active", null, "Authorization", "Bearer " + token)), "$.last_seq"));
            assertEquals(committed, ((Map<?, ?>) ContentJson.read(view("life").body())).get("view"), "resume at " + state);
            if (state.equals("embarked")) {
                last = command("life", ++seq, envelope("life", 1, "m", Map.of("type", "move", "exit_id", exit(committed)))).body();
            } else if (state.equals("moved")) {
                last = command("life", ++seq, envelope("life", 2, "r", Map.of("type", "desperate_retreat"))).body();
            }
        }
    }

    private static String exit(Map<?, ?> view) {
        List<?> cells = (List<?>) ((Map<?, ?>) view.get("expedition")).get("map");
        Map<?, ?> a = cells.stream().map(c -> (Map<?, ?>) c).filter(c -> "room-0".equals(c.get("room_id"))).findFirst().orElseThrow();
        Map<?, ?> b = cells.stream().map(c -> (Map<?, ?>) c).filter(c -> "room-1".equals(c.get("room_id"))).findFirst().orElseThrow();
        long dx = ((Number) b.get("x")).longValue() - ((Number) a.get("x")).longValue();
        long dy = ((Number) b.get("y")).longValue() - ((Number) a.get("y")).longValue();
        return dx != 0 ? (dx > 0 ? "east" : "west") : (dy > 0 ? "south" : "north");
    }

    @Test
    @Order(3)
    void authorizationIsEnforcedOnEveryProtectedEndpoint() {
        String other = read(keep(api.signUp(UUID.randomUUID() + "@example.test")), "$.accessToken");
        command("mine", 1, envelope("mine", 0, "s", start()));
        HttpResponse<String> peek = keep(api.post("/expeditions/queries", ContentJson.write(Map.of("type", "query_request",
                "request_id", "q", "session_id", "mine", "versions", VERSIONS, "query", Map.of("type", "get_view"))), "Authorization", "Bearer " + other));
        assertEquals("unknown_session", (String) read(peek, "$.error.code"), "another account cannot read this run");
        for (String path : List.of("/expeditions/active", "/auth/me", "/admin/audit", "/admin/ledger/reconciliation")) {
            assertEquals(401, keep(api.call("GET", path, null)).statusCode(), path + " without a token");
            assertEquals(401, keep(api.call("GET", path, null, "Authorization", "Bearer not.a.token")).statusCode(), path + " with a forged token");
        }
        assertEquals(403, keep(api.call("GET", "/admin/audit", null, "Authorization", "Bearer " + token)).statusCode(), "players are not admins");
    }

    @Test
    @Order(4)
    void noEndpointReturnsHiddenFields() {
        // Call every GET endpoint of this service as an admin and as a player, then scan all bodies seen by the suite.
        String email = UUID.randomUUID() + "@example.test";
        api.signUp(email);
        grant.grant(email);
        String admin = read(keep(api.post("/auth/login", "{\"email\":\"" + email + "\",\"password\":\"correct horse battery\"}")), "$.accessToken");
        List<String> paths = mappings.getHandlerMethods().entrySet().stream()
                .filter(e -> e.getValue().getBeanType().getPackageName().startsWith("lunadust"))
                .filter(e -> e.getKey().getMethodsCondition().getMethods().isEmpty()
                        || e.getKey().getMethodsCondition().getMethods().stream().anyMatch(m -> m.name().equals("GET")))
                .flatMap(e -> e.getKey().getPatternValues().stream()).filter(p -> !p.contains("{")).sorted().toList();
        assertTrue(paths.containsAll(List.of("/admin/audit", "/admin/ledger/reconciliation", "/auth/me", "/expeditions/active")), paths.toString());
        for (String path : paths) {
            keep(api.call("GET", path, null, "Authorization", "Bearer " + admin));
            keep(api.call("GET", path, null, "Authorization", "Bearer " + token));
        }
        synchronized (BODIES) {
            assertTrue(BODIES.size() > 30, "the scan covers the suite's responses");
            for (String body : BODIES) {
                for (String hidden : HIDDEN) {
                    assertFalse(body.contains(hidden), hidden + " leaked in " + body);
                }
            }
        }
    }

    @AfterAll
    static void ledgerReconcilesAfterTheSuite() {
        assertEquals(List.of(), ledgerForAfterAll.reconcile(), "ledger reconciliation after the full suite");
    }
}
