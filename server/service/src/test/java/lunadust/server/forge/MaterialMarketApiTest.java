package lunadust.server.forge;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.net.http.HttpResponse;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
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
    @Autowired MaterialLots materialLots;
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
        var original = ok(call(seller, "GET", "/listings/" + lot + "/trace", null, key()), 200);
        assertEquals("extraction", read(original, "$.lots[0].origin"));
        assertEquals(4, (int) read(original, "$.lots[0].listed_quantity"));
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
        var acquired = ok(call(buyer, "GET", "/listings/" + lot + "/trace", null, key()), 200);
        assertEquals((int) read(original, "$.lots[0].lot"), (int) read(acquired, "$.lots[0].lot"));
        assertEquals(lot, (int) read(acquired, "$.lots[0].sales[0].listing"));
        var resale = ok(list(buyer, QUARTZ, 2, 1_000_000L, key()), 201);
        int secondListing = read(resale, "$.id");
        var resoldTrace = ok(call(buyer, "GET", "/listings/" + secondListing + "/trace", null, key()), 200);
        assertEquals((int) read(original, "$.lots[0].lot"), (int) read(resoldTrace, "$.lots[0].lot"));
        assertEquals(2, (int) read(resoldTrace, "$.lots[0].listed_quantity"));
        assertEquals(4, (int) read(resoldTrace, "$.lots[0].sales[0].quantity"));
        ok(call(buyer, "POST", "/listings/" + secondListing + "/cancel", null, key()), 200);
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
        int lot = read(posted, "$.id");
        var trace = ok(call(seller, "GET", "/listings/" + lot + "/trace", null, key()), 200);
        assertEquals(3, ((List<?>) read(trace, "$.lots")).size());
        assertEquals("forge", read(trace, "$.lots[2].origin"));
        assertEquals(2, ((List<?>) read(trace, "$.lots[2].inputs")).size());
        ok(buy(buyer, read(posted, "$.id"), 10_000, key()), 200);
        var supplies = ok(api.call("GET", "/sanctuary/provisions/v1", null, "Authorization", "Bearer " + buyer.token()), 200);
        assertEquals(1, (int) read(supplies, "$.stock['canto1:forge_d01']"));
        assertEquals("0.99", read(ok(call(buyer, "GET", "", null, key()), 200), "$.balance"));
        assertEquals("0.0095", read(ok(call(seller, "GET", "", null, key()), 200), "$.balance"));
        assertTrue(ledger.reconcile().isEmpty());
    }

    @Test
    void utcQuotaObservesThreeSixAndSevenAndStrictPresetWithholdsExcess() {
        var observer = player("quota-observe");
        var strict = player("quota-strict");
        var strictLots = new MaterialLots(jdbc, 86_400, true);
        var day = databaseNow().withOffsetSameInstant(ZoneOffset.UTC).toLocalDate()
                .minusDays(4).atStartOfDay().atOffset(ZoneOffset.UTC);
        var expected = List.of(5, 5, 5, 2, 2, 2, 0);
        for (int run = 1; run <= 7; run++) {
            var at = day.plusMinutes(run * 3L);
            var pack = List.of(ore("quartz", 2), ore("quartz", 3));
            creditOre(observer, "run-" + run, at, pack, materialLots);
            creditOre(strict, "run-" + run, at, pack, strictLots);
            assertQuota(observer, "run-" + run, run, expected.get(run - 1), 5, 3_600);
            assertQuota(strict, "run-" + run, run, expected.get(run - 1), expected.get(run - 1), 86_400);
        }
        creditOre(strict, "last-minute", day.plusHours(23).plusMinutes(59), List.of(ore("quartz", 5)), strictLots);
        creditOre(strict, "new-day", day.plusDays(1), List.of(ore("quartz", 5)), strictLots);
        assertQuota(strict, "last-minute", 8, 0, 0, 86_400);
        assertQuota(strict, "new-day", 1, 5, 5, 86_400);
        assertEquals(35, sellable(observer, QUARTZ));
        assertEquals(26, sellable(strict, QUARTZ));
        assertEquals(409, list(strict, QUARTZ, 27, 1_000_000, key()).statusCode());
        ok(list(strict, QUARTZ, 26, 1_000_000, key()), 201);
        assertEquals(19L, stock(strict, QUARTZ));
        var api = new ApiClient(port);
        String report = "/admin/market/v1/daily?day=" + day.toLocalDate();
        assertEquals(403, api.call("GET", report, null, "Authorization", "Bearer " + observer.token()).statusCode());
        String email = "quota-report-" + UUID.randomUUID() + "@example.test";
        long adminId = Long.parseLong(read(ok(api.signUp(email), 200), "$.accountId"));
        jdbc.sql("UPDATE accounts SET roles = array_append(roles, 'ADMIN') WHERE id = ?").param(adminId).update();
        var login = ok(api.post("/auth/login", ContentJson.write(Map.of("email", email, "password", "correct horse battery"))), 200);
        var dayReport = ok(api.call("GET", report, null, "Authorization", "Bearer " + read(login, "$.accessToken")), 200);
        assertEquals(15, (int) read(dayReport, "$.valid_extractions"));
        var seventh = ApiClient.<List<Map<String, Object>>>read(dayReport, "$.minerals[?(@.run_number == 7)]").getFirst();
        assertEquals(10, ((Number) seventh.get("would_bind")).intValue());
        assertEquals(5, ((Number) seventh.get("bound")).intValue());
    }

    @Test
    void aFreshLotAndCraftedOutputStayLockedWhileOlderStockCanSell() {
        var owner = player("cooldown");
        var now = databaseNow();
        creditOre(owner, "aged", now.minusSeconds(3_601), List.of(ore("quartz", 4), ore("coal", 1)), materialLots);
        creditOre(owner, "fresh", now.minusSeconds(3_500), List.of(ore("quartz", 5), ore("flint", 1)), materialLots);
        assertEquals(4, sellable(owner, QUARTZ));
        assertEquals(409, list(owner, QUARTZ, 5, 2_000_000, key()).statusCode());
        var older = ok(list(owner, QUARTZ, 4, 2_000_000, key()), 201);
        int olderId = read(older, "$.id");
        var trace = ok(call(owner, "GET", "/listings/" + olderId + "/trace", null, key()), 200);
        assertEquals("aged", read(trace, "$.lots[0].source"));

        long gold = ledger.open("player:gold:" + owner.id(), "player", owner.id(), "gold");
        long bank = ledger.open("system:market-test-gold", "system", null, "gold");
        ledger.post("market-fresh:" + owner.id(), "test gold", List.of(new Ledger.Leg(bank, -3), new Ledger.Leg(gold, 3)));
        var batch = ok(new ApiClient(port).post("/sanctuary/forge", "{\"recipe\":\"D01\",\"batches\":1}",
                "Authorization", "Bearer " + owner.token(), "Idempotency-Key", key()), 200);
        int output = read(batch, "$.material_lot");
        assertEquals(now.minusSeconds(3_500).plusHours(1),
                jdbc.sql("SELECT trade_at FROM material_lots WHERE id = ?").param(output).query(OffsetDateTime.class).single());
        assertEquals(0, sellable(owner, "canto1:forge_d01"));
        assertEquals(409, list(owner, "canto1:forge_d01", 1, 1_000_000, key()).statusCode());

        var strict = player("long-cooldown");
        var strictLots = new MaterialLots(jdbc, 86_400, true);
        creditOre(strict, "strict-unlocked", now.minusHours(25), List.of(ore("quartz", 3)), strictLots);
        creditOre(strict, "strict-locked", now.minusHours(23), List.of(ore("quartz", 5)), strictLots);
        assertEquals(3, sellable(strict, QUARTZ));
        assertEquals(409, list(strict, QUARTZ, 4, 1_000_000, key()).statusCode());
    }

    @Test
    void personalOreCanBeCraftedButTheDailyCapSurvivesTheForge() {
        var owner = player("personal-ore");
        var strict = new MaterialLots(jdbc, 86_400, true);
        var day = databaseNow().withOffsetSameInstant(ZoneOffset.UTC).toLocalDate()
                .minusDays(3).atStartOfDay().atOffset(ZoneOffset.UTC);
        for (int run = 1; run <= 6; run++) creditOre(owner, "empty-" + run, day.plusMinutes(run), List.of(), strict);
        creditOre(owner, "seventh", day.plusMinutes(7), List.of(ore("flint", 1), ore("coal", 1)), strict);
        assertQuota(owner, "seventh", 7, 0, 0, 0); // Coal is personal and has no market timer.
        long gold = ledger.open("player:gold:" + owner.id(), "player", owner.id(), "gold");
        long bank = ledger.open("system:market-test-gold", "system", null, "gold");
        ledger.post("market-bound:" + owner.id(), "test gold", List.of(new Ledger.Leg(bank, -3), new Ledger.Leg(gold, 3)));
        var batch = ok(new ApiClient(port).post("/sanctuary/forge", "{\"recipe\":\"D01\",\"batches\":1}",
                "Authorization", "Bearer " + owner.token(), "Idempotency-Key", key()), 200);
        int output = read(batch, "$.material_lot");
        assertEquals(false, jdbc.sql("SELECT market_allowed FROM material_lots WHERE id = ?").param(output).query(Boolean.class).single());
        assertEquals(2L, stock(owner, "canto1:forge_d01"));
        assertEquals(409, list(owner, "canto1:forge_d01", 1, 1_000_000, key()).statusCode());
    }

    private OffsetDateTime databaseNow() {
        return jdbc.sql("SELECT clock_timestamp()").query(OffsetDateTime.class).single();
    }

    private int sellable(Player actor, String item) {
        List<Integer> amounts = read(ok(call(actor, "GET", "", null, key()), 200),
                "$.stock[?(@.item == '" + item + "')].quantity");
        return amounts.isEmpty() ? 0 : amounts.getFirst();
    }

    private void assertQuota(Player actor, String run, int ordinal, int planned, int market, long lockSeconds) {
        assertEquals(List.of((long) ordinal, (long) planned, (long) market, lockSeconds), jdbc.sql("""
                SELECT min(run_number), coalesce(sum(quantity) FILTER (WHERE daily_allowed), 0),
                    coalesce(sum(quantity) FILTER (WHERE market_allowed), 0), min(extract(epoch FROM trade_at-created_at))
                FROM material_lots WHERE origin_account = ? AND origin = 'extraction' AND origin_ref = ?""")
                .params(actor.id(), run).query((rs, row) -> List.of(rs.getLong(1), rs.getLong(2), rs.getLong(3), rs.getLong(4))).single());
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
        creditOre(actor, "market-fixture:" + actor.id(), databaseNow().minusHours(2), items, materialLots);
    }

    private void creditOre(Player actor, String receipt, OffsetDateTime at, List<Map<String, Object>> items, MaterialLots ingestion) {
        commands.withLockedAccount("expedition", actor.id(), seq -> {
            jdbc.sql("""
                    INSERT INTO settlements (account_id, expedition_id, ending, dust_awarded, receipt, settled_at)
                    VALUES (?, ?, 'partial_extraction', 0, ?::jsonb, ?)""")
                    .params(actor.id(), receipt, ContentJson.write(Map.of("returned_pack", items)), at).update();
            ingestion.extracted(actor.id(), receipt, at, items, null, List.of());
            return null;
        });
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
