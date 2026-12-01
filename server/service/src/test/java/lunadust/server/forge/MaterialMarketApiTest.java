package lunadust.server.forge;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.net.http.HttpResponse;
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
class MaterialMarketApiTest {
    private static final String PATH = "/sanctuary/market/v1";
    private static final String QUARTZ = "canto1:mineral_quartz";
    @Value("${local.server.port}") int port;
    @Autowired JdbcClient jdbc;
    @Autowired Ledger ledger;
    @Autowired Forge forge;
    @Autowired Expeditions expeditions;
    @Autowired SequencedCommands commands;

    @Test
    void walletFreeLotMovesToForgeStockAndReconcilesExactlyOnce() {
        var seller = player("seller");
        var buyer = player("buyer");
        creditOre(seller, List.of(ore("quartz", 4), ore("iron_ore", 1)));
        creditOre(buyer, List.of(ore("iron_ore", 1)));
        seedDust(buyer, 2);
        assertEquals(0L, jdbc.sql("SELECT count(*) FROM wallet_links WHERE account_id IN (?, ?)")
                .params(seller.id(), buyer.id()).query(Long.class).single());
        assertEquals("2", read(ok(call(buyer, "GET", "", null, key()), 200), "$.balance"));
        assertEquals(409, list(seller, "canto1:mineral_iron_ore", 1, 2_000_000L, key()).statusCode());

        var listKey = key();
        var posted = ok(list(seller, QUARTZ, 4, 2_000_000L, listKey), 201);
        int lot = read(posted, "$.id");
        assertEquals(posted.body(), list(seller, QUARTZ, 4, 2_000_000L, listKey).body());
        assertEquals(86_400, (int) read(posted, "$.expires_at") - (int) read(posted, "$.posted_at"));
        assertEquals(0L, stock(seller, QUARTZ));
        assertEquals(409, buy(seller, lot, 2_000_000L, key()).statusCode());
        assertEquals(409, buy(buyer, lot, 1_000_000L, key()).statusCode());
        var buyKey = key();
        var receipt = ok(buy(buyer, lot, 2_000_000L, buyKey), 200);
        assertEquals(receipt.body(), buy(buyer, lot, 2_000_000L, buyKey).body());
        assertEquals(409, buy(buyer, lot, 2_000_000L, key()).statusCode());
        assertEquals("sold", read(receipt, "$.status"));
        assertEquals(50_000, (int) read(receipt, "$.burn_minor"));
        assertEquals(50_000, (int) read(receipt, "$.fee_minor"));
        assertEquals(1_900_000, (int) read(receipt, "$.net_minor"));
        assertEquals(4L, stock(buyer, QUARTZ));
        assertEquals("0", read(ok(call(buyer, "GET", "", null, key()), 200), "$.balance"));
        var sellerView = ok(call(seller, "GET", "", null, key()), 200);
        assertEquals("1.9", read(sellerView, "$.balance"));
        assertEquals(lot, (int) read(sellerView, "$.history[0].id"));
        assertEquals(1L, expeditions.detachedCompany(seller.id(), 0).tradeCompany(seller.id()).dust());
        assertEquals(0L, expeditions.detachedCompany(buyer.id(), 0).tradeCompany(buyer.id()).dust());
        assertTrue(ledger.reconcile().isEmpty());
    }

    @Test
    void concurrentBuyersAndExpiredOrCancelledLotsNeverDoubleMoveInventory() throws Exception {
        var seller = player("race-seller");
        var first = player("race-first");
        var second = player("race-second");
        creditOre(seller, List.of(ore("quartz", 12)));
        creditOre(first, List.of(ore("iron_ore", 1)));
        creditOre(second, List.of(ore("iron_ore", 1)));
        seedDust(first, 1);
        seedDust(second, 1);
        int race = read(ok(list(seller, QUARTZ, 4, 1_000_000, key()), 201), "$.id");
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var a = pool.submit(() -> buy(first, race, 1_000_000, key()).statusCode());
            var b = pool.submit(() -> buy(second, race, 1_000_000, key()).statusCode());
            assertEquals(List.of(200, 409), List.of(a.get(), b.get()).stream().sorted().toList());
        }
        assertEquals(4L, stock(first, QUARTZ) + stock(second, QUARTZ));

        int cancel = read(ok(list(seller, QUARTZ, 4, 1_000_000, key()), 201), "$.id");
        String cancelKey = key();
        var returned = ok(call(seller, "POST", "/listings/" + cancel + "/cancel", null, cancelKey), 200);
        assertEquals(returned.body(), call(seller, "POST", "/listings/" + cancel + "/cancel", null, cancelKey).body());
        assertEquals("cancelled", read(returned, "$.status"));
        assertEquals(8L, stock(seller, QUARTZ));

        int expires = read(ok(list(seller, QUARTZ, 8, 1_000_000, key()), 201), "$.id");
        jdbc.sql("""
                UPDATE sanctuary_market_listings SET posted_at = posted_at - interval '25 hours',
                    expires_at = expires_at - interval '25 hours' WHERE id = ?""")
                .param(expires).update();
        assertEquals(409, buy(first, expires, 1_000_000, key()).statusCode());
        var history = ok(call(seller, "GET", "", null, key()), 200);
        assertEquals("expired", read(history, "$.history[0].status"));
        assertEquals(8L, stock(seller, QUARTZ));
        assertTrue(ledger.reconcile().isEmpty());
    }

    @Test
    void craftedSuppliesCanBeSoldAndTheBuyerKeepsFractionalDust() {
        var seller = player("craft-seller");
        var buyer = player("craft-buyer");
        creditOre(seller, List.of(ore("flint", 1), ore("coal", 1)));
        creditOre(buyer, List.of(ore("iron_ore", 1)));
        seedDust(buyer, 1);
        long bank = ledger.open("system:market-test-gold", "system", null, "gold");
        long gold = ledger.open("player:gold:" + seller.id(), "player", seller.id(), "gold");
        ledger.post("market-supply:" + seller.id(), "test gold", List.of(new Ledger.Leg(bank, -3), new Ledger.Leg(gold, 3)));
        var api = new ApiClient(port);
        ok(api.post("/sanctuary/forge", "{\"recipe\":\"D01\",\"batches\":1}", "Authorization", "Bearer " + seller.token(),
                "Idempotency-Key", key()), 200);
        var posted = ok(list(seller, "canto1:forge_d01", 1, 10_000, key()), 201);
        ok(buy(buyer, read(posted, "$.id"), 10_000, key()), 200);
        var supplies = ok(api.call("GET", "/sanctuary/provisions/v1", null, "Authorization", "Bearer " + buyer.token()), 200);
        assertEquals(1, (int) read(supplies, "$.stock['canto1:forge_d01']"));
        assertEquals("0.99", read(ok(call(buyer, "GET", "", null, key()), 200), "$.balance"));
        assertEquals("0.0095", read(ok(call(seller, "GET", "", null, key()), 200), "$.balance"));
        assertTrue(ledger.reconcile().isEmpty());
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
        jdbc.sql("""
                INSERT INTO settlements (account_id, expedition_id, ending, dust_awarded, receipt, settled_at)
                VALUES (?, ?, 'partial_extraction', 0, ?::jsonb, clock_timestamp() - interval '2 hours')""")
                .params(actor.id(), "market-fixture:" + actor.id(), ContentJson.write(Map.of("returned_pack", items))).update();
    }

    private void seedDust(Player actor, long amount) {
        long bank = ledger.open("system:market-test-emission", "system", null);
        long player = ledger.open("player:" + actor.id(), "player", actor.id());
        commands.withLockedAccount("expedition", actor.id(), seq -> {
            ledger.post("market-seed:" + actor.id(), "local market test credit",
                    List.of(new Ledger.Leg(bank, -amount), new Ledger.Leg(player, amount)));
            forge.marketMove(actor.id(), seq, actor.id(), "fixture", QUARTZ, 0, amount);
            assertEquals(0, ledger.exactBalance(player).compareTo(BigDecimal.valueOf(amount)));
            return null;
        });
    }

    private HttpResponse<String> list(Player actor, String item, int quantity, long price, String request) {
        return call(actor, "POST", "/listings", Map.of("item", item, "quantity", quantity, "price_minor", price), request);
    }

    private HttpResponse<String> buy(Player actor, int lot, long price, String request) {
        return call(actor, "POST", "/listings/" + lot + "/buy", Map.of("price_minor", price), request);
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
