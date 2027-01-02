package lunadust.server.audit;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.UUID;
import lunadust.server.ApiClient;
import lunadust.server.TestDatabase;
import lunadust.server.web.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestDatabase.class)
class AuditTest {

    @Value("${local.server.port}") int port;
    @Autowired JdbcClient jdbc;
    @Autowired AdminGrant grant;
    @Autowired @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping mappings;
    ApiClient api;

    @BeforeEach
    void client() {
        api = new ApiClient(port);
    }

    /** Signs up, grants admin from the "CLI", and logs in again so the token carries the role. */
    private String adminToken() {
        String email = UUID.randomUUID() + "@example.test";
        api.signUp(email);
        grant.grant(email);
        return read(api.post("/auth/login", "{\"email\":\"" + email + "\",\"password\":\"correct horse battery\"}"), "$.accessToken");
    }

    private List<String> adminPaths() {
        return mappings.getHandlerMethods().entrySet().stream()
                .filter(e -> e.getValue().getBeanType().getPackageName().startsWith("lunadust"))
                .map(java.util.Map.Entry::getKey)
                .flatMap(info -> info.getPatternValues().stream())
                .filter(path -> path.startsWith("/admin/"))
                .sorted().toList();
    }

    @Test
    void everyAdminEndpointWritesAnAuditRecord() {
        // path pattern -> {method, concrete path, body}
        java.util.Map<String, String[]> calls = java.util.Map.of(
                "/admin/audit", new String[] {"GET", "/admin/audit", null},
                "/admin/ledger/reconciliation", new String[] {"GET", "/admin/ledger/reconciliation", null},
                "/admin/market/v1/daily", new String[] {"GET", "/admin/market/v1/daily?day=2026-12-01", null},
                "/admin/orders/v1/metrics", new String[] {"GET", "/admin/orders/v1/metrics?days=14", null},
                "/admin/packs/{pack}/activate", new String[] {"POST", "/admin/packs/core/activate", "{\"version\":1}"},
                "/admin/packs/{pack}/deactivate", new String[] {"POST", "/admin/packs/canto1/deactivate", ""},
                "/admin/world", new String[] {"GET", "/admin/world", null},
                "/admin/world/events/{route}", new String[] {"POST", "/admin/world/events/canto1:root_mother", "{\"stopped\":false}"},
                "/admin/world/regions/{region}/modifier", new String[] {"POST", "/admin/world/regions/ruins/modifier", "{\"modifier\":null}"});
        assertEquals(calls.keySet().stream().sorted().toList(), adminPaths(), "update this test when adding admin endpoints");
        String token = adminToken();
        api.call("POST", "/admin/packs/canto1/activate", "{\"version\":1}", "Authorization", "Bearer " + token);  // so deactivate succeeds
        for (String[] call : calls.values()) {
            String subject = call[0] + " " + java.net.URI.create(call[1]).getPath();
            long before = jdbc.sql("SELECT count(*) FROM audit_log WHERE action = 'admin.request' AND subject = ?")
                    .param(subject).query(Long.class).single();
            HttpResponse<String> response = api.call(call[0], call[1], call[2], "Authorization", "Bearer " + token);
            assertEquals(200, response.statusCode(), subject + " " + response.body());
            assertEquals(before + 1, jdbc.sql("SELECT count(*) FROM audit_log WHERE action = 'admin.request' AND subject = ?")
                    .param(subject).query(Long.class).single(), subject);
        }
        HttpResponse<String> reconciliation = api.call("GET", "/admin/ledger/reconciliation", null, "Authorization", "Bearer " + token);
        assertEquals(0, ((Number) read(reconciliation, "$.count")).intValue());
    }

    @Test
    void adminEndpointsRequireTheAdminRole() {
        String player = read(api.signUp(UUID.randomUUID() + "@example.test"), "$.accessToken");
        HttpResponse<String> response = api.call("GET", "/admin/audit", null, "Authorization", "Bearer " + player);
        assertEquals(403, response.statusCode());
        assertEquals("forbidden", (String) read(response, "$.code"));
        assertEquals(401, api.call("GET", "/admin/audit", null).statusCode());
    }

    @Test
    void theApplicationRoleCannotUpdateOrDeleteAuditRows() {
        api.signUp(UUID.randomUUID() + "@example.test");  // guarantees at least one audit row
        for (String sql : List.of("UPDATE audit_log SET action = 'tampered'", "DELETE FROM audit_log", "TRUNCATE audit_log")) {
            DataAccessException e = assertThrows(DataAccessException.class, () -> jdbc.sql(sql).update(), sql);
            assertTrue(e.getMessage().contains("is not allowed"), e.getMessage());
        }
        assertFalse(jdbc.sql("SELECT count(*) FROM audit_log WHERE action = 'tampered'").query(Long.class).single() > 0);
    }

    @Test
    void identityEventsAndGrantsAreAudited() {
        String email = UUID.randomUUID() + "@example.test";
        String accountId = read(api.signUp(email), "$.accountId");
        api.post("/auth/login", "{\"email\":\"" + email + "\",\"password\":\"wrong password!!\"}");
        grant.grant(email);
        grant.grant(email);  // idempotent: the role is added once
        List<String> actions = jdbc.sql("SELECT action FROM audit_log WHERE subject = ? ORDER BY id")
                .param("account:" + accountId).query(String.class).list();
        assertEquals(List.of("account.registered", "auth.login", "auth.login_failed", "admin.granted", "admin.granted"), actions);
        assertEquals(1, jdbc.sql("SELECT cardinality(roles) FROM accounts WHERE id = ?").param(Long.parseLong(accountId)).query(Integer.class).single());
        assertEquals("account_not_found", assertThrows(ApiException.class, () -> grant.grant("nobody@example.test")).code());
    }
}
