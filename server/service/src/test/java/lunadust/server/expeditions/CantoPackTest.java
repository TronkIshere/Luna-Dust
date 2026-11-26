package lunadust.server.expeditions;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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

/**
 * #104: the deployed canto1 pack (content/cantos/canto_01) is off until an admin activates it. While it is on,
 * {@code /packs/active} lists it and a client must declare it; switching it off lifts the requirement. Every switch is
 * kept, and each error case returns a documented code.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestDatabase.class)
class CantoPackTest {

    static final Map<String, Object> VERSIONS = Map.of("contract", "v2", "rules", "p3", "content", "p3");

    @Value("${local.server.port}") int port;
    @Autowired AdminGrant grant;
    @Autowired JdbcClient jdbc;

    private String token(ApiClient api, boolean admin) {
        String email = UUID.randomUUID() + "@example.test";
        HttpResponse<String> signUp = api.signUp(email);
        if (!admin) {
            return read(signUp, "$.accessToken");
        }
        grant.grant(email);  // the role is read at login
        return read(api.post("/auth/login", "{\"email\":\"" + email + "\",\"password\":\"correct horse battery\"}"), "$.accessToken");
    }

    private HttpResponse<String> start(ApiClient api, String token, String session, String packs) {
        String envelope = ContentJson.write(Map.of("type", "command_request", "request_id", session, "session_id", session,
                "versions", VERSIONS, "expected_revision", 0, "idempotency_key", session,
                "command", Map.of("type", "start_run", "scenario_id", "expedition",
                        "party_roles", List.of("knight", "rogue", "barber_surgeon", "dustreader"))));
        return api.post("/expeditions/" + session + "/commands", "{\"seq\":1,\"command\":" + envelope + "}",
                "Authorization", "Bearer " + token, "X-Content-Packs", packs);
    }

    @Test
    void cantoPackSwitchesOnAndOffAndGatesClientsOnlyWhileOn() {
        ApiClient api = new ApiClient(port);
        String admin = token(api, true);
        String auth = "Bearer " + admin;
        long firstRow = jdbc.sql("SELECT coalesce(max(id), 0) FROM canto_pack_switches").query(Long.class).single();
        HttpResponse<String> before = api.call("GET", "/packs/active", null, "Authorization", auth);
        assertFalse(before.body().contains("canto1"), "deployed but not active: " + before.body());

        // Error cases, each with its documented code.
        assertEquals("pack_not_found", (String) read(api.post("/admin/packs/canto9/activate", "{\"version\":1}", "Authorization", auth), "$.code"));
        assertEquals("pack_version_not_found", (String) read(api.post("/admin/packs/canto1/activate", "{\"version\":2}", "Authorization", auth), "$.code"));
        assertEquals("invalid_request", (String) read(api.post("/admin/packs/canto1/activate", "{}", "Authorization", auth), "$.code"));
        assertEquals("pack_not_active", (String) read(api.post("/admin/packs/canto1/deactivate", "", "Authorization", auth), "$.code"));
        assertEquals("core_pack_required", (String) read(api.post("/admin/packs/core/deactivate", "", "Authorization", auth), "$.code"));
        HttpResponse<String> player = api.post("/admin/packs/canto1/activate", "{\"version\":1}", "Authorization", "Bearer " + token(api, false));
        assertEquals(403, player.statusCode(), "only admins switch packs");

        // On: listed, and a client without canto1 is told exactly which packs to install.
        HttpResponse<String> on = api.post("/admin/packs/canto1/activate", "{\"version\":1}", "Authorization", auth);
        assertEquals(200, on.statusCode(), on.body());
        assertEquals("1", (String) read(on, "$.canto1.version"));
        assertEquals(200, api.post("/admin/packs/canto1/activate", "{\"version\":1}", "Authorization", auth).statusCode(), "re-activating is a no-op");
        String user = token(api, false);
        HttpResponse<String> old = start(api, user, "c1", "core=1");
        assertEquals(426, old.statusCode());
        assertEquals("update_required", (String) read(old, "$.code"));
        assertEquals("1", (String) read(old, "$.required.canto1"));
        assertEquals(200, start(api, user, "c1", "core=1,canto1=1").statusCode());

        // Off: no longer listed or required.
        HttpResponse<String> off = api.post("/admin/packs/canto1/deactivate", "", "Authorization", auth);
        assertEquals(200, off.statusCode(), off.body());
        assertFalse(off.body().contains("canto1"));
        String other = token(api, false);
        assertEquals(200, start(api, other, "d1", "core=1").statusCode());

        // History is append-only: on, off (the no-op re-activation wrote nothing).
        assertEquals(java.util.Arrays.asList(1, null), jdbc.sql("SELECT version FROM canto_pack_switches WHERE pack = 'canto1' AND id > ? ORDER BY id").param(firstRow)
                .query((rs, n) -> { int v = rs.getInt(1); return rs.wasNull() ? null : v; }).list());
    }

    @Test
    void packNeedingANewerCoreIsRefused(@org.junit.jupiter.api.io.TempDir java.nio.file.Path root) throws Exception {
        java.nio.file.Path dir = java.nio.file.Files.createDirectories(root.resolve("content/cantos/canto_09"));
        java.nio.file.Files.writeString(dir.resolve("manifest.json"),
                "{\"format\":\"pack-manifest-v1\",\"pack\":\"canto9\",\"version\":1,\"requires\":{\"core\":2},\"deprecated\":{}}");
        CantoPacks packs = new CantoPacks(jdbc, root.toString());
        var refused = org.junit.jupiter.api.Assertions.assertThrows(lunadust.server.web.ApiException.class, () -> packs.activate("canto9", 1, 0, 1));
        assertEquals("pack_requires_newer", refused.code());
    }
}
