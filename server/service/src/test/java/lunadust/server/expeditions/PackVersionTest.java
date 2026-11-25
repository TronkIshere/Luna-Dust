package lunadust.server.expeditions;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import lunadust.content.ContentJson;
import lunadust.server.ApiClient;
import lunadust.server.TestDatabase;
import lunadust.server.audit.AdminGrant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * IP-4a (#97): pack v2 is archived beside the deployed v1 (knight_sword damage changes). Activation gates older
 * clients, an active expedition stays pinned to v1, the company moves to v2 between expeditions with its roster,
 * and the log replays across the version change.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestDatabase.class)
class PackVersionTest {

    static final Path ARCHIVE = archiveWithVersion2();
    static final Map<String, Object> VERSIONS = Map.of("contract", "v2", "rules", "p3", "content", "p3");

    @DynamicPropertySource
    static void archive(DynamicPropertyRegistry registry) {
        registry.add("luna.content-archive", ARCHIVE::toString);
    }

    @Value("${local.server.port}") int port;
    @Autowired Expeditions expeditions;
    @Autowired AdminGrant grant;
    @Autowired JdbcClient jdbc;

    /** Copies the deployed pack and makes it core v2 with a different knight_sword. */
    static Path archiveWithVersion2() {
        try {
            Path repo = Path.of("../..").toRealPath();
            Path v2 = Files.createTempDirectory("luna-archive").resolve("core").resolve("v2");
            for (String dir : List.of("content/p3", "content/v1", "contracts/v2")) {
                Files.createDirectories(v2.resolve(dir));
                try (Stream<Path> files = Files.list(repo.resolve(dir))) {
                    for (Path file : files.filter(Files::isRegularFile).toList()) {
                        Files.copy(file, v2.resolve(dir).resolve(file.getFileName()));
                    }
                }
            }
            Files.writeString(v2.resolve("content/manifest.json"),
                    "{\"format\":\"pack-manifest-v1\",\"pack\":\"core\",\"version\":2,\"requires\":{},\"deprecated\":{}}");
            Path characters = v2.resolve("content/p3/characters.json");
            String original = Files.readString(characters);
            String changed = original.replace("\"id\": \"knight_sword\", \"slot\": \"weapon\", \"classes\": [\"knight\"], \"damage\": [6, 11]",
                    "\"id\": \"knight_sword\", \"slot\": \"weapon\", \"classes\": [\"knight\"], \"damage\": [7, 12]");
            if (changed.equals(original)) {
                // Formatting differs from the expected literal: change the first [6, 11] damage, which is knight_sword's.
                changed = original.replaceFirst("\\[\\s*6\\s*,\\s*11\\s*]", "[7, 12]");
            }
            if (changed.equals(original)) {
                throw new IllegalStateException("could not change knight_sword in the test pack");
            }
            Files.writeString(characters, changed);
            return v2.getParent().getParent();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    record Player(ApiClient api, String token, long account) {
        HttpResponse<String> command(String session, long seq, long revision, String key, Map<String, Object> action, String packs) {
            String envelope = ContentJson.write(Map.of("type", "command_request", "request_id", key, "session_id", session,
                    "versions", VERSIONS, "expected_revision", revision, "idempotency_key", key, "command", action));
            return api.post("/expeditions/" + session + "/commands", "{\"seq\":" + seq + ",\"command\":" + envelope + "}",
                    "Authorization", "Bearer " + token, "X-Content-Packs", packs);
        }

        List<?> roster(String session) {
            HttpResponse<String> view = api.post("/expeditions/queries", ContentJson.write(Map.of("type", "query_request",
                    "request_id", "s", "session_id", session, "versions", VERSIONS, "query", Map.of("type", "get_sanctuary"))),
                    "Authorization", "Bearer " + token);
            return ((List<?>) read(view, "$.view.roster")).stream().map(member -> ((Map<?, ?>) member).get("id")).toList();
        }
    }

    private Player player() {
        ApiClient api = new ApiClient(port);
        HttpResponse<String> login = api.signUp(UUID.randomUUID() + "@example.test");
        return new Player(api, read(login, "$.accessToken"), Long.parseLong(read(login, "$.accountId")));
    }

    private List<Integer> versions(long account) {
        return jdbc.sql("SELECT (command->>'pack_version')::int FROM command_log WHERE resource_type = 'expedition' AND resource_id = ? ORDER BY seq")
                .param(Long.toString(account)).query(Integer.class).list();
    }

    private static Map<String, Object> start() {
        return Map.of("type", "start_run", "scenario_id", "expedition", "party_roles", List.of("knight", "rogue", "barber_surgeon", "dustreader"));
    }

    @Test
    void activationGatesOldClientsPinsRunningExpeditionsAndMigratesCompanies() {
        Player running = player();
        Player resting = player();
        assertEquals(200, running.command("a1", 1, 0, "a1", start(), "core=1").statusCode());
        assertEquals(200, resting.command("b1", 1, 0, "b1", start(), "core=1").statusCode());
        assertEquals(200, resting.command("b1", 2, 1, "b1r", Map.of("type", "desperate_retreat"), "core=1").statusCode());
        List<?> rosterBefore = resting.roster("b1");

        String adminEmail = UUID.randomUUID() + "@example.test";
        ApiClient adminApi = new ApiClient(port);
        adminApi.signUp(adminEmail);
        grant.grant(adminEmail);
        String admin = read(adminApi.post("/auth/login", "{\"email\":\"" + adminEmail + "\",\"password\":\"correct horse battery\"}"), "$.accessToken");
        HttpResponse<String> activated = adminApi.post("/admin/packs/core/activate", "{\"version\":2}", "Authorization", "Bearer " + admin);
        assertEquals(200, activated.statusCode(), activated.body());
        assertEquals("2", (String) read(adminApi.call("GET", "/packs/active", null, "Authorization", "Bearer " + admin), "$.core.version"));
        assertEquals("version_not_newer", (String) read(adminApi.post("/admin/packs/core/activate", "{\"version\":1}",
                "Authorization", "Bearer " + admin), "$.code"));
        assertEquals("pack_version_not_found", (String) read(adminApi.post("/admin/packs/core/activate", "{\"version\":9}",
                "Authorization", "Bearer " + admin), "$.code"));

        // AC 1: a client with the old pack is told to update; with the active pack it plays.
        HttpResponse<String> old = resting.command("b2", 3, 2, "b2", start(), "core=1");
        assertEquals(426, old.statusCode());
        assertEquals("update_required", (String) read(old, "$.code"));
        assertEquals("2", (String) read(old, "$.required.core"));
        assertEquals(200, resting.command("b2", 3, 2, "b2", start(), "core=2").statusCode());
        assertEquals(rosterBefore, resting.roster("b2"), "the company's characters load after the move to v2");

        // The expedition embarked on v1 stays on v1 until it ends; the next one uses v2.
        assertEquals(200, running.command("a1", 2, 1, "a1r", Map.of("type", "desperate_retreat"), "core=2").statusCode());
        assertEquals(200, running.command("a2", 3, 2, "a2", start(), "core=2").statusCode());
        assertEquals(List.of(1, 1, 2), versions(running.account()), "pinned while running, migrated after");
        assertEquals(List.of(1, 1, 2), versions(resting.account()), "migrated between expeditions");

        // AC 2: after a restart the log replays across the version change without divergence.
        expeditions.evict(running.account());
        expeditions.evict(resting.account());
        assertEquals(rosterBefore, resting.roster("b2"));
        assertTrue(running.roster("a2").size() >= 4);
        assertEquals(200, resting.command("b2", 4, 3, "b2r", Map.of("type", "desperate_retreat"), "core=2").statusCode());
    }
}
