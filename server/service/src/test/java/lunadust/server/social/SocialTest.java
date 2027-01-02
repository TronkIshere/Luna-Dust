package lunadust.server.social;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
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

/** #505: friends, the story-map presence, names in the Sanctuary and inviting a friend who is elsewhere. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestDatabase.class)
class SocialTest {

    @Value("${local.server.port}") int port;
    @Autowired JdbcClient jdbc;
    @Autowired SanctuaryChat chat;
    ApiClient api;

    record Player(String id, String token, String name) {}

    @BeforeEach
    void client() {
        api = new ApiClient(port);
    }

    private Player player(String prefix) {
        String tag = UUID.randomUUID().toString().substring(0, 8);
        String name = prefix + " " + tag;
        HttpResponse<String> login = api.signUpPlayer(tag + "@example.test", name);
        assertEquals(200, login.statusCode(), login.body());
        return new Player(read(login, "$.accountId"), read(login, "$.accessToken"), name);
    }

    private HttpResponse<String> call(Player p, String method, String path, String body) {
        return api.call(method, path, body, "Authorization", "Bearer " + p.token(), "Idempotency-Key", UUID.randomUUID().toString());
    }

    private HttpResponse<String> ok(HttpResponse<String> response) {
        assertTrue(response.statusCode() < 300, response.statusCode() + " " + response.body());
        return response;
    }

    private static void assertError(HttpResponse<String> response, int status, String code) {
        assertEquals(status, response.statusCode(), response.body());
        assertEquals(code, (String) read(response, "$.code"));
    }

    private HttpResponse<String> befriend(Player from, Player to) {
        return call(from, "POST", "/social/v1/friends", "{\"account\":\"" + to.id() + "\"}");
    }

    @Test
    void chatCleanupKeepsRecentAndReportedMessages() {
        Player a = player("Chi");
        Player b = player("Dung");
        String[] ids = new String[3];
        for (int i = 0; i < ids.length; i++)
            ids[i] = read(ok(call(a, "POST", "/social/v1/chat", "{\"channel\":\"world\",\"body\":\"line " + i + "\"}")), "$.id");
        ok(call(b, "POST", "/social/v1/chat/moderation", "{\"action\":\"report\",\"message\":" + ids[1] + "}"));
        jdbc.sql("UPDATE sanctuary_messages SET sent_at = now() - interval '8 days' WHERE id IN (?, ?)")
                .params(Long.parseLong(ids[0]), Long.parseLong(ids[1])).update();
        assertEquals(1, chat.removeExpired());
        assertEquals(List.of(ids[1], ids[2]), jdbc.sql("SELECT id::text FROM sanctuary_messages WHERE sender = ? ORDER BY id")
                .param(Long.parseLong(a.id())).query(String.class).list());
    }

    @Test
    void searchRequestAcceptAndRemove() {
        Player a = player("Ana");
        Player b = player("Bao");
        List<Map<String, Object>> found = read(ok(call(a, "GET", "/social/v1/players?q=" + b.name().substring(0, 6).replace(" ", "%20"), null)),
                "$.players");
        assertTrue(found.stream().anyMatch(p -> p.get("account").equals(b.id()) && p.get("relation").equals("none")), found.toString());
        assertError(call(a, "GET", "/social/v1/players?q=x", null), 400, "invalid_request");
        assertError(call(a, "POST", "/social/v1/friends", "{\"account\":\"" + a.id() + "\"}"), 400, "invalid_request");

        assertEquals("outgoing", (String) read(ok(befriend(a, b)), "$.relation"));
        assertEquals("outgoing", (String) read(ok(befriend(a, b)), "$.relation"), "a repeated request changes nothing");
        assertEquals(b.id(), (String) read(ok(call(a, "GET", "/social/v1/friends", null)), "$.outgoing[0].account"));
        assertEquals(a.name(), (String) read(ok(call(b, "GET", "/social/v1/friends", null)), "$.incoming[0].name"));
        // Only the receiver accepts; a request back from b accepts too.
        assertError(call(a, "POST", "/social/v1/friends/" + b.id() + "/accept", null), 404, "friend_request_not_found");
        assertEquals("friend", (String) read(ok(befriend(b, a)), "$.relation"));
        HttpResponse<String> list = ok(call(a, "GET", "/social/v1/friends", null));
        assertEquals(b.name(), (String) read(list, "$.friends[0].name"));
        assertEquals("offline", (String) read(list, "$.friends[0].where"));

        ok(call(b, "POST", "/sanctuary/enter", null));
        assertEquals("sanctuary", (String) read(ok(call(a, "GET", "/social/v1/friends", null)), "$.friends[0].where"));
        ok(call(b, "POST", "/sanctuary/leave", null));

        ok(call(a, "POST", "/social/v1/friends/" + b.id() + "/remove", null));
        assertEquals(0, ((List<?>) read(ok(call(b, "GET", "/social/v1/friends", null)), "$.friends")).size());
        assertError(call(a, "POST", "/social/v1/friends/" + b.id() + "/remove", null), 404, "friend_request_not_found");

        Player c = player("Cam");
        ok(befriend(a, c));
        ok(call(c, "POST", "/social/v1/friends/" + a.id() + "/decline", null));
        ok(befriend(a, c));
        ok(call(a, "POST", "/social/v1/friends/" + c.id() + "/cancel", null));
        assertEquals(0, ((List<?>) read(ok(call(c, "GET", "/social/v1/friends", null)), "$.incoming")).size());
    }

    @Test
    void playersOnTheSameMapZoneSeeEachOther() {
        Player a = player("Map");
        Player b = player("Map");
        String zone = "canto1:z0_test_" + a.id();
        ok(call(a, "POST", "/world/v1/presence", "{\"zone\":\"" + zone + "\",\"seq\":1,\"x\":10,\"y\":20}"));
        HttpResponse<String> seen = ok(call(b, "POST", "/world/v1/presence", "{\"zone\":\"" + zone + "\",\"seq\":1,\"x\":30,\"y\":40}"));
        assertEquals(a.id(), (String) read(seen, "$.players[0].account"));
        assertEquals(a.name(), (String) read(seen, "$.players[0].name"));
        assertEquals(10, (int) read(seen, "$.players[0].x"));
        // An older seq does not move a; a newer one does.
        ok(call(a, "POST", "/world/v1/presence", "{\"zone\":\"" + zone + "\",\"seq\":1,\"x\":99,\"y\":99}"));
        assertEquals(10, (int) read(ok(call(b, "POST", "/world/v1/presence", "{\"zone\":\"" + zone + "\",\"seq\":2,\"x\":30,\"y\":40}")), "$.players[0].x"));
        ok(call(a, "POST", "/world/v1/presence", "{\"zone\":\"" + zone + "\",\"seq\":2,\"x\":50,\"y\":60}"));
        assertEquals(50, (int) read(ok(call(b, "POST", "/world/v1/presence", "{\"zone\":\"" + zone + "\",\"seq\":3,\"x\":30,\"y\":40}")), "$.players[0].x"));
        // Another zone, or leaving, takes a out of b's view.
        ok(call(a, "DELETE", "/world/v1/presence", null));
        assertEquals(0, ((List<?>) read(ok(call(b, "POST", "/world/v1/presence", "{\"zone\":\"" + zone + "\",\"seq\":4,\"x\":30,\"y\":40}")), "$.players")).size());
        assertError(call(a, "POST", "/world/v1/presence", "{\"zone\":\"Bad Zone\",\"seq\":1,\"x\":1,\"y\":1}"), 400, "invalid_request");
        assertError(call(a, "POST", "/world/v1/presence", "{\"zone\":\"" + zone + "\",\"seq\":1,\"x\":-1,\"y\":1}"), 400, "invalid_request");
    }

    @Test
    void theSanctuaryNamesPlayersAndAFriendCanBeInvitedFromAnywhere() {
        Player a = player("Lead");
        Player b = player("Mate");
        Player stranger = player("Far");
        ok(call(a, "POST", "/sanctuary/enter", null));
        // Someone who is not in the Sanctuary and not a friend cannot be invited.
        assertError(call(a, "POST", "/sanctuary/invitations", "{\"to\":\"" + stranger.id() + "\"}"), 409, "player_not_present");
        ok(befriend(a, b));
        ok(befriend(b, a));
        HttpResponse<String> invited = ok(call(a, "POST", "/sanctuary/invitations", "{\"to\":\"" + b.id() + "\"}"));
        String invitation = read(invited, "$.id");
        HttpResponse<String> friends = ok(call(b, "GET", "/social/v1/friends", null));
        assertEquals(invitation, (String) read(friends, "$.invitations[0].id"));
        assertEquals(a.name(), (String) read(friends, "$.invitations[0].name"));
        // Accepting needs b in the Sanctuary.
        assertError(call(b, "POST", "/sanctuary/invitations/" + invitation + "/accept", null), 409, "not_in_sanctuary");
        HttpResponse<String> entered = ok(call(b, "POST", "/sanctuary/enter", null));
        List<Map<String, Object>> players = read(entered, "$.players");
        Map<String, Object> lead = players.stream().filter(p -> p.get("account").equals(a.id())).findFirst().orElseThrow();
        assertEquals(a.name(), lead.get("name"));
        assertEquals(true, lead.get("friend"));
        assertEquals(a.name(), (String) read(entered, "$.invitations[0].from_name"));
        ok(call(b, "POST", "/sanctuary/invitations/" + invitation + "/accept", null));
        assertEquals(2, ((List<?>) read(ok(call(a, "GET", "/sanctuary", null)), "$.party.members")).size());
    }
}
