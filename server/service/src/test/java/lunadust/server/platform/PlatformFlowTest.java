package lunadust.server.platform;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import lunadust.server.ApiClient;
import lunadust.server.TestDatabase;
import lunadust.server.audit.AuditLog;
import lunadust.server.economy.Ledger;
import lunadust.server.persistence.Idempotency;
import lunadust.server.persistence.StoredResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * P5-INT-01 (#88): the generic platform end to end over HTTP and real PostgreSQL. A test-only command runs
 * login → idempotent command → ledger transaction → audit, under duplicate, concurrent and crash injection.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import({TestDatabase.class, PlatformFlowTest.PlatformCommand.class})
class PlatformFlowTest {

    /** Credits 10 minor units to the caller once per Idempotency-Key. {@code X-Inject-Crash} aborts before commit. */
    @TestConfiguration(proxyBeanMethods = false)
    @RestController
    static class PlatformCommand {

        private final Idempotency idempotency;
        private final Ledger ledger;
        private final AuditLog audit;

        PlatformCommand(Idempotency idempotency, Ledger ledger, AuditLog audit) {
            this.idempotency = idempotency;
            this.ledger = ledger;
            this.audit = audit;
        }

        @PostMapping("/test/platform-command")
        ResponseEntity<String> run(@AuthenticationPrincipal Jwt token, @RequestHeader(value = "Idempotency-Key", required = false) String key,
                                   @RequestHeader(value = "X-Inject-Crash", required = false) String crash, @RequestBody String body) {
            long account = Long.parseLong(token.getSubject());
            StoredResponse response = idempotency.execute(account, "test.platform", key, Integer.toHexString(body.hashCode()), () -> {
                long system = ledger.open("system:platform-test", "system", null);
                long player = ledger.open("player:" + account, "player", account);
                long tx = ledger.post("platform:" + account + ":" + key, "platform test", List.of(
                        new Ledger.Leg(system, -10), new Ledger.Leg(player, 10)));
                audit.record(account, "test.platform_command", "account:" + account, "{\"transaction\":\"" + tx + "\"}");
                if (crash != null) {
                    throw new IllegalStateException("injected crash after the ledger write, before commit");
                }
                return new StoredResponse(200, "{\"transactionId\":\"" + tx + "\",\"balance\":\"" + ledger.balance(player) + "\"}");
            });
            return ResponseEntity.status(response.status()).contentType(MediaType.APPLICATION_JSON).body(response.body());
        }
    }

    @Value("${local.server.port}") int port;
    @Autowired JdbcClient jdbc;
    @Autowired Ledger ledger;
    ApiClient api;
    String accountId;
    String token;

    @BeforeEach
    void logIn() {
        api = new ApiClient(port);
        HttpResponse<String> login = api.signUp(UUID.randomUUID() + "@example.test");
        accountId = read(login, "$.accountId");
        token = read(login, "$.accessToken");
    }

    private HttpResponse<String> command(String key, String... extraHeaders) {
        String[] headers = new String[4 + extraHeaders.length];
        headers[0] = "Authorization";
        headers[1] = "Bearer " + token;
        headers[2] = "Idempotency-Key";
        headers[3] = key;
        System.arraycopy(extraHeaders, 0, headers, 4, extraHeaders.length);
        return api.post("/test/platform-command", "{\"op\":\"credit\"}", headers);
    }

    private long transactions() {
        return jdbc.sql("SELECT count(*) FROM ledger_transactions WHERE idempotency_key LIKE ?")
                .param("platform:" + accountId + ":%").query(Long.class).single();
    }

    private long playerBalance() {
        return jdbc.sql("SELECT balance FROM ledger_accounts WHERE code = ?").param("player:" + accountId)
                .query(Long.class).optional().orElse(0L);
    }

    @Test
    void theFlowRunsEndToEndAndEveryStepIsAudited() {
        HttpResponse<String> response = command("first");
        assertEquals(200, response.statusCode(), response.body());
        assertEquals("10", (String) read(response, "$.balance"));
        String tx = read(response, "$.transactionId");
        List<String> steps = jdbc.sql("SELECT action || coalesce(' ' || (details->>'transaction'), '') FROM audit_log WHERE subject = ? ORDER BY id")
                .param("account:" + accountId).query(String.class).list();
        assertEquals(List.of("account.registered", "auth.login", "test.platform_command " + tx), steps);
        assertEquals(1, jdbc.sql("SELECT count(*) FROM idempotency_records WHERE account_id = ? AND response_status = 200")
                .param(Long.parseLong(accountId)).query(Long.class).single());
    }

    @Test
    void injectedCrashesAndDuplicatesCauseNoDuplicateLedgerEffects() throws Exception {
        int runs = 100;
        for (int run = 0; run < runs; run++) {
            String key = "run-" + run;
            switch (run % 4) {
                case 0 -> { command(key); command(key); }  // retry after a lost response
                case 1 -> {
                    CompletableFuture<HttpResponse<String>> a = CompletableFuture.supplyAsync(() -> command(key));
                    CompletableFuture<HttpResponse<String>> b = CompletableFuture.supplyAsync(() -> command(key));
                    assertEquals(a.get().body(), b.get().body(), "concurrent duplicates get the same stored response");
                }
                case 2 -> {
                    HttpResponse<String> crashed = command(key, "X-Inject-Crash", "1");
                    assertEquals(500, crashed.statusCode());
                    assertEquals("internal_error", (String) read(crashed, "$.code"));
                    assertEquals(Boolean.TRUE, (Boolean) read(crashed, "$.retryable"));
                    assertEquals(200, command(key).statusCode());  // the client retries with the same key
                }
                default -> assertEquals(command(key).body(), command(key).body());
            }
        }
        assertEquals(runs, transactions(), "exactly one ledger transaction per key");
        assertEquals(10L * runs, playerBalance());
        assertEquals(runs, jdbc.sql("SELECT count(*) FROM audit_log WHERE subject = ? AND action = 'test.platform_command'")
                .param("account:" + accountId).query(Long.class).single(), "crashed attempts leave no audit or ledger trace");
        assertEquals(List.of(), ledger.reconcile());
    }

    @Test
    void theFlowRejectsMissingCredentialsAndKeys() {
        HttpResponse<String> anonymous = api.post("/test/platform-command", "{}");
        assertEquals(401, anonymous.statusCode());
        HttpResponse<String> noKey = api.post("/test/platform-command", "{}", "Authorization", "Bearer " + token);
        assertEquals(400, noKey.statusCode());
        assertEquals("idempotency_key_required", (String) read(noKey, "$.code"));
        HttpResponse<String> reused = api.post("/test/platform-command", "{\"op\":\"other\"}", "Authorization", "Bearer " + token,
                "Idempotency-Key", "shared");
        assertEquals(200, reused.statusCode());
        HttpResponse<String> conflict = command("shared");
        assertEquals(422, conflict.statusCode());
        assertEquals("idempotency_key_reused", (String) read(conflict, "$.code"));
        assertEquals(1, transactions());
        assertTrue(ledger.reconcile().isEmpty());
    }
}
