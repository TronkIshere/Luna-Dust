package lunadust.server.trade;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.http.HttpResponse;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import lunadust.content.ContentJson;
import lunadust.rules.Exploration;
import lunadust.runtime.TradeInventory;
import lunadust.server.ApiClient;
import lunadust.server.TestDatabase;
import lunadust.server.economy.Ledger;
import lunadust.server.expeditions.Expeditions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestDatabase.class)
class TradeApiTest {
    private static final String TRADES = "/sanctuary/trades/v1";
    private static final Map<String, Object> VERSIONS = Map.of("contract", "v2", "rules", "p3", "content", "p3");

    @Value("${local.server.port}") int port;
    @Autowired JdbcClient jdbc;
    @Autowired Expeditions expeditions;
    @Autowired Ledger ledger;
    @Autowired TradeJournal journal;
    @Autowired ItemLocks itemLocks;
    @Autowired TransactionTemplate tx;
    ApiClient api;

    record Player(String id, String token) {
        long account() { return Long.parseLong(id); }
    }

    @BeforeEach
    void client() { api = new ApiClient(port); }

    @Test
    void purchasedProvisionsEmbarkAndUnusedItemsReturnAfterReplay() {
        Player owner = present();
        long gold = ledger.open("player:gold:" + owner.id(), "player", owner.account(), "gold");
        long source = ledger.open("system:test-gold:" + owner.id(), "system", null, "gold");
        ledger.post("test-gold:" + owner.id(), "test gold", List.of(new Ledger.Leg(source, -100), new Ledger.Leg(gold, 100)));
        ok(call(owner, "POST", "/sanctuary/provisions/v1", Map.of("item", "bandage", "quantity", 2), key()));
        String session = "provision-run";
        var command = Map.of("type", "start_run", "scenario_id", "canto1:quest_ruins", "party_ids", List.of("knight_1", "rogue_2"),
                "supplies", List.of(Map.of("id", "bandage", "quantity", 2)));
        var start = Map.of("type", "command_request", "request_id", "start", "session_id", session, "versions", VERSIONS,
                "expected_revision", 0, "idempotency_key", "start", "command", command);
        var invalidCommand = Map.of("type", "start_run", "scenario_id", "canto1:quest_ruins", "party_ids", List.of("knight_1", "rogue_2"),
                "supplies", List.of(Map.of("id", "bandage", "quantity", 3)));
        var invalidStart = new HashMap<>(start);
        invalidStart.put("command", invalidCommand);
        var rejected = ok(call(owner, "POST", "/expeditions/" + session + "/commands", Map.of("seq", 1, "command", invalidStart), key()));
        assertEquals("error", read(rejected, "$.type"));
        assertEquals(2, expeditions.detachedCompany(owner.account(), 1).tradeCompany(owner.account()).inventory().supplies().get("bandage"));
        var acceptedStart = new HashMap<>(start);
        acceptedStart.put("request_id", "start-again");
        acceptedStart.put("idempotency_key", "start-again");
        var played = ok(call(owner, "POST", "/expeditions/" + session + "/commands", Map.of("seq", 2, "command", acceptedStart), key()));
        assertEquals("command_result", read(played, "$.type"));
        assertTrue(played.body().contains("bandage"));
        expeditions.evict(owner.account());
        assertEquals(0, expeditions.detachedCompany(owner.account(), 2).tradeCompany(owner.account()).inventory().supplies().getOrDefault("bandage", 0));
        var retreat = Map.of("type", "command_request", "request_id", "retreat", "session_id", session, "versions", VERSIONS,
                "expected_revision", 1, "idempotency_key", "retreat", "command", Map.of("type", "desperate_retreat"));
        var left = ok(call(owner, "POST", "/expeditions/" + session + "/commands", Map.of("seq", 3, "command", retreat), key()));
        assertEquals("command_result", read(left, "$.type"));
        expeditions.evict(owner.account());
        assertEquals(2, expeditions.detachedCompany(owner.account(), 3).tradeCompany(owner.account()).inventory().supplies().get("bandage"));
    }

    @Test
    void provisionPurchaseChargesGoldOnceAndReplaysInventory() {
        Player owner = present();
        long gold = ledger.open("player:gold:" + owner.id(), "player", owner.account(), "gold");
        long source = ledger.open("system:test-gold:" + owner.id(), "system", null, "gold");
        ledger.post("test-gold:" + owner.id(), "test gold", List.of(new Ledger.Leg(source, -100), new Ledger.Leg(gold, 100)));
        String key = key();
        var body = Map.of("item", "bandage", "quantity", 2);
        var first = ok(call(owner, "POST", "/sanctuary/provisions/v1", body, key));
        var repeated = ok(call(owner, "POST", "/sanctuary/provisions/v1", body, key));
        assertEquals((Object) read(first, "$.purchase_id"), read(repeated, "$.purchase_id"));
        assertEquals(70, ledger.balance(gold));
        expeditions.evict(owner.account());
        var inventory = expeditions.detachedCompany(owner.account(), 0).tradeCompany(owner.account()).inventory();
        assertEquals(2, inventory.supplies().get("bandage"));
        var catalog = ok(call(owner, "GET", "/sanctuary/provisions/v1", null, key()));
        assertEquals(70, (int) read(catalog, "$.gold"));
        assertEquals(15, (int) read(catalog, "$.prices.bandage"));
        assertEquals(2, (int) read(catalog, "$.stock.bandage"));
        assertEquals(409, call(owner, "POST", "/sanctuary/provisions/v1", Map.of("item", "ration", "quantity", 1), key).statusCode());
        assertEquals(409, call(owner, "POST", "/sanctuary/provisions/v1", Map.of("item", "lantern_oil", "quantity", 99), key()).statusCode());
        assertEquals(70, ledger.balance(gold));
        assertEquals(1L, jdbc.sql("SELECT count(*) FROM provision_purchases WHERE account_id = ?").param(owner.account()).query(Long.class).single());
        assertTrue(ledger.reconcile().isEmpty());
    }

    @Test
    void itemLockRollsBackWithItsEnclosingTransaction() {
        Player owner = present();
        String item = gear(owner).getFirst();
        assertThrows(IllegalStateException.class, () -> tx.executeWithoutResult(status -> {
            itemLocks.lock(owner.account(), item, "rollback-test");
            throw new IllegalStateException("injected failure");
        }));
        expeditions.evict(owner.account());
        assertTrue(gear(owner).contains(item));
        assertEquals(0L, jdbc.sql("SELECT count(*) FROM item_lock_events WHERE account_id = ? AND operation_id = ?")
                .params(owner.account(), "rollback-test").query(Long.class).single());
        itemLocks.lock(owner.account(), item, "rollback-test");
        expeditions.evict(owner.account());
        assertFalse(gear(owner).contains(item));
    }

    @Test
    void lockedWeaponCannotEnterAnExpedition() {
        Player owner = present();
        var inventory = expeditions.detachedCompany(owner.account(), 0).tradeCompany(owner.account()).inventory();
        String weapon = inventory.gear().entrySet().stream()
                .filter(row -> "knight_1".equals(row.getValue().equippedMember())
                        && row.getValue().kind() == lunadust.rules.ExpeditionConsequences.GearKind.WEAPON)
                .findFirst().orElseThrow().getKey();
        itemLocks.lock(owner.account(), weapon, "bridge-expedition");
        String session = "locked-weapon-run";
        var start = Map.of("type", "command_request", "request_id", "start", "session_id", session, "versions", VERSIONS,
                "expected_revision", 0, "idempotency_key", "start", "command",
                Map.of("type", "start_run", "scenario_id", "expedition", "party_ids", List.of("knight_1", "rogue_2")));
        var played = ok(call(owner, "POST", "/expeditions/" + session + "/commands", Map.of("seq", 1, "command", start), key()));
        assertEquals("command_result", read(played, "$.type"));
        var presentation = ok(call(owner, "GET", "/expeditions/" + session + "/presentation/v1?revision=1", null, key()));
        assertFalse(presentation.body().contains(weapon));
        assertThrows(lunadust.server.web.ApiException.class,
                () -> itemLocks.unlock(owner.account(), weapon, "bridge-expedition"));
    }

    @Test
    void competingItemLocksHaveExactlyOneWinner() {
        Player owner = present();
        String item = gear(owner).getFirst();
        CountDownLatch start = new CountDownLatch(1);
        var attempts = java.util.stream.Stream.of("first", "second").map(operation -> CompletableFuture.supplyAsync(() -> {
            try {
                start.await();
                itemLocks.lock(owner.account(), item, operation);
                return true;
            } catch (lunadust.server.web.ApiException rejected) {
                return false;
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(interrupted);
            }
        })).toList();
        start.countDown();
        assertEquals(1, attempts.stream().filter(CompletableFuture::join).count());
        expeditions.evict(owner.account());
        assertFalse(gear(owner).contains(item));
        assertEquals(1L, jdbc.sql("SELECT count(*) FROM item_lock_events WHERE account_id = ? AND action = 'lock'")
                .param(owner.account()).query(Long.class).single());
    }

    @Test
    void itemLockSurvivesReplayAndOnlyItsOperationCanReleaseIt() {
        Player owner = present();
        Player other = present();
        String item = gear(owner).getFirst();
        assertThrows(lunadust.server.web.ApiException.class, () -> itemLocks.lock(other.account(), item, "other"));
        itemLocks.lock(owner.account(), item, "bridge-1");
        itemLocks.lock(owner.account(), item, "bridge-1");
        expeditions.evict(owner.account());
        assertFalse(gear(owner).contains(item));
        var inventory = expeditions.detachedCompany(owner.account(), expeditions.lastSeq(owner.account())).tradeCompany(owner.account()).inventory();
        assertEquals("bridge-1", inventory.gear().get(item).lockedBy());
        assertThrows(lunadust.server.web.ApiException.class, () -> itemLocks.lock(owner.account(), item, "bridge-2"));
        assertThrows(lunadust.server.web.ApiException.class, () -> itemLocks.unlock(owner.account(), item, "bridge-2"));
        itemLocks.unlock(owner.account(), item, "bridge-1");
        itemLocks.unlock(owner.account(), item, "bridge-1");
        expeditions.evict(owner.account());
        assertTrue(gear(owner).contains(item));
        assertEquals(2L, jdbc.sql("SELECT count(*) FROM item_lock_events WHERE account_id = ? AND operation_id = ?")
                .params(owner.account(), "bridge-1").query(Long.class).single());
    }

    @Test
    void authenticatedClientsBarterAndSellWithImmutableReceiptsAndReplay() {
        Player a = present();
        Player b = present();
        Player stranger = present();
        String sword = gear(a).getFirst();
        String other = gear(b).getFirst();
        assertFalse(sword.equals(other), "legacy starter item identities must be account scoped");

        String barter = open(a, b);
        assertEquals(404, call(stranger, "GET", TRADES + "/" + barter, null, key()).statusCode());
        edit(a, barter, 0, List.of(sword), 0);
        assertEquals(Boolean.TRUE, read(action(a, barter, "confirm", 1), "$.sender_confirmed"));
        var amended = edit(b, barter, 1, List.of(other), 0);
        assertEquals(Boolean.FALSE, read(amended, "$.sender_confirmed"));
        var stale = call(a, "POST", TRADES + "/" + barter + "/confirm", Map.of("revision", 1), key());
        assertEquals(409, stale.statusCode());
        assertEquals("trade_stale_revision", read(stale, "$.code"));
        action(b, barter, "confirm", 2);
        assertEquals("committed", read(action(a, barter, "confirm", 2), "$.status"));
        assertTrue(gear(a).contains(other));
        assertFalse(gear(a).contains(sword));
        assertTrue(gear(b).contains(sword));
        assertEquals(0L, posts(barter), "barter never posts LD");

        credit(a, stranger, 5);
        String sale = open(b, a);
        edit(b, sale, 0, List.of(sword), 0);
        edit(a, sale, 1, List.of(), 4);
        action(b, sale, "confirm", 2);
        String confirmation = key();
        var first = ok(call(a, "POST", TRADES + "/" + sale + "/confirm", Map.of("revision", 2), confirmation));
        assertEquals("committed", read(first, "$.status"));
        expeditions.evict(a.account());
        expeditions.evict(b.account());
        assertEquals(first.body(), ok(call(a, "POST", TRADES + "/" + sale + "/confirm", Map.of("revision", 2), confirmation)).body());
        assertEquals("trade:" + sale, read(ok(call(a, "GET", TRADES, null, key())), "$.recent[0].receipt"));
        List<String> strangerReceipts = read(ok(call(stranger, "GET", TRADES, null, key())), "$.recent[*].receipt");
        assertFalse(strangerReceipts.contains("trade:" + sale));
        assertFalse(strangerReceipts.contains("trade:" + barter));
        assertTrue(gear(a).contains(sword));
        assertFalse(gear(b).contains(sword));
        assertEquals(1, balance(a));
        assertEquals(4, balance(b));
        assertEquals(1L, posts(sale));
        assertTrue(ledger.reconcile().isEmpty());
        assertEquals(0, expeditions.lastSeq(a.account()));
        assertEquals(0, expeditions.lastSeq(b.account()));

        String session = "after-trade";
        var start = Map.of("type", "command_request", "request_id", "start", "session_id", session, "versions", VERSIONS,
                "expected_revision", 0, "idempotency_key", "start", "command",
                Map.of("type", "start_run", "scenario_id", "expedition", "party_ids", List.of("knight_1", "rogue_2")));
        var played = ok(call(a, "POST", "/expeditions/" + session + "/commands", Map.of("seq", 1, "command", start), key()));
        assertEquals("command_result", read(played, "$.type"));
        expeditions.evict(a.account());
        var query = Map.of("type", "query_request", "request_id", "after-eviction", "session_id", session, "versions", VERSIONS,
                "query", Map.of("type", "get_view"));
        var replayed = ok(call(a, "POST", "/expeditions/queries", query, key()));
        assertEquals("view_result", read(replayed, "$.type"));
        assertEquals((Object) read(played, "$.view"), read(replayed, "$.view"));
        assertEquals(played.body(), ok(call(a, "POST", "/expeditions/" + session + "/commands", Map.of("seq", 1, "command", start), key())).body());
    }

    @Test
    void cancellationAndBusinessFailuresKeepBothInventoriesConsistent() {
        Player a = present();
        Player b = present();
        String item = gear(a).getFirst();
        var cancelled = open(a, b);
        edit(a, cancelled, 0, List.of(item), 0);
        assertEquals("cancelled", read(action(b, cancelled, "cancel", 1), "$.status"));
        assertFailure(a, b, "stale_ownership", "missing-instance", 0);
        assertFailure(a, b, "insufficient_balance", item, 9);

        var left = open(a, b);
        edit(a, left, 0, List.of(item), 0);
        action(a, left, "confirm", 1);
        ok(call(b, "POST", "/sanctuary/leave", null, key()));
        var refused = action(b, left, "confirm", 1);
        assertEquals("invalidated", read(refused, "$.status"));
        assertEquals("presence_lost", read(refused, "$.reason"));
        assertEquals(Boolean.FALSE, read(refused, "$.sender_confirmed"));
        assertEquals(Boolean.FALSE, read(refused, "$.recipient_confirmed"));
        assertTrue(gear(a).contains(item));
        assertFalse(gear(b).contains(item));
        assertEquals(0L, posts(left));
        assertTrue(ledger.reconcile().isEmpty());
    }

    @Test
    void fullPackRejectsTransferAndRacingConfirmationsCommitExactlyOnceAfterSpaceIsFreed() {
        Player a = present();
        Player b = present();
        var initial = expeditions.detachedCompany(b.account(), 0).tradeCompany(b.account()).inventory();
        var full = new HashMap<>(initial.gear());
        var starter = initial.gear().values().iterator().next();
        for (int slot = 0; slot < Exploration.MAX_PACK_SLOTS; slot++) {
            full.put("fixture:pack:" + slot, new TradeInventory.Item(starter.template(), starter.kind(), null, false));
        }
        var fixture = new TradeInventory(full, initial.supplies(), initial.issuedRoster(), initial.observedSettlements());
        tx.executeWithoutResult(status -> journal.append(b.account(), fixtureTrade(a, b), 0,
                ContentJson.write(Map.of("inventory", fixture.snapshot(), "dust_delta", 0))));

        String sword = gear(a).getFirst();
        assertFailure(a, b, "insufficient_capacity", sword, 0);
        assertTrue(gear(a).contains(sword));
        assertFalse(gear(b).contains(sword));

        String trade = open(a, b);
        edit(a, trade, 0, List.of(sword), 0);
        edit(b, trade, 1, List.of("fixture:pack:0"), 0);
        action(a, trade, "confirm", 2);
        String confirmation = key();
        String path = TRADES + "/" + trade + "/confirm";
        var start = new CountDownLatch(1);
        var first = raceConfirmation(start, b, path, confirmation);
        var duplicate = raceConfirmation(start, b, path, confirmation);
        start.countDown();
        String committed = ok(first.join()).body();
        assertEquals(committed, ok(duplicate.join()).body());
        assertTrue(gear(b).contains(sword));
        assertFalse(gear(a).contains(sword));
        assertTrue(gear(a).contains("fixture:pack:0"));
        assertEquals(2L, jdbc.sql("SELECT count(*) FROM sanctuary_trade_events WHERE trade_id = ?")
                .param(Long.parseLong(trade)).query(Long.class).single());
        assertEquals(0L, posts(trade));
        assertTrue(ledger.reconcile().isEmpty());
    }

    @Test
    void aDepartedOrExpiredVisitCannotResumeItsPreviousTrade() {
        Player a = present();
        Player b = present();
        String sword = gear(a).getFirst();
        for (boolean leaseExpired : List.of(false, true)) {
            String trade = open(a, b);
            edit(a, trade, 0, List.of(sword), 0);
            action(a, trade, "confirm", 1);
            if (leaseExpired) {
                jdbc.sql("UPDATE sanctuary_presence SET seen_at = clock_timestamp() - interval '16 seconds' WHERE account_id = ?")
                        .param(b.account()).update();
            } else {
                ok(call(b, "POST", "/sanctuary/leave", null, key()));
            }
            ok(call(b, "POST", "/sanctuary/enter", null, key()));
            var terminal = action(b, trade, "confirm", 1);
            assertEquals("invalidated", read(terminal, "$.status"));
            assertEquals("presence_lost", read(terminal, "$.reason"));
            assertEquals(0L, events(trade));
            assertEquals(0L, posts(trade));
        }
        assertTrue(gear(a).contains(sword));
        assertFalse(gear(b).contains(sword));
    }

    @Test
    void postgresFailureAfterBothJournalWritesRollsBackTheTradeAndTheExactRequestCanRetry() {
        Player a = present();
        Player b = present();
        credit(b, a, 5);
        String sword = gear(a).getFirst();
        String sale = open(a, b);
        edit(a, sale, 0, List.of(sword), 0);
        edit(b, sale, 1, List.of(), 4);
        action(a, sale, "confirm", 2);
        String request = key();
        String path = TRADES + "/" + sale + "/confirm";
        long id = Long.parseLong(sale);
        jdbc.sql("ALTER TABLE ledger_transactions ADD CONSTRAINT reject_trade_fixture CHECK (idempotency_key <> 'trade:" + id + "')").update();
        try {
            assertEquals(500, call(b, "POST", path, Map.of("revision", 2), request).statusCode());
            assertEquals(0L, events(sale));
            assertEquals(0L, posts(sale));
            assertEquals("open", read(ok(call(a, "GET", TRADES + "/" + sale, null, key())), "$.status"));
            assertTrue(gear(a).contains(sword));
            assertFalse(gear(b).contains(sword));
            assertEquals(0, balance(a));
            assertEquals(5, balance(b));
        } finally {
            jdbc.sql("ALTER TABLE ledger_transactions DROP CONSTRAINT reject_trade_fixture").update();
        }
        assertEquals("committed", read(ok(call(b, "POST", path, Map.of("revision", 2), request)), "$.status"));
        assertEquals(2L, events(sale));
        assertEquals(1L, posts(sale));
        assertTrue(ledger.reconcile().isEmpty());
    }

    @Test
    void embarkingAndFinalConfirmationSerializeOnTheCompanyStream() {
        Player a = present();
        Player b = present();
        String item = gear(a).getFirst();
        String trade = open(a, b);
        edit(a, trade, 0, List.of(item), 0);
        action(a, trade, "confirm", 1);
        String session = "race-with-embark";
        var request = Map.of("type", "command_request", "request_id", "race", "session_id", session, "versions", VERSIONS,
                "expected_revision", 0, "idempotency_key", "start", "command",
                Map.of("type", "start_run", "scenario_id", "expedition", "party_ids", List.of("knight_1", "rogue_2")));
        var start = new CountDownLatch(1);
        var confirmation = raceRequest(start, b, TRADES + "/" + trade + "/confirm", Map.of("revision", 1), key());
        var embark = raceRequest(start, a, "/expeditions/" + session + "/commands", Map.of("seq", 1, "command", request), key());
        start.countDown();
        var terminal = ok(confirmation.join());
        assertEquals("command_result", read(ok(embark.join()), "$.type"));
        String phase = read(terminal, "$.status");
        if (phase.equals("committed")) {
            assertEquals(2L, events(trade));
            assertTrue(gear(b).contains(item));
        } else {
            assertEquals("invalidated", phase);
            assertEquals("presence_lost", read(terminal, "$.reason"));
            assertEquals(0L, events(trade));
            assertFalse(gear(b).contains(item));
        }
        assertEquals(1, expeditions.lastSeq(a.account()));
        assertEquals(0L, posts(trade));
    }

    private CompletableFuture<HttpResponse<String>> raceConfirmation(CountDownLatch start, Player player, String path, String key) {
        return raceRequest(start, player, path, Map.of("revision", 2), key);
    }

    private CompletableFuture<HttpResponse<String>> raceRequest(CountDownLatch start, Player player, String path, Object body, String key) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                start.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(e);
            }
            return call(player, "POST", path, body, key);
        });
    }

    private void assertFailure(Player a, Player b, String reason, String item, int payment) {
        String trade = open(a, b);
        edit(a, trade, 0, List.of(item), 0);
        edit(b, trade, 1, List.of(), payment);
        action(a, trade, "confirm", 2);
        var reply = action(b, trade, "confirm", 2);
        assertEquals("invalidated", read(reply, "$.status"));
        assertEquals(reason, read(reply, "$.reason"));
        assertEquals(0L, posts(trade));
    }

    private Player present() {
        var login = ok(api.signUp(key() + "@example.test"));
        var player = new Player(read(login, "$.accountId"), read(login, "$.accessToken"));
        ok(call(player, "POST", "/sanctuary/enter", null, key()));
        return player;
    }

    private String open(Player a, Player b) {
        String id = read(ok(call(a, "POST", TRADES, Map.of("to", b.id()), key())), "$.id");
        assertEquals("open", read(action(b, id, "accept", 0), "$.status"));
        return id;
    }

    private HttpResponse<String> action(Player player, String offer, String verb, long revision) {
        return ok(call(player, "POST", TRADES + "/" + offer + "/" + verb, Map.of("revision", revision), key()));
    }

    private HttpResponse<String> edit(Player player, String offer, long revision, List<String> gear, long ld) {
        return ok(call(player, "POST", TRADES + "/" + offer + "/edit", Map.of("revision", revision,
                "contribution", Map.of("gear", gear, "supplies", List.of(), "ld", ld)), key()));
    }

    private List<String> gear(Player player) {
        return read(ok(call(player, "GET", TRADES + "/inventory", null, key())), "$.gear[*].id");
    }

    private long balance(Player player) {
        return ledger.balance(ledger.open("player:" + player.id(), "player", player.account()));
    }

    private long posts(String trade) {
        return jdbc.sql("SELECT count(*) FROM ledger_transactions WHERE idempotency_key = ?").param("trade:" + trade).query(Long.class).single();
    }

    private long events(String trade) {
        return jdbc.sql("SELECT count(*) FROM sanctuary_trade_events WHERE trade_id = ?")
                .param(Long.parseLong(trade)).query(Long.class).single();
    }

    private void credit(Player player, Player fixtureIssuer, long amount) {
        tx.executeWithoutResult(status -> {
            long before = expeditions.lastSeq(player.account());
            var inventory = expeditions.detachedCompany(player.account(), before).tradeCompany(player.account()).inventory().snapshot();
            long fixture = fixtureTrade(fixtureIssuer, player);
            long pool = ledger.open("system:trade-test-fixture", "system", null);
            long owned = ledger.open("player:" + player.id(), "player", player.account());
            ledger.post("trade-test-funds:" + player.id(), "Synthetic test funds", List.of(new Ledger.Leg(pool, -amount), new Ledger.Leg(owned, amount)));
            journal.append(player.account(), fixture, before, ContentJson.write(Map.of("inventory", inventory, "dust_delta", amount)));
        });
    }

    private long fixtureTrade(Player issuer, Player recipient) {
        return jdbc.sql("""
                INSERT INTO sanctuary_trades (sender_id, recipient_id, phase, sender_confirmed, recipient_confirmed)
                VALUES (?, ?, 'committed', true, true) RETURNING id""")
                .params(issuer.account(), recipient.account()).query(Long.class).single();
    }

    private HttpResponse<String> call(Player player, String method, String path, Object body, String idempotencyKey) {
        return api.call(method, path, body == null ? null : ContentJson.write(body), "Authorization", "Bearer " + player.token(),
                "Idempotency-Key", idempotencyKey);
    }

    private static HttpResponse<String> ok(HttpResponse<String> response) {
        assertTrue(response.statusCode() / 100 == 2, response.statusCode() + " " + response.body());
        return response;
    }

    private static String key() { return UUID.randomUUID().toString(); }
}
