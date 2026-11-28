package lunadust.server.sanctuary;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.http.HttpResponse;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import lunadust.content.ContentJson;
import lunadust.server.ApiClient;
import lunadust.server.TestDatabase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestDatabase.class)
class GuildProfileApiTest {
    private static final String PATH = "/sanctuary/guild";
    @Value("${local.server.port}") int port;
    @Autowired JdbcClient jdbc;

    @Test
    void uniqueVietnameseNamesAndRenamesUseTheAuthoritativeAccount() {
        var api = new ApiClient(port);
        String first = player(api);
        String second = player(api);
        assertEquals(401, api.call("GET", PATH, null).statusCode());
        assertEquals(false, read(current(api, first), "$.named"));
        assertEquals("guild_name_length", read(put(api, first, "  ", "royal", key()), "$.code"));
        assertEquals("guild_name_length", read(put(api, first, "💠".repeat(25), "royal", key()), "$.code"));
        assertEquals("guild_name_filtered", read(put(api, first, "Hội Địt Mẹ", "royal", key()), "$.code"));
        assertEquals("guild_name_filtered", read(put(api, first, "Fuck Club", "royal", key()), "$.code"));
        assertEquals("guild_emblem_invalid", read(put(api, first, "Hội Mây", "unknown", key()), "$.code"));

        String oneKey = key();
        String twoKey = key();
        String decomposed = java.text.Normalizer.normalize("  Hội   Mây ", java.text.Normalizer.Form.NFD);
        var concurrent = CompletableFuture.supplyAsync(() -> put(api, first, decomposed, "royal", oneKey));
        var upper = put(api, second, "HỘI MÂY", "royal", twoKey);
        var lower = concurrent.join();
        boolean firstWon = lower.statusCode() == 200;
        var winner = firstWon ? lower : upper;
        var loser = firstWon ? upper : lower;
        String owner = firstWon ? first : second;
        String other = firstWon ? second : first;
        assertEquals(200, winner.statusCode());
        assertEquals(409, loser.statusCode());
        assertEquals("guild_name_taken", read(loser, "$.code"));
        assertEquals(winner.body(), firstWon ? put(api, first, decomposed, "royal", oneKey).body()
                : put(api, second, "HỘI MÂY", "royal", twoKey).body());
        assertEquals((String) read(winner, "$.name"), read(current(api, owner), "$.name"));
        assertEquals(false, read(current(api, other), "$.named"));

        assertEquals(200, put(api, owner, "Hội Trăng", "fishfolk", key()).statusCode());
        assertEquals(200, put(api, owner, "Hội Trăng", "mine_brothers", key()).statusCode());
        assertEquals("guild_rename_cooldown", read(put(api, owner, "Hội Bụi", "church", key()), "$.code"));
        jdbc.sql("UPDATE guild_profiles SET last_rename = clock_timestamp() - interval '24 hours' WHERE display_name = ?")
                .param("Hội Trăng").update();
        var rename = CompletableFuture.supplyAsync(() -> put(api, owner, "Hội Bụi", "church", key()));
        var concurrentRename = put(api, owner, "Hội Sương", "ancients", key());
        var firstRename = rename.join();
        boolean firstRenamed = firstRename.statusCode() == 200;
        var acceptedRename = firstRenamed ? firstRename : concurrentRename;
        var rejectedRename = firstRenamed ? concurrentRename : firstRename;
        assertEquals(200, acceptedRename.statusCode());
        assertEquals(409, rejectedRename.statusCode());
        assertEquals("guild_rename_cooldown", read(rejectedRename, "$.code"));
        assertEquals((String) read(acceptedRename, "$.emblem"), read(current(api, owner), "$.emblem"));
    }

    private static HttpResponse<String> current(ApiClient api, String token) {
        return api.call("GET", PATH, null, "Authorization", "Bearer " + token);
    }

    private static HttpResponse<String> put(ApiClient api, String token, String name, String emblem, String key) {
        return api.call("PUT", PATH, ContentJson.write(Map.of("name", name, "emblem", emblem)),
                "Authorization", "Bearer " + token, "Idempotency-Key", key);
    }

    private static String player(ApiClient api) {
        return read(api.signUp("guild-" + key() + "@example.test"), "$.accessToken");
    }

    private static String key() { return UUID.randomUUID().toString(); }
}
