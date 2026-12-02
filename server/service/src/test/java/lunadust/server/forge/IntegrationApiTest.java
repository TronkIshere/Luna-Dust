package lunadust.server.forge;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import lunadust.content.ContentJson;
import lunadust.server.ApiClient;
import lunadust.server.TestDatabase;
import lunadust.server.audit.AdminGrant;
import lunadust.server.economy.Ledger;
import lunadust.server.persistence.SequencedCommands;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "luna.market.enabled=true")
@Import(TestDatabase.class)
class IntegrationApiTest {
    private static final String QUARTZ = "canto1:mineral_quartz";
    private static final Path BOT = Path.of("../../tools/integrations/guild-order-bot.mjs").toAbsolutePath().normalize();
    @Value("${local.server.port}") int port;
    @Autowired JdbcClient jdbc;
    @Autowired Ledger ledger;
    @Autowired Forge forge;
    @Autowired MaterialLots materialLots;
    @Autowired SequencedCommands commands;
    @Autowired Attestations attestations;
    @Autowired AdminGrant grant;

    @Test
    void anExternalGuildBotFundsAnOrderThatAWalletFreeSupplierFillsAndVerifiesTheSignedSettlement() throws Exception {
        var guild = player("bot-guild");
        var supplier = player("bot-supplier");
        seedDust(guild, 6);
        creditOre(supplier, List.of(Map.of("id", QUARTZ, "kind", "mineral", "quantity", 8)));
        String key = read(ok(session(guild, "POST", "/integrations/v1/keys", Map.of("name", "Guild bot", "limit_minor", 3_000_000L)), 201), "$.key");
        long keyId = ((Number) read(session(guild, "GET", "/integrations/v1/keys", null), "$.keys[0].id")).longValue();
        assertEquals("integration_key_invalid", read(integration("wrong", "POST", "/integrations/v1/orders", order(1_000_000L)), "$.code"));
        assertEquals(404, session(supplier, "POST", "/integrations/v1/keys/" + keyId + "/revoke", null).statusCode());

        // The external process: Node, no shared code, speaks only contracts/ecosystem/v1.
        var posted = bot(key, "post", QUARTZ, "4", "1000000");
        assertEquals(0, posted.exit(), posted.output());
        int first = Integer.parseInt(posted.output().replaceAll("(?s).*funded order (\\d+).*", "$1"));
        var board = new ApiClient(port).call("GET", "/integrations/v1/public/orders", null);
        assertEquals(List.of(first), read(board, "$.orders[?(@.id == " + first + ")].id"));
        assertEquals(List.of((int) keyId), read(board, "$.orders[?(@.id == " + first + ")].integration"));

        // Limit: 1 LD open + 2.5 LD would exceed the 3 LD key limit.
        assertEquals("integration_limit", read(integration(key, "POST", "/integrations/v1/orders", order(2_500_000L)), "$.code"));
        var second = ok(integration(key, "POST", "/integrations/v1/orders", order(1_000_000L)), 201);
        long secondId = ((Number) ((Map<?, ?>) ((Map<?, ?>) ContentJson.read((String) read(second, "$.payload"))).get("order")).get("id")).longValue();
        ok(integration(key, "POST", "/integrations/v1/orders/" + secondId + "/cancel", null), 200);
        int direct = read(ok(sanctuary(guild, "POST", "", order(1_000_000L)), 201), "$.id");
        assertEquals(404, integration(key, "POST", "/integrations/v1/orders/" + direct + "/cancel", null).statusCode());
        ok(sanctuary(guild, "POST", "/" + direct + "/cancel", null), 200);

        // The supplier never linked a wallet; it fills the integration's order in game.
        ok(sanctuary(supplier, "POST", "/" + first + "/accept", null), 200);
        ok(sanctuary(supplier, "POST", "/" + first + "/deliver", null), 200);
        var watched = bot(null, "watch", "0", Integer.toString(first));
        assertEquals(0, watched.exit(), watched.output());
        System.out.println("guild-order-bot transcript: " + posted.output() + watched.output());
        assertTrue(watched.output().contains("verified order.settled order=" + first + " status=settled supplier_wallet_free=true"), watched.output());
        assertTrue(watched.output().contains("verified order.refunded order=" + secondId), watched.output());

        // Signatures cover the exact payload: any change fails verification.
        Map<String, Object> event = read(new ApiClient(port).call("GET", "/integrations/v1/public/settlements?after=0", null), "$.events[0]");
        assertTrue(attestations.verify(event));
        var tampered = new HashMap<>(event);
        tampered.put("payload", ((String) event.get("payload")).replace("\"luna-ecosystem-v1\"", "\"luna-ecosystem-v2\""));
        assertFalse(attestations.verify(tampered));

        ok(session(guild, "POST", "/integrations/v1/keys/" + keyId + "/revoke", null), 200);
        assertEquals(401, integration(key, "POST", "/integrations/v1/orders", order(1_000_000L)).statusCode());

        String email = "operator-" + UUID.randomUUID() + "@example.test";
        new ApiClient(port).signUp(email);
        grant.grant(email);
        String admin = read(new ApiClient(port).post("/auth/login", "{\"email\":\"" + email + "\",\"password\":\"correct horse battery\"}"), "$.accessToken");
        var metrics = ok(new ApiClient(port).call("GET", "/admin/orders/v1/metrics?days=14", null, "Authorization", "Bearer " + admin), 200);
        assertEquals(1, (int) read(metrics, "$.integration_fulfilled"));
        assertTrue((int) read(metrics, "$.wallet_free_fulfilled") >= 1);  // the test context shares its database
        assertEquals(0, (int) read(metrics, "$.ledger_discrepancies"));
        assertTrue(ledger.reconcile().isEmpty());
    }

    private record Run(int exit, String output) {}

    private Run bot(String key, String... args) throws Exception {
        var command = new java.util.ArrayList<>(List.of("node", BOT.toString()));
        command.addAll(List.of(args));
        var builder = new ProcessBuilder(command).redirectErrorStream(true);
        builder.environment().put("LUNA_URL", "http://localhost:" + port);
        if (key != null) builder.environment().put("LUNA_INTEGRATION_KEY", key);
        var process = builder.start();
        assertTrue(process.waitFor(60, TimeUnit.SECONDS), "bot timed out");
        return new Run(process.exitValue(), new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8));
    }

    private static Map<String, Object> order(long price) {
        return Map.of("item", QUARTZ, "quantity", 4, "price_minor", price);
    }

    private HttpResponse<String> integration(String key, String method, String path, Object body) {
        return new ApiClient(port).call(method, path, body == null ? null : ContentJson.write(body),
                "X-Integration-Key", key, "Idempotency-Key", UUID.randomUUID().toString());
    }

    private HttpResponse<String> sanctuary(Player actor, String method, String suffix, Object body) {
        return session(actor, method, "/sanctuary/orders/v1" + suffix, body);
    }

    private HttpResponse<String> session(Player actor, String method, String path, Object body) {
        return new ApiClient(port).call(method, path, body == null ? null : ContentJson.write(body),
                "Authorization", "Bearer " + actor.token(), "Idempotency-Key", UUID.randomUUID().toString());
    }

    private Player player(String prefix) {
        var login = new ApiClient(port).signUp(prefix + "-" + UUID.randomUUID() + "@example.test");
        assertEquals(200, login.statusCode(), login.body());
        return new Player(Long.parseLong(read(login, "$.accountId")), read(login, "$.accessToken"));
    }

    private void creditOre(Player actor, List<Map<String, Object>> items) {
        OffsetDateTime at = jdbc.sql("SELECT clock_timestamp()").query(OffsetDateTime.class).single().minusHours(2);
        String receipt = "integration-fixture:" + actor.id();
        commands.withLockedAccount("expedition", actor.id(), seq -> {
            jdbc.sql("""
                    INSERT INTO settlements (account_id, expedition_id, ending, dust_awarded, receipt, settled_at)
                    VALUES (?, ?, 'partial_extraction', 0, ?::jsonb, ?)""")
                    .params(actor.id(), receipt, ContentJson.write(Map.of("returned_pack", items)), at).update();
            materialLots.extracted(actor.id(), receipt, at, items, null, List.of());
            return null;
        });
    }

    private void seedDust(Player actor, long amount) {
        long bank = ledger.open("system:integration-test-emission", "system", null);
        long player = ledger.open("player:" + actor.id(), "player", actor.id());
        commands.withLockedAccount("expedition", actor.id(), seq -> {
            ledger.post("integration-seed:" + actor.id(), "local integration test credit",
                    List.of(new Ledger.Leg(bank, -amount), new Ledger.Leg(player, amount)));
            forge.marketMove(actor.id(), seq, actor.id(), "fixture", QUARTZ, 0, amount);
            assertEquals(0, ledger.exactBalance(player).compareTo(BigDecimal.valueOf(amount)));
            return null;
        });
    }

    private static HttpResponse<String> ok(HttpResponse<String> response, int status) {
        assertEquals(status, response.statusCode(), response.body());
        return response;
    }

    private record Player(long id, String token) {}
}
