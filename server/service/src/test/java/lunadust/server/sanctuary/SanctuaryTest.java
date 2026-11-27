package lunadust.server.sanctuary;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lunadust.server.ApiClient;
import lunadust.server.TestDatabase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

/** #307: authoritative shared presence, reconnect without duplicates, invitations and a party of two. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestDatabase.class)
class SanctuaryTest {

    @Value("${local.server.port}") int port;
    @Autowired JdbcClient jdbc;
    ApiClient api;

    record Player(String email, String token, String id) {}

    @BeforeEach
    void setUp() {
        api = new ApiClient(port);
    }

    private Player player() {
        String email = UUID.randomUUID() + "@example.test";
        HttpResponse<String> login = api.signUp(email);
        return new Player(email, read(login, "$.accessToken"), read(login, "$.accountId"));
    }

    private HttpResponse<String> call(Player p, String method, String path, String body) {
        return api.call(method, path, body, "Authorization", "Bearer " + p.token(), "Idempotency-Key", UUID.randomUUID().toString());
    }

    private HttpResponse<String> ok(HttpResponse<String> response) {
        assertTrue(response.statusCode() / 100 == 2, response.statusCode() + " " + response.body());
        return response;
    }

    private static void assertError(HttpResponse<String> response, int status, String code) {
        assertEquals(status, response.statusCode(), response.body());
        assertEquals(code, (String) read(response, "$.code"));
    }

    private HttpResponse<String> move(Player p, long seq, int x, int y) {
        return call(p, "POST", "/sanctuary/moves", "{\"seq\":" + seq + ",\"x\":" + x + ",\"y\":" + y + "}");
    }

    private static List<Map<String, Object>> rows(HttpResponse<String> snapshot, String account) {
        return read(snapshot, "$.players[?(@.account == '" + account + "')]");
    }

    private void age(Player p, double seconds) {
        jdbc.sql("UPDATE sanctuary_presence SET moved_at = moved_at - make_interval(secs => ?) WHERE account_id = ?")
                .params(seconds, Long.parseLong(p.id())).update();
    }

    @Test
    void twoPlayersSeeEachOtherMoveInOrder() {
        Player a = player();
        Player b = player();
        ok(call(a, "POST", "/sanctuary/enter", null));
        HttpResponse<String> entered = ok(call(b, "POST", "/sanctuary/enter", null));
        assertEquals(b.id(), (String) read(entered, "$.you"));
        assertEquals(Sanctuary.WIDTH, (int) read(entered, "$.area.width"));
        assertEquals(1, rows(entered, a.id()).size(), "b sees a");
        int startX = (int) rows(entered, a.id()).getFirst().get("x");
        int startY = (int) rows(entered, a.id()).getFirst().get("y");

        age(a, 1);
        ok(move(a, 1, startX + 40, startY));
        Map<String, Object> seen = rows(ok(call(b, "GET", "/sanctuary", null)), a.id()).getFirst();
        assertEquals(startX + 40, seen.get("x"), "b sees a's accepted move");
        assertEquals("1", seen.get("seq"));

        ok(move(a, 1, 0, 0));  // duplicate seq: no effect
        age(a, 1);
        ok(move(a, 3, startX + 60, startY));
        ok(move(a, 2, 0, 0));  // arrives late, after seq 3: stale, no effect
        seen = rows(ok(call(b, "GET", "/sanctuary", null)), a.id()).getFirst();
        assertEquals(startX + 60, seen.get("x"));
        assertEquals("3", seen.get("seq"));
    }

    @Test
    void movementIsClampedToSpeedAndBounds() {
        assertArrayEquals(new int[] {100 + Sanctuary.MAX_SPEED + Sanctuary.SLACK, 50}, Sanctuary.clamp(100, 50, 2000, 50, 5.0),
                "elapsed time counts at most one second");
        assertArrayEquals(new int[] {100, 50}, Sanctuary.clamp(100, 50, 2000, 50, 0.0), "a burst with no elapsed time moves nowhere");
        int[] spam = {100, 50};
        for (int i = 0; i < 100; i++) spam = Sanctuary.clamp(spam[0], spam[1], 2000, 50, 0.01);  // 100 moves in one second
        assertTrue(spam[0] - 100 <= Sanctuary.MAX_SPEED + Sanctuary.SLACK / Sanctuary.POLL_SECONDS + 100, "spamming moves cannot outrun the limit: " + spam[0]);
        assertArrayEquals(new int[] {100 + 28 + 24, 50}, Sanctuary.clamp(100, 50, 2000, 50, 0.2), "one poll interval: speed plus full slack");
        assertArrayEquals(new int[] {0, Sanctuary.HEIGHT}, Sanctuary.clamp(10, Sanctuary.HEIGHT - 10, -50, 900, 1.0), "never outside the area");
        assertArrayEquals(new int[] {120, 60}, Sanctuary.clamp(100, 50, 120, 60, 0.5), "an honest step is unchanged");

        Player a = player();
        int x = (int) rows(ok(call(a, "POST", "/sanctuary/enter", null)), a.id()).getFirst().get("x");
        Map<String, Object> self = rows(ok(move(a, 1, x + 300, Sanctuary.HEIGHT / 2)), a.id()).getFirst();
        assertTrue((int) self.get("x") - x <= Sanctuary.MAX_SPEED + Sanctuary.SLACK, "a teleport is clamped: " + self);
        assertError(call(a, "POST", "/sanctuary/moves", "{\"seq\":0,\"x\":1,\"y\":1}"), 400, "invalid_request");
        assertError(call(a, "POST", "/sanctuary/moves", "{\"x\":1,\"y\":1}"), 400, "invalid_request");
    }

    @Test
    void guildHallRejectsCrossingATableEvenWithAWalkableEndpoint() {
        Player a = player();
        HttpResponse<String> view = ok(call(a, "POST", "/sanctuary/enter", null));
        assertEquals("z5_guild_hall", read(view, "$.area.layout"));
        jdbc.sql("UPDATE sanctuary_presence SET x = 213, y = 234 WHERE account_id = ?")
                .param(Long.parseLong(a.id())).update();
        age(a, 1);
        var stopped = rows(ok(move(a, 1, 213, 296)), a.id()).getFirst();
        assertEquals(250, stopped.get("y"), "the table stops the swept foot collider");
        age(a, 1);
        var beside = rows(ok(move(a, 2, 300, 250)), a.id()).getFirst();
        assertEquals(300, beside.get("x"), "the player can go around the table");
        age(a, 1);
        var past = rows(ok(move(a, 3, 300, 296)), a.id()).getFirst();
        assertEquals(296, past.get("y"), "the floor beyond the table is open");
    }

    @Test
    void onlyTheTokensAccountMovesAndNothingWorksWithoutAToken() {
        Player a = player();
        Player b = player();
        ok(call(a, "POST", "/sanctuary/enter", null));
        int bx = (int) rows(ok(call(b, "POST", "/sanctuary/enter", null)), b.id()).getFirst().get("x");
        // Naming another account in the body is ignored: the move applies to the token's own presence.
        ok(call(a, "POST", "/sanctuary/moves", "{\"account\":\"" + b.id() + "\",\"seq\":1,\"x\":0,\"y\":0}"));
        HttpResponse<String> view = ok(call(b, "GET", "/sanctuary", null));
        assertEquals(bx, rows(view, b.id()).getFirst().get("x"), "b did not move");
        assertError(api.post("/sanctuary/moves", "{\"seq\":1,\"x\":0,\"y\":0}"), 401, "unauthenticated");
        assertError(api.call("GET", "/sanctuary", null), 401, "unauthenticated");
        Player absent = player();
        assertError(move(absent, 1, 5, 5), 409, "not_in_sanctuary");
    }

    @Test
    void presenceSurvivesReconnectWithoutDuplicates() {
        Player a = player();
        Player watcher = player();
        ok(call(a, "POST", "/sanctuary/enter", null));
        age(a, 1);
        int x = (int) rows(ok(move(a, 1, 150, 100)), a.id()).getFirst().get("x");

        // Reconnect: a new login (new token) enters again, twice; one presence, same position, seq continues.
        Player again = new Player(a.email(), read(api.post("/auth/login",
                "{\"email\":\"" + a.email() + "\",\"password\":\"correct horse battery\"}"), "$.accessToken"), a.id());
        ok(call(again, "POST", "/sanctuary/enter", null));
        HttpResponse<String> view = ok(call(again, "POST", "/sanctuary/enter", null));
        assertEquals(1, rows(view, a.id()).size(), "one presence after reconnect");
        assertEquals(x, rows(view, a.id()).getFirst().get("x"), "the position is kept");
        assertEquals("1", rows(view, a.id()).getFirst().get("seq"), "seq continues from the server's value");
        ok(move(a, 1, 0, 0));  // a late move from the old connection is stale
        assertEquals(x, rows(ok(call(watcher, "GET", "/sanctuary", null)), a.id()).getFirst().get("x"));
        assertEquals(1, jdbc.sql("SELECT count(*) FROM sanctuary_presence WHERE account_id = ?").param(Long.parseLong(a.id()))
                .query(Long.class).single());

        // Timeout: the presence expires, then a reconnect restores it once, at the spawn point.
        jdbc.sql("UPDATE sanctuary_presence SET seen_at = now() - interval '1 minute' WHERE account_id = ?")
                .param(Long.parseLong(a.id())).update();
        assertTrue(rows(ok(call(watcher, "GET", "/sanctuary", null)), a.id()).isEmpty(), "expired presence is not listed");
        assertTrue(rows(ok(call(a, "GET", "/sanctuary", null)), a.id()).isEmpty(), "polling does not revive an expired presence");
        assertError(move(a, 2, 10, 10), 409, "not_in_sanctuary");
        view = ok(call(a, "POST", "/sanctuary/enter", null));
        assertEquals(1, rows(view, a.id()).size());
        assertEquals("1", rows(view, a.id()).getFirst().get("seq"));

        ok(call(a, "POST", "/sanctuary/leave", null));
        assertTrue(rows(ok(call(watcher, "GET", "/sanctuary", null)), a.id()).isEmpty(), "a player who left is not listed");
    }

    @Test
    void invitationFormsAPartyOfTwoThatEmbarksTogether() {
        Player a = player();
        Player b = player();
        Player c = player();
        for (Player p : List.of(a, b, c)) {
            ok(call(p, "POST", "/sanctuary/enter", null));
        }
        assertError(call(a, "POST", "/sanctuary/invitations", "{\"to\":\"" + a.id() + "\"}"), 400, "invalid_request");
        Player away = player();
        assertError(call(a, "POST", "/sanctuary/invitations", "{\"to\":\"" + away.id() + "\"}"), 409, "player_not_present");

        HttpResponse<String> invited = call(a, "POST", "/sanctuary/invitations", "{\"to\":\"" + b.id() + "\"}");
        assertEquals(201, invited.statusCode(), invited.body());
        String id = read(invited, "$.id");
        List<Map<String, Object>> incoming = read(ok(call(b, "GET", "/sanctuary", null)), "$.invitations[?(@.to == '" + b.id() + "')]");
        assertEquals(id, incoming.getFirst().get("id"), "b sees the invitation");
        String fromC = read(ok(call(c, "POST", "/sanctuary/invitations", "{\"to\":\"" + b.id() + "\"}")), "$.id");

        // Only the invitee accepts or declines, only the inviter cancels; others get 404.
        assertError(call(c, "POST", "/sanctuary/invitations/" + id + "/accept", null), 404, "invitation_not_found");
        assertError(call(a, "POST", "/sanctuary/invitations/" + id + "/accept", null), 404, "invitation_not_found");
        assertError(call(b, "POST", "/sanctuary/invitations/" + id + "/cancel", null), 404, "invitation_not_found");

        String key = UUID.randomUUID().toString();
        HttpResponse<String> accepted = api.post("/sanctuary/invitations/" + id + "/accept", null,
                "Authorization", "Bearer " + b.token(), "Idempotency-Key", key);
        assertEquals(200, accepted.statusCode(), accepted.body());
        HttpResponse<String> retried = api.post("/sanctuary/invitations/" + id + "/accept", null,
                "Authorization", "Bearer " + b.token(), "Idempotency-Key", key);
        assertEquals(accepted.body(), retried.body(), "a retried accept returns the stored reply");
        assertEquals(List.of(a.id(), b.id()), read(accepted, "$.members"));
        assertEquals(a.id(), (String) read(accepted, "$.leader"));
        assertEquals("forming", (String) read(accepted, "$.status"));
        assertError(call(b, "POST", "/sanctuary/invitations/" + id + "/accept", null), 409, "invitation_closed");
        assertError(call(b, "POST", "/sanctuary/invitations/" + fromC + "/accept", null), 409, "invitation_closed");
        assertError(call(c, "POST", "/sanctuary/invitations", "{\"to\":\"" + a.id() + "\"}"), 409, "already_in_party");
        String partyId = read(accepted, "$.id");
        assertEquals(2, jdbc.sql("SELECT count(*) FROM party_members WHERE party_id = ?").param(Long.parseLong(partyId)).query(Long.class).single());

        assertError(call(b, "POST", "/parties/current/embark", null), 403, "not_party_leader");
        HttpResponse<String> embarked = ok(call(a, "POST", "/parties/current/embark", null));
        assertEquals("embarked", (String) read(embarked, "$.status"));
        HttpResponse<String> bView = ok(call(b, "GET", "/sanctuary", null));
        assertEquals("embarked", (String) read(bView, "$.party.status"), "the partner sees the party embark");
        assertTrue(rows(bView, a.id()).isEmpty() && rows(bView, b.id()).isEmpty(), "both left the Sanctuary for the expedition");
        assertTrue(rows(bView, c.id()).size() == 1);
        assertEquals(1, jdbc.sql("SELECT count(*) FROM audit_log WHERE action = 'party.embarked' AND subject = ?")
                .param("party:" + partyId).query(Long.class).single());

        ok(call(b, "POST", "/parties/current/leave", null));
        assertNull(read(ok(call(a, "GET", "/sanctuary", null)), "$.party"), "leaving a party of two disbands it");
        assertError(call(a, "POST", "/parties/current/leave", null), 404, "no_party");
        assertEquals("disbanded", jdbc.sql("SELECT status FROM parties WHERE id = ?").param(Long.parseLong(partyId)).query(String.class).single());
    }

    @Test
    void declineAndCancelCloseAnInvitation() {
        Player a = player();
        Player b = player();
        ok(call(a, "POST", "/sanctuary/enter", null));
        ok(call(b, "POST", "/sanctuary/enter", null));
        String first = read(ok(call(a, "POST", "/sanctuary/invitations", "{\"to\":\"" + b.id() + "\"}")), "$.id");
        String same = read(ok(call(a, "POST", "/sanctuary/invitations", "{\"to\":\"" + b.id() + "\"}")), "$.id");
        assertEquals(first, same, "one pending invitation per pair");
        assertEquals("declined", (String) read(ok(call(b, "POST", "/sanctuary/invitations/" + first + "/decline", null)), "$.status"));
        String second = read(ok(call(a, "POST", "/sanctuary/invitations", "{\"to\":\"" + b.id() + "\"}")), "$.id");
        assertEquals("cancelled", (String) read(ok(call(a, "POST", "/sanctuary/invitations/" + second + "/cancel", null)), "$.status"));
        assertError(call(b, "POST", "/sanctuary/invitations/" + second + "/accept", null), 409, "invitation_closed");
        assertError(api.post("/sanctuary/invitations/" + second + "/cancel", null, "Authorization", "Bearer " + a.token()),
                400, "idempotency_key_required");
        assertError(call(a, "POST", "/parties/current/embark", null), 404, "no_party");
    }
}
