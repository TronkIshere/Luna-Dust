package lunadust.server.forge;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.net.http.HttpResponse;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import lunadust.content.ContentJson;
import lunadust.server.ApiClient;
import lunadust.server.TestDatabase;
import lunadust.server.economy.Ledger;
import lunadust.server.expeditions.Expeditions;
import lunadust.server.persistence.SequencedCommands;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "luna.market.enabled=true")
@Import(TestDatabase.class)
class CraftingOrderApiTest {
    private static final String PATH = "/sanctuary/orders/v1";
    private static final String QUARTZ = "canto1:mineral_quartz";
    @Value("${local.server.port}") int port;
    @Autowired JdbcClient jdbc;
    @Autowired Ledger ledger;
    @Autowired Forge forge;
    @Autowired MaterialLots materialLots;
    @Autowired Expeditions expeditions;
    @Autowired SequencedCommands commands;
    @Autowired CraftingOrders orders;

    @Test
    void walletFreeSupplierCraftsAFundedWeaponThatTheFunderTakesOnAnExpedition() {
        var funder = player("guild");
        var supplier = player("smith");
        var rival = player("rival");
        seedDust(funder, 3);
        long escrowBefore = escrow();

        String fundKey = key();
        var funded = ok(fund(funder, "canto1:forge_v01", 1, 2_000_000L, fundKey), 201);
        assertEquals(funded.body(), fund(funder, "canto1:forge_v01", 1, 2_000_000L, fundKey).body());
        int order = read(funded, "$.id");
        assertEquals("1", read(ok(call(funder, "GET", "", null, key()), 200), "$.balance"));
        assertEquals(escrowBefore + 2, escrow());
        assertEquals(409, fund(funder, "canto1:mineral_iron_ore", 1, 10_000L, key()).statusCode());
        assertEquals("order_insufficient_funds", read(fund(funder, QUARTZ, 1, 5_000_000L, key()), "$.code"));

        // The board is the same for every account, and the supplier has never linked a wallet.
        assertEquals(0L, jdbc.sql("SELECT count(*) FROM wallet_links WHERE account_id = ?").param(supplier.id()).query(Long.class).single());
        assertEquals(List.of(order), read(ok(call(supplier, "GET", "", null, key()), 200), "$.orders[?(@.id == " + order + ")].id"));
        assertEquals("order_not_claimed", read(deliver(supplier, order, List.of("none"), key()), "$.code"));
        String acceptKey = key();
        var accepted = ok(call(supplier, "POST", "/" + order + "/accept", null, acceptKey), 200);
        assertEquals(accepted.body(), call(supplier, "POST", "/" + order + "/accept", null, acceptKey).body());
        assertEquals(true, read(accepted, "$.claimed"));
        assertEquals("order_claimed", read(call(rival, "POST", "/" + order + "/accept", null, key()), "$.code"));
        assertEquals("order_claimed", read(call(funder, "POST", "/" + order + "/cancel", null, key()), "$.code"));

        String sword = craftLongsword(supplier);
        assertEquals("order_delivery_mismatch", read(deliver(supplier, order, List.of("account:0:forge:x:1"), key()), "$.code"));
        String deliverKey = key();
        // The Sanctuary board delivers without naming pieces: the server hands over the matching forged weapon.
        var settled = ok(deliver(supplier, order, List.of(), deliverKey), 200);
        assertEquals(settled.body(), deliver(supplier, order, List.of(), deliverKey).body());
        assertEquals(List.of(sword), read(settled, "$.delivered.gear_ids"));
        assertEquals("order_unavailable", read(deliver(supplier, order, List.of(sword), key()), "$.code"));
        assertEquals("settled", read(settled, "$.status"));
        assertEquals(1_900_000, (int) read(settled, "$.net_minor"));
        assertEquals("1.9", read(ok(call(supplier, "GET", "", null, key()), 200), "$.balance"));
        assertEquals("1", read(ok(call(funder, "GET", "", null, key()), 200), "$.balance"));
        assertEquals(escrowBefore, escrow());
        assertFalse(gear(supplier).containsKey(sword));
        assertEquals("V01", gear(funder).get(sword).wear().recipe());
        assertEquals(1L, expeditions.detachedCompany(supplier.id(), 0).tradeCompany(supplier.id()).dust());

        var api = new ApiClient(port);
        var equip = api.call("POST", "/sanctuary/forge/maintenance", ContentJson.write(Map.of(
                "operation", "equip", "item", sword, "member", "knight_1")),
                "Authorization", "Bearer " + funder.token(), "Idempotency-Key", key());
        assertEquals(200, equip.statusCode(), equip.body());
        var start = api.call("POST", "/expeditions/order-run/commands", ContentJson.write(Map.of("seq", 1, "command", Map.of(
                "type", "command_request", "request_id", "start", "session_id", "order-run",
                "versions", Map.of("contract", "v2", "rules", "p3", "content", "p3"), "expected_revision", 0,
                "idempotency_key", "start", "command", Map.of("type", "start_run", "scenario_id", "expedition",
                        "party_ids", List.of("knight_1"), "supplies", List.of())))),
                "Authorization", "Bearer " + funder.token(), "Idempotency-Key", key());
        assertEquals(200, start.statusCode(), start.body());
        assertEquals(List.of(sword), read(start, "$.view.expedition.forge_gear[?(@.wear.recipe == 'V01')].id"));
        assertTrue(ledger.reconcile().isEmpty());
    }

    @Test
    void cancellationExpiryAndRacesSettleOrRefundExactlyOnce() throws Exception {
        var funder = player("funder");
        var supplier = player("miner");
        var second = player("second-miner");
        creditOre(supplier, List.of(ore("quartz", 8)));
        creditOre(second, List.of(ore("quartz", 4)));
        seedDust(funder, 5);
        long escrowBefore = escrow();

        int cancelled = read(ok(fund(funder, QUARTZ, 4, 1_000_000L, key()), 201), "$.id");
        String cancelKey = key();
        var refund = ok(call(funder, "POST", "/" + cancelled + "/cancel", null, cancelKey), 200);
        assertEquals(refund.body(), call(funder, "POST", "/" + cancelled + "/cancel", null, cancelKey).body());
        assertEquals("cancelled", read(refund, "$.status"));
        assertEquals("order_unavailable", read(call(funder, "POST", "/" + cancelled + "/cancel", null, key()), "$.code"));
        assertEquals("5", read(ok(call(funder, "GET", "", null, key()), 200), "$.balance"));

        // Two suppliers race for one claim; the loser can take over only after the claim lapses.
        int raced = read(ok(fund(funder, QUARTZ, 4, 1_000_000L, key()), 201), "$.id");
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var a = pool.submit(() -> call(supplier, "POST", "/" + raced + "/accept", null, key()).statusCode());
            var b = pool.submit(() -> call(second, "POST", "/" + raced + "/accept", null, key()).statusCode());
            assertEquals(List.of(200, 409), List.of(a.get(), b.get()).stream().sorted().toList());
        }
        jdbc.sql("UPDATE crafting_orders SET claim_expires_at = clock_timestamp() - interval '1 second' WHERE id = ?").param(raced).update();
        ok(call(supplier, "POST", "/" + raced + "/accept", null, key()), 200);
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var a = pool.submit(() -> deliver(supplier, raced, List.of(), key()).statusCode());
            var b = pool.submit(() -> deliver(supplier, raced, List.of(), key()).statusCode());
            assertEquals(List.of(200, 409), List.of(a.get(), b.get()).stream().sorted().toList());
        }
        assertEquals(4L, stock(supplier, QUARTZ));
        assertEquals(4L, stock(funder, QUARTZ));
        assertEquals("0.95", read(ok(call(supplier, "GET", "", null, key()), 200), "$.balance"));

        int expired = read(ok(fund(funder, QUARTZ, 4, 1_000_000L, key()), 201), "$.id");
        ok(call(supplier, "POST", "/" + expired + "/accept", null, key()), 200);
        jdbc.sql("""
                UPDATE crafting_orders SET expires_at = clock_timestamp() - interval '1 second',
                    claim_expires_at = clock_timestamp() - interval '1 second' WHERE id = ?""").param(expired).update();
        assertEquals("order_unavailable", read(deliver(supplier, expired, List.of(), key()), "$.code"));
        orders.expireDue();
        orders.expireDue();
        assertEquals("expired", jdbc.sql("SELECT status FROM crafting_orders WHERE id = ?").param(expired).query(String.class).single());
        assertEquals("4", read(ok(call(funder, "GET", "", null, key()), 200), "$.balance"));
        assertEquals(4L, stock(supplier, QUARTZ));
        assertEquals(escrowBefore, escrow());
        assertEquals(1L, jdbc.sql("SELECT count(*) FROM ledger_transactions WHERE idempotency_key = ?")
                .param("crafting-order:" + expired + ":refund").query(Long.class).single());
        assertTrue(ledger.reconcile().isEmpty());
    }

    private String craftLongsword(Player actor) {
        creditOre(actor, List.of(ore("iron_ore", 3), ore("coal", 2), ore("flint", 1)));
        long bank = ledger.open("system:order-test-gold", "system", null, "gold");
        long gold = ledger.open("player:gold:" + actor.id(), "player", actor.id(), "gold");
        ledger.post("order-test-gold:" + actor.id(), "test gold", List.of(new Ledger.Leg(bank, -50), new Ledger.Leg(gold, 50)));
        HttpResponse<String> weapon = null;
        for (String recipe : List.of("L01", "K01", "V01")) {
            weapon = ok(new ApiClient(port).post("/sanctuary/forge", "{\"recipe\":\"" + recipe + "\",\"batches\":1}",
                    "Authorization", "Bearer " + actor.token(), "Idempotency-Key", key()), 200);
        }
        return ((List<String>) read(weapon, "$.gear_ids")).getFirst();
    }

    private Map<String, lunadust.runtime.TradeInventory.Item> gear(Player actor) {
        return expeditions.detachedCompany(actor.id(), 0).tradeCompany(actor.id()).inventory().gear();
    }

    private long escrow() {
        return ledger.balance(ledger.open(CraftingOrders.ESCROW, "system", null));
    }

    private long stock(Player actor, String item) {
        return commands.withLockedAccount("expedition", actor.id(), seq -> forge.marketStock(actor.id(), seq).getOrDefault(item, 0L));
    }

    private Player player(String prefix) {
        var login = new ApiClient(port).signUp(prefix + "-" + UUID.randomUUID() + "@example.test");
        assertEquals(200, login.statusCode(), login.body());
        return new Player(Long.parseLong(read(login, "$.accountId")), read(login, "$.accessToken"));
    }

    private void creditOre(Player actor, List<Map<String, Object>> items) {
        OffsetDateTime at = jdbc.sql("SELECT clock_timestamp()").query(OffsetDateTime.class).single().minusHours(2);
        String receipt = "order-fixture:" + actor.id() + ":" + UUID.randomUUID();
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
        long bank = ledger.open("system:order-test-emission", "system", null);
        long player = ledger.open("player:" + actor.id(), "player", actor.id());
        commands.withLockedAccount("expedition", actor.id(), seq -> {
            ledger.post("order-seed:" + actor.id(), "local order test credit",
                    List.of(new Ledger.Leg(bank, -amount), new Ledger.Leg(player, amount)));
            forge.marketMove(actor.id(), seq, actor.id(), "fixture", QUARTZ, 0, amount);
            assertEquals(0, ledger.exactBalance(player).compareTo(BigDecimal.valueOf(amount)));
            return null;
        });
    }

    private HttpResponse<String> fund(Player actor, String item, int quantity, long price, String request) {
        return call(actor, "POST", "", Map.of("item", item, "quantity", quantity, "price_minor", price), request);
    }

    private HttpResponse<String> deliver(Player actor, int order, List<String> gear, String request) {
        return call(actor, "POST", "/" + order + "/deliver", gear.isEmpty() ? null : Map.of("gear", gear), request);
    }

    private HttpResponse<String> call(Player actor, String method, String suffix, Object data, String request) {
        return new ApiClient(port).call(method, PATH + suffix, data == null ? null : ContentJson.write(data),
                "Authorization", "Bearer " + actor.token(), "Idempotency-Key", request);
    }

    private static HttpResponse<String> ok(HttpResponse<String> response, int status) {
        assertEquals(status, response.statusCode(), response.body());
        return response;
    }

    private static String key() { return UUID.randomUUID().toString(); }
    private static Map<String, Object> ore(String id, int quantity) {
        return Map.of("id", "canto1:mineral_" + id, "kind", "mineral", "quantity", quantity);
    }
    private record Player(long id, String token) {}
}
