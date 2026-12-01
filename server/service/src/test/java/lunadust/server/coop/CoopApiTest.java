package lunadust.server.coop;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import lunadust.content.ContentJson;
import lunadust.server.ApiClient;
import lunadust.server.TestDatabase;
import lunadust.server.economy.Ledger;
import lunadust.server.expeditions.Expeditions;
import lunadust.runtime.HostedCoopExpedition;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"luna.test-endpoints=true", "luna.coop.fixture-seed=417", "luna.market.enabled=true",
                "luna.market.mineral-lock-seconds=0"})
@Import(TestDatabase.class)
class CoopApiTest {
    @Value("${local.server.port}") int port;
    @Autowired JdbcClient jdbc;
    @Autowired Ledger ledger;
    @Autowired TransactionTemplate tx;
    @Autowired Expeditions expeditions;
    @Autowired BountyOpportunities bounties;

    record Player(String id, String token) {}
    private static final Map<String, Object> ROSTER = Map.of("roster", List.of("knight_1", "rogue_2"));
    private static final Map<String, Object> EXPEDITION = Map.of("scenario_id", "expedition", "tier", "easy");

    @Test
    void coopMineBanksOnlyEachShareAndACraftedSupplyKeepsTheVeinOnResale() {
        var api = new ApiClient(port);
        var first = present(api);
        var second = present(api);
        String lobby = lobby(api, first, second);
        for (var member : List.of(first, second)) ok(call(api, member, "POST", lobby + "/ready", ROSTER, key()));
        var opened = ok(call(api, first, "POST", lobby + "/embark",
                Map.of("scenario_id", "canto1:root_mother", "tier", "easy"), key()));
        String run = read(opened, "$.expedition_id");
        String route = "/coop/v1/expeditions/" + run;
        long revision = finishStation(api, first, route, 0);
        move(api, first, route, revision++, "east");
        revision = finishStation(api, second, route, revision);
        var patrol = ok(call(api, first, "GET", route, null, key()));
        if ("encounter".equals(read(patrol, "$.view.expedition.feature"))) {
            patrol = command(api, first, route, Map.of("type", "approach", "member_id", "knight_1", "initiative", "party"));
            for (int turn = 0; turn < 70 && "combat".equals(read(patrol, "$.view.type")); turn++) {
                String owner = read(patrol, "$.turn_owner");
                patrol = battle(api, first.id().equals(owner) ? first : second, route, false);
            }
            assertEquals("exploration", read(patrol, "$.view.type"), patrol.body());
            revision = ApiClient.<Number>read(patrol, "$.revision").longValue();
        }
        move(api, second, route, revision++, "north");
        var junction = ok(call(api, first, "GET", route, null, key()));
        List<Map<String, Object>> deposits = read(junction, "$.view.expedition.mineral_deposits");
        var iron = deposits.stream().filter(row -> "canto1:mineral_iron_ore".equals(row.get("mineral"))).findFirst().orElseThrow();
        var flint = deposits.stream().filter(row -> "canto1:mineral_flint".equals(row.get("mineral"))).findFirst().orElseThrow();
        for (var member : List.of(first, second)) {
            List<?> pack = read(ok(call(api, member, "GET", route, null, key())), "$.view.expedition.pack");
            for (int slot = pack.size() - 1; slot >= 14; slot--) {
                ok(call(api, member, "POST", route + "/explore", Map.of("revision", revision++, "action",
                        Map.of("type", "discard", "slot", slot)), key()));
            }
        }
        for (var vein : List.of(iron, flint)) {
            ok(call(api, first, "POST", route + "/explore", Map.of("revision", revision++, "action",
                    Map.of("type", "mine", "deposit_id", vein.get("id"))), key()));
        }
        move(api, first, route, revision++, "west");
        revision = finishStation(api, second, route, revision);
        move(api, second, route, revision++, "east");
        move(api, first, route, revision++, "north");
        for (var member : List.of(first, second)) {
            ok(call(api, member, "POST", route + "/explore", Map.of("revision", revision++,
                    "action", Map.of("type", "extract")), key()));
        }
        long coop = Long.parseLong(run);
        var shares = jdbc.sql("""
                SELECT origin_account, sum(quantity) FROM material_lots
                WHERE coop_run = ? AND deposit_id = ? GROUP BY origin_account ORDER BY origin_account""")
                .params(coop, iron.get("id")).query((row, index) -> row.getLong(2)).list();
        assertEquals(2, shares.size());
        assertEquals(((Number) iron.get("quantity")).longValue(), shares.stream().mapToLong(Long::longValue).sum());
        assertTrue(Math.abs(shares.getFirst() - shares.getLast()) <= 1);
        long sellerId = jdbc.sql("SELECT min(origin_account) FROM material_lots WHERE coop_run = ? AND deposit_id = ?")
                .params(coop, flint.get("id")).query(Long.class).single();
        var seller = first.id().equals(Long.toString(sellerId)) ? first : second;
        var buyer = seller.equals(first) ? second : first;
        long buyerId = Long.parseLong(buyer.id());
        var coal = Map.of("returned_pack", List.of(Map.of("kind", "mineral", "id", "canto1:mineral_coal", "quantity", 1)));
        jdbc.sql("""
                INSERT INTO settlements (account_id, expedition_id, ending, dust_awarded, receipt)
                VALUES (?, 'provenance-neutral-coal', 'partial_extraction', 0, ?::jsonb)""")
                .params(sellerId, ContentJson.write(coal)).update();
        long bank = ledger.open("system:provenance-gold", "system", null, "gold");
        long sellerGold = ledger.open("player:gold:" + sellerId, "player", sellerId, "gold");
        ledger.post("provenance-gold:" + run, "test fixture", List.of(new Ledger.Leg(bank, -3), new Ledger.Leg(sellerGold, 3)));
        long buyerDust = ledger.open("player:" + buyerId, "player", buyerId);
        long source = ledger.open("system:provenance-dust", "system", null);
        tx.executeWithoutResult(status -> {
            ledger.post("provenance-dust:" + run, "test fixture", List.of(new Ledger.Leg(source, -2), new Ledger.Leg(buyerDust, 2)));
            var inventory = expeditions.detachedCompany(buyerId, 0).tradeCompany(buyerId).inventory().snapshot();
            jdbc.sql("""
                    INSERT INTO forge_inventory_events (account_id, after_seq, request_key, operation, receipt, effect)
                    VALUES (?, 0, 'provenance-test-dust', 'fixture', '{}'::jsonb, ?::jsonb)""")
                    .params(buyerId, ContentJson.write(Map.of("inventory", inventory, "dust_delta", 2))).update();
        });
        var crafted = ok(call(api, seller, "POST", "/sanctuary/forge", Map.of("recipe", "D01", "batches", 1), key()));
        Number output = read(crafted, "$.material_lot");
        String market = "/sanctuary/market/v1/listings";
        var order = ok(call(api, seller, "POST", market,
                Map.of("item", "canto1:forge_d01", "quantity", 1, "price_minor", 2_000_000), key()));
        Number id = read(order, "$.id");
        ok(call(api, buyer, "POST", market + "/" + id + "/buy", Map.of("price_minor", 2_000_000), key()));
        var resale = ok(call(api, buyer, "POST", market,
                Map.of("item", "canto1:forge_d01", "quantity", 1, "price_minor", 1_000_000), key()));
        Number resaleId = read(resale, "$.id");
        var proof = ok(call(api, buyer, "GET", market + "/" + resaleId + "/trace", null, key()));
        List<Map<String, Object>> rows = read(proof, "$.lots");
        assertTrue(rows.stream().anyMatch(row -> flint.get("id").equals(row.get("deposit")) && Boolean.TRUE.equals(row.get("coop"))));
        assertTrue(rows.stream().anyMatch(row -> output.equals(row.get("lot")) && "forge".equals(row.get("origin"))
                && ((Number) row.get("listed_quantity")).intValue() == 1));
        assertTrue(ledger.reconcile().isEmpty());
    }

    private long finishStation(ApiClient api, Player actor, String route, long revision) {
        var store = new CoopDecisionStore(jdbc);
        long expeditionId = Long.parseLong(route.substring(route.lastIndexOf('/') + 1));
        var start = jdbc.sql("SELECT clock_timestamp()").query(OffsetDateTime.class).single().toInstant().minusSeconds(600);
        for (int count = 0; count < 24; count++) {
            var view = ok(call(api, actor, "GET", route, null, key()));
            Map<String, Object> expedition = read(view, "$.view.expedition");
            if (!(expedition.get("ossuary_station") instanceof Map<?, ?> station)) return revision;
            var action = Map.of("type", "interact", "member_id", "knight_1", "supply_id", station.get("input"));
            long expected = revision++;
            var at = start.plusSeconds(20L * count);
            // Replay the twenty-second rope and counterweight beats without waiting in the shell.
            tx.executeWithoutResult(status -> {
                assertEquals(expected, store.lockExpedition(expeditionId).orElseThrow());
                store.explore(expeditionId, expected, Map.of("account", Long.parseLong(actor.id()),
                        "at", at.toString(), "action", action), null);
            });
        }
        throw new AssertionError("Station remained in the way");
    }

    @ParameterizedTest
    @ValueSource(strings = {"canto1:root_mother", "expedition"})
    void recruitedPriestessCarriesTheSameForgedHolyRodIntoSoloAndCoop(String route) {
        var api = new ApiClient(port);
        var owner = present(api);
        long account = Long.parseLong(owner.id());
        var sanctuary = ok(call(api, owner, "POST", "/expeditions/queries", Map.of(
                "type", "query_request", "request_id", "priestess-recruits", "session_id", "sanctuary",
                "versions", Map.of("contract", "v2", "rules", "p3", "content", "p3"),
                "query", Map.of("type", "get_sanctuary")), key()));
        List<String> offers = read(sanctuary, "$.view.recruits[?(@.role == 'priestess')].id");
        assertEquals(List.of("priestess-wayfarer-1"), offers);
        assertEquals(5, ((List<?>) read(sanctuary, "$.view.recruits")).size());
        var recruit = Map.<String, Object>of("type", "recruit", "recruit_id", offers.getFirst());
        var recruited = soloCommand(api, owner, "sanctuary", 1, 0, recruit);
        List<String> priestesses = read(recruited, "$.view.roster[?(@.role == 'priestess')].id");
        assertEquals(1, priestesses.size());
        String priestess = priestesses.getFirst();
        assertEquals(recruited.body(), soloCommand(api, owner, "sanctuary", 1, 0, recruit).body());
        assertEquals(4, ((List<?>) read(recruited, "$.view.recruits")).size());

        var minerals = List.of(Map.of("id", "canto1:mineral_copper_ore", "kind", "mineral", "quantity", 3),
                Map.of("id", "canto1:mineral_coal", "kind", "mineral", "quantity", 1));
        jdbc.sql("""
                INSERT INTO settlements (account_id, expedition_id, ending, dust_awarded, receipt)
                VALUES (?, 'holy-rod-fixture', 'partial_extraction', 0, ?::jsonb)
                """).params(account, ContentJson.write(Map.of("returned_pack", minerals))).update();
        long bank = ledger.open("system:forge-priestess-fixture", "system", null, "gold");
        long user = ledger.open("player:gold:" + account, "player", account, "gold");
        ledger.post("forge-priestess-fixture:" + account, "forge fixture",
                List.of(new Ledger.Leg(bank, -19), new Ledger.Leg(user, 19)));
        HttpResponse<String> forged = null;
        for (String recipe : List.of("L02", "K02", "V05")) {
            forged = ok(call(api, owner, "POST", "/sanctuary/forge", Map.of("recipe", recipe, "batches", 1), key()));
        }
        List<String> gear = read(forged, "$.gear_ids");
        String rod = gear.getFirst();
        assertEquals(0, ledger.balance(user));
        assertEquals(409, call(api, owner, "POST", "/sanctuary/forge/maintenance",
                Map.of("operation", "equip", "item", rod, "member", "knight_1"), key()).statusCode());
        ok(call(api, owner, "POST", "/sanctuary/forge/maintenance",
                Map.of("operation", "equip", "item", rod, "member", priestess), key()));

        String session = "priestess-solo";
        var solo = soloCommand(api, owner, session, 2, 0, Map.of("type", "start_run", "scenario_id", route, "tier", "easy",
                "party_ids", List.of("knight_1", priestess), "supplies", List.of()));
        List<String> soloParty = read(solo, "$.view.expedition.party[*].id");
        assertTrue(soloParty.contains(priestess));
        assertRod(solo, priestess, rod);
        var soloMetadata = ok(call(api, owner, "GET", "/expeditions/" + session + "/presentation/v1?revision=1", null, key()));
        assertEquals(rod, read(soloMetadata, "$.metadata.equipment." + priestess + ".weapon.id"));
        soloCommand(api, owner, session, 3, 1, Map.of("type", "desperate_retreat"));

        var leader = present(api);
        String lobby = lobby(api, leader, owner);
        ok(call(api, leader, "POST", lobby + "/ready", ROSTER, key()));
        ok(call(api, owner, "POST", lobby + "/ready", Map.of("roster", List.of("knight_1", priestess)), key()));
        var started = ok(call(api, leader, "POST", lobby + "/embark", Map.of("scenario_id", route, "tier", "easy"), key()));
        String base = "/coop/v1/expeditions/" + read(started, "$.expedition_id");
        var joined = ok(call(api, owner, "GET", base, null, key()));
        List<String> coopParty = read(joined, "$.view.expedition.party[*].id");
        assertTrue(coopParty.contains(priestess));
        assertRod(joined, priestess, rod);
        var ownMetadata = ok(call(api, owner, "GET", base + "/presentation/v1?revision=0", null, key()));
        assertEquals(rod, read(ownMetadata, "$.metadata.equipment." + priestess + ".weapon.id"));
        assertEquals("canto1:priestess_holy_rod", read(ownMetadata, "$.metadata.equipment." + priestess + ".weapon.template_id"));

        if (route.equals("expedition")) {
            for (var member : List.of(leader, owner)) {
                walk(api, member, base, "south");
                walk(api, member, base, "west");
            }
            command(api, leader, base, Map.of("type", "approach", "member_id", "knight_1", "initiative", "party"));
            String actor = owner.id() + ":" + priestess;
            for (int decision = 0; decision < 8; decision++) {
                var state = ok(call(api, owner, "GET", base, null, key()));
                String turn = read(state, "$.turn_owner");
                if (actor.equals(read(state, "$.view.active_actor_id"))) {
                    assertEquals(owner.id(), turn);
                    String strike = "canto1:priestess_rod_strike";
                    List<String> targets = read(state, "$.view.actions[?(@.skill_id == '" + strike + "')].target_ids[*]");
                    assertFalse(targets.isEmpty());
                    Number encounter = read(state, "$.encounter_id"), turnId = read(state, "$.decision_id");
                    var played = ok(call(api, owner, "POST", base + "/decide", Map.of(
                            "encounter_id", encounter, "decision_id", turnId,
                            "action", Map.of("type", "use_skill", "skill_id", strike, "target_id", targets.getFirst())), key()));
                    List<String> acted = read(played, "$.events[?(@.type == 'action_resolved' && @.actor_id == '" + actor + "')].skill_id");
                    assertTrue(acted.contains(strike));
                    return;
                }
                battle(api, turn.equals(owner.id()) ? owner : leader, base, true);
            }
            throw new AssertionError("The Priestess did not receive a turn in the shared encounter");
        }
    }

    private static void assertRod(HttpResponse<String> view, String priestess, String serial) {
        List<Map<String, Object>> gear = read(view, "$.view.expedition.forge_gear");
        var rod = gear.stream().filter(row -> serial.equals(row.get("id"))).findFirst().orElseThrow();
        assertEquals(priestess, rod.get("member_id"));
        assertEquals("V05", ((Map<?, ?>) rod.get("wear")).get("recipe"));
        assertEquals(30, ((Map<?, ?>) rod.get("wear")).get("durability"));
    }

    private static HttpResponse<String> soloCommand(ApiClient api, Player player, String session, int seq, int revision,
                                                      Map<String, Object> action) {
        String key = session + "-" + seq;
        var envelope = Map.of("type", "command_request", "request_id", key, "session_id", session,
                "versions", Map.of("contract", "v2", "rules", "p3", "content", "p3"),
                "expected_revision", revision, "idempotency_key", key, "command", action);
        return ok(call(api, player, "POST", "/expeditions/" + session + "/commands",
                Map.of("seq", seq, "command", envelope), key));
    }

    @Test
    void forgedSuppliesStayWithTheirCoopOwnerAndSettleExactlyOnce() {
        var api = new ApiClient(port);
        var host = present(api);
        var guest = present(api);
        long account = Long.parseLong(host.id());
        var resources = List.of(Map.of("id", "canto1:mineral_flint", "kind", "mineral", "quantity", 1),
                Map.of("id", "canto1:mineral_coal", "kind", "mineral", "quantity", 1));
        jdbc.sql("""
                INSERT INTO settlements (account_id, expedition_id, ending, dust_awarded, receipt)
                VALUES (?, 'supplies-fixture', 'partial_extraction', 0, ?::jsonb)
                """).params(account, ContentJson.write(Map.of("returned_pack", resources))).update();
        long bank = ledger.open("system:forge-coop-fixture", "system", null, "gold");
        long user = ledger.open("player:gold:" + account, "player", account, "gold");
        ledger.post("forge-coop-fixture:" + account, "forge fixture",
                List.of(new Ledger.Leg(bank, -3), new Ledger.Leg(user, 3)));
        ok(call(api, host, "POST", "/sanctuary/forge", Map.of("recipe", "D01", "batches", 1), key()));
        String lobby = lobby(api, host, guest);
        ok(call(api, guest, "POST", lobby + "/ready", ROSTER, key()));
        String item = "canto1:forge_d01";
        ok(call(api, host, "POST", lobby + "/ready",
                Map.of("roster", ROSTER.get("roster"), "supplies", List.of(Map.of("id", item, "quantity", 2))), key()));
        var start = ok(call(api, host, "POST", lobby + "/embark", EXPEDITION, key()));
        String base = "/coop/v1/expeditions/" + read(start, "$.expedition_id");
        List<String> guestPack = read(ok(call(api, guest, "GET", base, null, key())), "$.view.expedition.pack[*].id");
        assertFalse(guestPack.contains(item));
        var action = Map.of("revision", 0, "action", Map.of("type", "use_field_item", "member_id", "knight_1", "item_id", item));
        assertEquals(409, call(api, guest, "POST", base + "/explore", action, key()).statusCode());
        String request = key();
        var accepted = ok(call(api, host, "POST", base + "/explore", action, request));
        assertEquals(100, (int) read(accepted, "$.view.light"));
        assertEquals(accepted.body(), ok(call(api, host, "POST", base + "/explore", action, request)).body());
        var ended = ok(call(api, host, "POST", base + "/explore",
                Map.of("revision", 1, "action", Map.of("type", "desperate_retreat")), key()));
        assertEquals(1, (int) read(ended, "$.view.settlement.consumed_coop_supplies['" + item + "']"));
        var provisions = ok(call(api, host, "GET", "/sanctuary/provisions/v1", null, key()));
        Map<?, ?> stock = read(provisions, "$.stock");
        assertEquals(1, stock.get(item));
    }

    @Test
    void sharesAnOssuaryVeinAndBanksBothSharesExactlyOnce() {
        var api = new ApiClient(port);
        var host = present(api);
        var guest = present(api);
        var players = List.of(host, guest);
        String lobby = lobby(api, host, guest);
        for (var player : players) ok(call(api, player, "POST", lobby + "/ready", ROSTER, key()));
        var embarked = ok(call(api, host, "POST", lobby + "/embark",
                Map.of("scenario_id", "canto1:root_mother", "tier", "easy"), key()));
        String run = read(embarked, "$.expedition_id");
        String route = "/coop/v1/expeditions/" + run;
        finishMiningRouteStation(api, host, route, Long.parseLong(run));
        walk(api, host, route, "east");
        finishMiningRouteStation(api, guest, route, Long.parseLong(run));
        var state = ok(call(api, host, "GET", route, null, key()));
        if ("encounter".equals(read(state, "$.view.expedition.feature"))) {
            state = command(api, host, route, Map.of("type", "approach", "member_id", "knight_1", "initiative", "party"));
            for (int turn = 0; turn < 70 && "combat".equals(read(state, "$.view.type")); turn++) {
                String owner = read(state, "$.turn_owner");
                state = battle(api, host.id().equals(owner) ? host : guest, route, false);
            }
            assertEquals("exploration", read(state, "$.view.type"), state.body());
        }
        walk(api, guest, route, "north");
        var annex = ok(call(api, host, "GET", route, null, key()));
        assertEquals("p1", read(annex, "$.view.room_id"));
        String iron = "canto1:mineral_iron_ore";
        var veinPath = "$.view.expedition.mineral_deposits[?(@.mineral == '" + iron + "')]";
        List<String> depositIds = read(annex, veinPath + ".id");
        List<Number> amounts = read(annex, veinPath + ".quantity");
        assertEquals(1, depositIds.size());
        int initial = amounts.getFirst().intValue();
        for (var player : players) {
            List<?> pack = read(ok(call(api, player, "GET", route, null, key())), "$.view.expedition.pack");
            if (pack.size() == 16) command(api, player, route, Map.of("type", "discard", "slot", 15));
        }
        var ready = ok(call(api, host, "GET", route, null, key()));
        Number mineRevision = read(ready, "$.revision");
        var mine = Map.of("revision", mineRevision, "action", Map.of("type", "mine", "deposit_id", depositIds.getFirst()));
        String hostKey = key();
        String guestKey = key();
        var hostMine = CompletableFuture.supplyAsync(() -> call(api, host, "POST", route + "/explore", mine, hostKey));
        var guestMine = CompletableFuture.supplyAsync(() -> call(api, guest, "POST", route + "/explore", mine, guestKey));
        var hostResult = hostMine.join();
        var guestResult = guestMine.join();
        boolean hostWon = hostResult.statusCode() == 200;
        var accepted = ok(hostWon ? hostResult : guestResult);
        assertEquals(409, (hostWon ? guestResult : hostResult).statusCode());
        var retry = call(api, hostWon ? host : guest, "POST", route + "/explore", mine, hostWon ? hostKey : guestKey);
        assertEquals(accepted.body(), ok(retry).body());
        int[] shares = new int[players.size()];
        for (int i = 0; i < players.size(); i++) {
            var pack = ok(call(api, players.get(i), "GET", route, null, key()));
            List<Number> quantities = read(pack, "$.view.expedition.pack[?(@.id == '" + iron + "')].quantity");
            shares[i] = quantities.getFirst().intValue();
        }
        assertEquals(initial, shares[0] + shares[1]);
        assertTrue(Math.abs(shares[0] - shares[1]) <= 1);

        walk(api, host, route, "west");
        finishMiningRouteStation(api, guest, route, Long.parseLong(run));
        walk(api, guest, route, "east");
        walk(api, host, route, "north");
        for (int i = 0; i < players.size(); i++) {
            var player = players.get(i);
            var camp = ok(call(api, player, "GET", route, null, key()));
            assertEquals("c1", read(camp, "$.view.room_id"));
            Number exitRevision = read(camp, "$.revision");
            var extract = Map.of("revision", exitRevision, "action", Map.of("type", "extract"));
            String exitKey = key();
            var result = ok(call(api, player, "POST", route + "/explore", extract, exitKey));
            assertEquals(result.body(), ok(call(api, player, "POST", route + "/explore", extract, exitKey)).body());
            assertEquals("partial_extraction", read(result, "$.view.settlement.ending"));
            List<Number> banked = read(result, "$.view.settlement.returned_pack[?(@.id == '" + iron + "')].quantity");
            assertEquals(List.of(shares[i]), banked);
            var stored = jdbc.sql("""
                    SELECT count(*) FROM settlements WHERE account_id = ? AND receipt->>'ending' = 'partial_extraction'
                    """).param(Long.parseLong(player.id())).query(Long.class).single();
            assertEquals(1L, stored);
            var sanctuary = ok(call(api, player, "POST", "/expeditions/queries", Map.of(
                    "type", "query_request", "request_id", "banked-minerals", "session_id", "sanctuary",
                    "versions", Map.of("contract", "v2", "rules", "p3", "content", "p3"),
                    "query", Map.of("type", "get_sanctuary")), key()));
            List<Number> stash = read(sanctuary, "$.view.mineral_stash[?(@.id == '" + iron + "')].quantity");
            assertEquals(List.of(shares[i]), stash);
        }
        System.out.printf("OSSUARY INTEGRATED MINING PASS %d iron ore split %d/%d and banked once per account%n",
                initial, shares[0], shares[1]);
    }

    private void finishMiningRouteStation(ApiClient api, Player actor, String route, long expedition) {
        var journal = new CoopDecisionStore(jdbc);
        var now = jdbc.sql("SELECT clock_timestamp()").query(OffsetDateTime.class).single().toInstant();
        for (int beat = 0; beat < 24; beat++) {
            var current = ok(call(api, actor, "GET", route, null, key()));
            Map<String, Object> room = read(current, "$.view.expedition");
            if (!(room.get("ossuary_station") instanceof Map<?, ?> station)) return;
            Number revision = read(current, "$.revision");
            var at = now.minusSeconds(600).plusSeconds(20L * beat);
            var action = Map.of("type", "interact", "member_id", "knight_1", "supply_id", station.get("input"));
            // Fast-forward the authored station pauses using the ordinary co-op replay journal.
            tx.executeWithoutResult(status -> {
                assertEquals(revision.longValue(), journal.lockExpedition(expedition).orElseThrow());
                journal.explore(expedition, revision.longValue(), Map.of("account", Long.parseLong(actor.id()),
                        "at", at.toString(), "action", action), null);
            });
        }
        throw new AssertionError("Ossuary station was still active after 24 beats.");
    }

    @Test
    void partyChecksTwoRostersThenBothClientsReconstructOneRunAndEachCompanySettlesOnce() {
        var api = new ApiClient(port);
        var host = present(api);
        var guest = present(api);
        var outsider = present(api);
        String lobby = lobby(api, host, guest);
        assertEquals(400, call(api, host, "POST", lobby + "/ready", Map.of("roster", List.of("knight_1", "rogue_2", "dustreader_4")), key()).statusCode());
        assertEquals(404, call(api, outsider, "POST", lobby + "/ready", ROSTER, key()).statusCode());
        ok(call(api, host, "POST", lobby + "/ready", ROSTER, key()));
        assertEquals(409, call(api, host, "POST", lobby + "/embark", EXPEDITION, key()).statusCode());
        assertEquals(0L, active(host));
        ok(call(api, guest, "POST", lobby + "/ready", ROSTER, key()));
        assertEquals(404, call(api, guest, "POST", lobby + "/embark", EXPEDITION, key()).statusCode());
        String embarkKey = key();
        var start = ok(call(api, host, "POST", lobby + "/embark", EXPEDITION, embarkKey));
        assertEquals(start.body(), ok(call(api, host, "POST", lobby + "/embark", EXPEDITION, embarkKey)).body());
        String run = read(start, "$.expedition_id");
        String base = "/coop/v1/expeditions/" + run;
        assertEquals(run, read(ok(call(api, guest, "GET", "/coop/v1/current", null, key())), "$.expedition_id"));
        assertEquals(404, call(api, outsider, "GET", base, null, key()).statusCode());
        String projection = base + "/presentation/v1?revision=0";
        var hostData = ok(call(api, host, "GET", projection, null, key()));
        var guestData = ok(call(api, guest, "GET", projection, null, key()));
        assertEquals(host.id(), read(hostData, "$.account"));
        assertEquals(guest.id(), read(guestData, "$.account"));
        assertEquals(run, read(hostData, "$.expedition"));
        assertTrue(read(hostData, "$.metadata.equipment.knight_1.weapon.id") instanceof String);
        assertTrue(read(guestData, "$.metadata.equipment.rogue_2.armour.template_id") instanceof String);
        assertEquals(404, call(api, outsider, "GET", projection, null, key()).statusCode());
        assertEquals(409, call(api, host, "GET", base + "/presentation/v1?revision=1", null, key()).statusCode());
        assertEquals(0, ((Number) read(ok(call(api, host, "GET", base, null, key())), "$.revision")).intValue());
        assertEquals(1L, active(host));
        assertEquals(1L, active(guest));

        var leave = Map.of("revision", 0, "action", Map.of("type", "desperate_retreat"));
        String leaveKey = key();
        var settled = ok(call(api, host, "POST", base + "/explore", leave, leaveKey));
        assertEquals("complete", read(settled, "$.view.type"));
        assertEquals(settled.body(), ok(call(api, host, "POST", base + "/explore", leave, leaveKey)).body());
        assertEquals(0L, active(host));
        assertEquals(1L, active(guest));
        assertEquals(1, ((Number) read(ok(call(api, guest, "GET", base, null, key())), "$.revision")).intValue());
        var guestLeave = Map.of("revision", 1, "action", Map.of("type", "desperate_retreat"));
        ok(call(api, guest, "POST", base + "/explore", guestLeave, key()));
        assertEquals(0L, active(guest));
        for (Player account : List.of(host, guest)) {
            long id = Long.parseLong(account.id());
            assertEquals(1L, jdbc.sql("SELECT count(*) FROM settlements WHERE account_id = ?").param(id).query(Long.class).single());
            assertEquals(1L, jdbc.sql("SELECT count(*) FROM coop_company_settlements WHERE account_id = ?").param(id).query(Long.class).single());
            var get = Map.of("type", "query_request", "request_id", "home", "session_id", "home",
                    "versions", Map.of("contract", "v2", "rules", "p3", "content", "p3"), "query", Map.of("type", "get_sanctuary"));
            var home = ok(call(api, account, "POST", "/expeditions/queries", get, key()));
            List<?> history = read(home, "$.view.settlements");
            assertEquals(1, history.size());
        }
        assertTrue(ledger.reconcile().isEmpty());
    }

    @Test
    void aPairKeepsLayoutHistoryAndMineralTurnsAcrossNewParties() {
        verifyPairLayoutHistory("canto1:tide_eye_matriarch", "12");
        verifyPairLayoutHistory("canto1:tidewarden", "12");
    }

    private void verifyPairLayoutHistory(String scenario, String version) {
        var api = new ApiClient(port);
        var first = present(api);
        var second = present(api);
        var layoutVariants = new java.util.HashSet<Integer>();
        var roomPlans = new java.util.HashSet<>();
        var start = Map.of("scenario_id", scenario, "tier", "medium");
        for (int draw = 0; draw < 3; draw++) {
            Player host = draw % 2 == 0 ? first : second;
            Player guest = host.equals(first) ? second : first;
            String lobby = lobby(api, host, guest);
            ok(call(api, host, "POST", lobby + "/ready", ROSTER, key()));
            ok(call(api, guest, "POST", lobby + "/ready", ROSTER, key()));
            var opened = ok(call(api, host, "POST", lobby + "/embark", start, key()));
            String run = read(opened, "$.expedition_id");
            String base = "/coop/v1/expeditions/" + run;
            var resumed = ok(call(api, guest, "GET", base, null, key()));
            assertEquals("a1", read(resumed, "$.view.room_id"));
            var rows = ApiClient.<List<String>>read(opened, "$.view.expedition.room_plan.rows");
            assertEquals(rows, ApiClient.<List<String>>read(resumed, "$.view.expedition.room_plan.rows"));
            assertTrue(roomPlans.add(rows));
            int variant = jdbc.sql("SELECT (pinned_inputs->>'layout_variant')::int FROM coop_expeditions WHERE id = ?")
                    .param(Long.parseLong(run)).query(Integer.class).single();
            assertTrue(layoutVariants.add(variant));
            assertEquals(version, jdbc.sql("SELECT pinned_inputs->>'layout_version' FROM coop_expeditions WHERE id = ?")
                    .param(Long.parseLong(run)).query(String.class).single());
            String mineralTurns = jdbc.sql("SELECT (pinned_inputs->'mineral_odd_v1')::text FROM coop_expeditions WHERE id = ?")
                    .param(Long.parseLong(run)).query(String.class).single();
            assertEquals(draw == 0 ? Map.of() : Map.of("canto1:mineral_iron_ore", Long.parseLong(second.id())),
                    ContentJson.read(mineralTurns));
            int revision = 0;
            if (draw == 0) {
                // The runtime test covers the split. Seed an append-only exploration event to test its carry-over.
                var store = new CoopDecisionStore(jdbc);
                long expedition = Long.parseLong(run);
                tx.executeWithoutResult(status -> {
                    long current = store.lockExpedition(expedition).orElseThrow();
                    store.explore(expedition, current, Map.of("account", Long.parseLong(host.id()), "at", store.now().toString(),
                            "action", Map.of("type", "discard", "slot", 15),
                            "mineral_odd", Map.of("canto1:mineral_iron_ore", Long.parseLong(second.id()))), null);
                });
                revision = 1;
            }
            ok(call(api, host, "POST", base + "/explore", Map.of("revision", revision, "action", Map.of("type", "desperate_retreat")), key()));
            ok(call(api, guest, "POST", base + "/explore", Map.of("revision", revision + 1, "action", Map.of("type", "desperate_retreat")), key()));
            ok(call(api, host, "POST", "/sanctuary/enter", null, key()));
            ok(call(api, guest, "POST", "/sanctuary/enter", null, key()));
            ok(call(api, host, "POST", "/parties/current/leave", null, key()));
        }
    }

    @Test
    void boardDepartureRejectsStalePapersAndCrewsAndIsolatesTwoExpeditions() {
        var api = new ApiClient(port);
        var staff = present(api);
        var host = present(api);
        var guest = present(api);
        var otherHost = present(api);
        var otherGuest = present(api);
        var solo = present(api);
        String board = "/sanctuary/quest-board/v1";
        String route = "canto1:root_mother";
        jdbc.sql("UPDATE accounts SET roles = array_append(roles, 'ADMIN') WHERE id = ?")
                .param(Long.parseLong(staff.id())).update();
        var terms = Map.<String, Object>of("audience", "public", "subject_id", route,
                "expires_at", Instant.now().plusSeconds(3600).toString(),
                "content", Map.of("en", Map.of("title", "Ossuary Well", "summary", "Ossuary Well", "body", "Prepare to depart.")));
        var publicPost = new java.util.HashMap<>(terms);
        publicPost.put("kind", "expedition");
        String paperId = read(ok(call(api, staff, "POST", board + "/posts", publicPost, key())), "$.id");
        String paper = board + "/posts/" + paperId;
        assertEquals(route, read(ok(call(api, solo, "GET", paper + "/preparation", null, key())), "$.route"));
        String session = "board-solo-" + key();
        var request = Map.of("type", "command_request", "request_id", "start", "session_id", session,
                "expected_revision", 0, "idempotency_key", "start", "versions", Map.of("contract", "v2", "rules", "p3", "content", "p3"),
                "command", Map.of("type", "start_run", "scenario_id", route, "tier", "easy",
                        "party_ids", List.of("knight_1", "rogue_2", "barber_surgeon_3", "dustreader_4"), "supplies", List.of()));
        var command = Map.of("seq", 1, "command", request, "quest_paper_id", paperId);
        var soloRun = ok(call(api, solo, "POST", "/expeditions/" + session + "/commands", command, key()));
        assertEquals("exploration", read(soloRun, "$.view.type"));

        String party = read(ok(call(api, host, "POST", board + "/parties", null, key())), "$.id");
        var recruiting = new java.util.HashMap<>(terms);
        recruiting.put("kind", "recruitment");
        recruiting.put("party_id", party);
        String recruitment = board + "/posts/" + ApiClient.<String>read(
                ok(call(api, host, "POST", board + "/posts", recruiting, key())), "$.id");
        assertEquals("board_party_required", read(call(api, guest, "GET", recruitment + "/preparation", null, key()), "$.code"));
        String priorCrew = read(ok(call(api, host, "GET", paper + "/preparation", null, key())), "$.party_revision");
        String app = board + "/applications/" + ApiClient.<String>read(
                ok(call(api, guest, "POST", recruitment + "/applications", null, key())), "$.id");
        ok(call(api, host, "POST", app + "/approve", null, key()));
        ok(call(api, guest, "POST", app + "/confirm", null, key()));
        var firstLobby = "/coop/v1/parties/" + party;
        var secondLobby = lobby(api, otherHost, otherGuest);
        String firstCrew = read(ok(call(api, host, "GET", paper + "/preparation", null, key())), "$.party_revision");
        String secondCrew = read(ok(call(api, otherHost, "GET", paper + "/preparation", null, key())), "$.party_revision");
        assertNotEquals(priorCrew, firstCrew);
        assertEquals(firstCrew, read(ok(call(api, guest, "GET", recruitment + "/preparation", null, key())), "$.party_revision"));

        var firstBody = Map.of("scenario_id", route, "tier", "easy", "quest_paper_id", paperId, "party_revision", firstCrew);
        var secondBody = Map.of("scenario_id", route, "tier", "easy", "quest_paper_id", paperId, "party_revision", secondCrew);
        assertEquals(400, call(api, host, "POST", firstLobby + "/ready", Map.of("roster", List.of("knight_1", "knight_1")), key()).statusCode());
        for (var player : List.of(host, guest)) ok(call(api, player, "POST", firstLobby + "/ready", ROSTER, key()));
        for (var player : List.of(otherHost, otherGuest)) ok(call(api, player, "POST", secondLobby + "/ready", ROSTER, key()));
        assertEquals(404, boardEmbark(api, guest, firstLobby, firstBody, key()).statusCode());
        assertEquals("board_party_changed", read(boardEmbark(api, host, firstLobby,
                Map.of("scenario_id", route, "tier", "easy", "quest_paper_id", paperId, "party_revision", priorCrew), key()), "$.code"));
        var wrongRoute = new java.util.HashMap<>(firstBody);
        wrongRoute.put("scenario_id", "expedition");
        assertEquals("board_paper_unavailable", read(boardEmbark(api, host, firstLobby, wrongRoute, key()), "$.code"));
        String intent = key();
        var first = ok(boardEmbark(api, host, firstLobby, firstBody, intent));
        String firstRun = read(first, "$.expedition_id");
        String secondRun = read(ok(boardEmbark(api, otherHost, secondLobby, secondBody, key())), "$.expedition_id");
        assertNotEquals(firstRun, secondRun);
        assertEquals(firstRun, read(ok(call(api, guest, "GET", "/coop/v1/current", null, key())), "$.expedition_id"));
        assertEquals(secondRun, read(ok(call(api, otherGuest, "GET", "/coop/v1/current", null, key())), "$.expedition_id"));
        ok(call(api, staff, "POST", paper + "/close", Map.of("reason", "End of fixture"), key()));
        assertEquals("board_paper_unavailable", read(call(api, staff, "GET", paper + "/preparation", null, key()), "$.code"));
        assertEquals(first.body(), ok(boardEmbark(api, host, firstLobby, firstBody, intent)).body());
        assertEquals("board_paper_unavailable", read(call(api, staff, "POST", "/expeditions/" + session + "/commands", command, key()), "$.code"));
        for (Map.Entry<String, List<Player>> group : Map.of(firstRun, List.of(host, guest), secondRun, List.of(otherHost, otherGuest)).entrySet()) {
            String path = "/coop/v1/expeditions/" + group.getKey();
            assertEquals(0, ((Number) read(ok(call(api, group.getValue().getFirst(), "GET", path, null, key())), "$.revision")).intValue());
            for (int i = 0; i < group.getValue().size(); i++) {
                Player player = group.getValue().get(i);
                ok(call(api, player, "POST", path + "/explore", Map.of("revision", i, "action", Map.of("type", "desperate_retreat")), key()));
                assertEquals(1L, count("coop_company_settlements", player));
                assertEquals(1L, count("settlements", player));
            }
        }
    }

    private HttpResponse<String> boardEmbark(ApiClient api, Player player, String lobby, Map<String, String> body, String key) {
        String packs = expeditions.activePacks().entrySet().stream().map(entry -> entry.getKey() + "=" + entry.getValue())
                .collect(java.util.stream.Collectors.joining(","));
        return api.call("POST", lobby + "/embark", ContentJson.write(body), "Authorization", "Bearer " + player.token(),
                "Idempotency-Key", key, "X-Content-Packs", packs);
    }

    @Test
    void activeEncounterRejectsLateArrivalAndWipeRecordsOnlyItsOwnersLosses() {
        var api = new ApiClient(port);
        var host = present(api);
        var guest = present(api);
        String lobby = lobby(api, host, guest);
        for (var player : List.of(host, guest)) ok(call(api, player, "POST", lobby + "/ready", ROSTER, key()));
        String id = read(ok(call(api, host, "POST", lobby + "/embark", EXPEDITION, key())), "$.expedition_id");
        String path = "/coop/v1/expeditions/" + id;
        move(api, host, path, 0, "south");
        move(api, host, path, 1, "west");
        var approach = Map.of("type", "approach", "member_id", "knight_1", "initiative", "party");
        var combat = ok(call(api, host, "POST", path + "/explore", Map.of("revision", 2, "action", approach), key()));
        assertEquals("combat", read(combat, "$.view.type"));
        move(api, guest, path, 3, "south");
        move(api, guest, path, 4, "west");
        var late = call(api, guest, "POST", path + "/explore", Map.of("revision", 5, "action", approach), key());
        assertEquals(409, late.statusCode());
        assertEquals("coop_encounter_already_started", read(late, "$.code"));
        for (int turn = 0; turn < 70 && "combat".equals(read(combat, "$.view.type")); turn++) {
            long encounter = ((Number) read(combat, "$.encounter_id")).longValue();
            long decision = ((Number) read(combat, "$.decision_id")).longValue();
            combat = ok(call(api, host, "POST", path + "/decide", Map.of("encounter_id", encounter, "decision_id", decision,
                    "action", Map.of("type", "pass_turn")), key()));
        }
        assertEquals("party_wipe", read(combat, "$.view.settlement.ending"));
        assertEquals(0L, active(host));
        assertEquals(1L, active(guest));
        assertEquals(2L, count("chronicle_entries", host));
        assertEquals(0L, count("chronicle_entries", guest));
        assertEquals(1L, count("coop_company_settlements", host));
        assertEquals(0L, count("coop_company_settlements", guest));
        assertEquals(0, ((List<?>) read(ok(call(api, host, "GET", "/recovery/v1/contracts", null, key())), "$.contracts")).size());
        var guestRoom = ok(call(api, guest, "GET", path, null, key()));
        long revision = ((Number) read(guestRoom, "$.revision")).longValue();
        List<String> corpse = read(guestRoom, "$.view.expedition.peer_corpse_gear[*].id");
        assertFalse(corpse.isEmpty());
        String gear = corpse.getFirst();
        ok(call(api, guest, "POST", path + "/explore", Map.of("revision", revision++, "action", Map.of("type", "discard", "slot", 0)), key()));
        var loot = Map.of("type", "loot_corpse", "item_id", gear);
        String lootKey = key();
        var claim = Map.of("revision", revision++, "action", loot);
        var claimed = ok(call(api, guest, "POST", path + "/explore", claim, lootKey));
        assertEquals(claimed.body(), ok(call(api, guest, "POST", path + "/explore", claim, lootKey)).body());
        String inventoryId = lunadust.runtime.FallenGear.inventoryId(Long.parseLong(host.id()), gear);
        List<String> carried = read(ok(call(api, guest, "GET", path, null, key())), "$.view.expedition.pack[*].id");
        assertEquals(1L, carried.stream().filter(inventoryId::equals).count());
        assertEquals(409, call(api, guest, "POST", path + "/explore", Map.of("revision", revision, "action", loot), key()).statusCode());
        ok(call(api, guest, "POST", path + "/explore", Map.of("revision", revision, "action", Map.of("type", "desperate_retreat")), key()));
        assertEquals(1L, count("fallen_recovery_effects", guest));
        assertEquals(0L, count("fallen_recovery_effects", host));
        tx.executeWithoutResult(status -> {
            var account = Long.parseLong(guest.id());
            var inventory = expeditions.detachedCompany(account, 0).tradeCompany(account).inventory();
            assertTrue(inventory.gear().containsKey(inventoryId));
            assertFalse(inventory.supplies().containsKey(inventoryId));
        });
        var recoveryPath = "/recovery/v1/contracts";
        var listing = ok(call(api, host, "GET", recoveryPath, null, key()));
        assertEquals(1, ((List<?>) read(listing, "$.contracts")).size());
        String contract = read(listing, "$.contracts[0].id");
        assertEquals(409, call(api, host, "POST", recoveryPath + "/" + contract + "/claim", Map.of("item_id", gear), key()).statusCode());
        var home = Map.of("type", "query_request", "request_id", "home", "session_id", "home",
                "versions", Map.of("contract", "v2", "rules", "p3", "content", "p3"), "query", Map.of("type", "get_sanctuary"));
        List<String> burns = read(ok(call(api, host, "POST", "/expeditions/queries", home, key())), "$.view.settlements[*].burns[*].source");
        assertFalse(burns.contains("fallen"));
        assertTrue(ledger.reconcile().isEmpty());
    }

    private static void move(ApiClient api, Player player, String path, long revision, String direction) {
        ok(call(api, player, "POST", path + "/explore", Map.of("revision", revision, "action", Map.of("type", "move", "exit_id", direction)), key()));
    }

    @Test
    void storesSeparateAndJointEncountersWithReducedSurvivorRosters() {
        var api = new ApiClient(port);
        var host = present(api);
        var guest = present(api);
        String lobby = lobby(api, host, guest);
        for (var player : List.of(host, guest)) ok(call(api, player, "POST", lobby + "/ready", ROSTER, key()));
        String key = read(ok(call(api, host, "POST", lobby + "/embark", EXPEDITION, key())), "$.expedition_id");
        long expedition = Long.parseLong(key);
        long initiator = Long.parseLong(host.id());
        var store = new CoopDecisionStore(jdbc);
        tx.executeWithoutResult(status -> {
            long revision = store.lockExpedition(expedition).orElseThrow();
            var survivor = host.id() + ":knight_1";
            store.explore(expedition, revision, Map.of("fixture", "separate after loss"),
                    new HostedCoopExpedition.Encounter(1, "room-1", initiator, List.of(survivor), null));
            store.explore(expedition, revision + 1, Map.of("fixture", "joint after loss"),
                    new HostedCoopExpedition.Encounter(2, "room-2", initiator,
                            List.of(survivor, guest.id() + ":knight_1", guest.id() + ":rogue_2"), null));
        });
        assertEquals(List.of(1, 3), jdbc.sql("""
                SELECT jsonb_array_length(frozen_actors) FROM coop_encounters WHERE expedition_id = ? ORDER BY id""")
                .param(expedition).query(Integer.class).list());
    }

    @Test
    void sharedCurioCanBeClaimedOnlyOnceAndOverflowGoesToTheEligibleCompanion() {
        var api = new ApiClient(port);
        for (boolean overflow : List.of(false, true)) {
            var host = present(api);
            var guest = present(api);
            String lobby = lobby(api, host, guest);
            for (var player : List.of(host, guest)) ok(call(api, player, "POST", lobby + "/ready", ROSTER, key()));
            String id = read(ok(call(api, host, "POST", lobby + "/embark", EXPEDITION, key())), "$.expedition_id");
            String path = "/coop/v1/expeditions/" + id;
            move(api, host, path, 0, "south");
            move(api, guest, path, 1, "south");
            long revision = 2;
            if (overflow) {
                ok(call(api, guest, "POST", path + "/explore", Map.of("revision", revision++, "action", Map.of("type", "discard", "slot", 0)), key()));
                // At seed 417 this return visit makes the unaided Curio check succeed while the host's pack stays full.
                move(api, host, path, revision++, "north");
                move(api, host, path, revision++, "south");
            }
            var interact = overflow ? Map.of("type", "interact", "member_id", "rogue_2")
                    : Map.of("type", "interact", "member_id", "rogue_2", "supply_id", "key");
            var claimed = ok(call(api, host, "POST", path + "/explore", Map.of("revision", revision++, "action", interact), key()));
            var duplicate = call(api, guest, "POST", path + "/explore", Map.of("revision", revision,
                    "action", Map.of("type", "interact", "member_id", "rogue_2")), key());
            assertEquals(409, duplicate.statusCode());
            assertEquals("coop_interaction_unavailable", read(duplicate, "$.code"));
            List<String> hostPack = read(claimed, "$.view.expedition.pack[*].id");
            List<String> guestPack = read(ok(call(api, guest, "GET", path, null, key())), "$.view.expedition.pack[*].id");
            assertEquals(1L, (overflow ? guestPack : hostPack).stream().filter("watch_relic"::equals).count());
            assertFalse((overflow ? hostPack : guestPack).contains("watch_relic"));
        }
    }

    @Test
    void hostedAbandonmentRequiresAnIssuedWarningAndHonorsAgreedExtraction() {
        verifyHostedExtraction(Extraction.CONFIRMED);
        verifyHostedExtraction(Extraction.AGREED);
        verifyHostedExtraction(Extraction.RECONNECTING);
    }

    private enum Extraction { CONFIRMED, AGREED, RECONNECTING }

    private void verifyHostedExtraction(Extraction outcome) {
        var api = new ApiClient(port);
        var leaving = present(api);
        var partner = present(api);
        String lobby = lobby(api, leaving, partner);
        for (var player : List.of(leaving, partner)) ok(call(api, player, "POST", lobby + "/ready", ROSTER, key()));
        String id = read(ok(call(api, leaving, "POST", lobby + "/embark", EXPEDITION, key())), "$.expedition_id");
        String path = "/coop/v1/expeditions/" + id;
        for (var player : List.of(leaving, partner)) {
            for (String direction : List.of("south", "west")) walk(api, player, path, direction);
        }
        var approach = Map.<String, Object>of("type", "approach", "member_id", "knight_1", "initiative", "party");
        var combat = command(api, leaving, path, approach);
        for (int turn = 0; turn < 70 && "combat".equals(read(combat, "$.view.type")); turn++) {
            Player actor = leaving.id().equals(read(combat, "$.turn_owner")) ? leaving : partner;
            combat = battle(api, actor, path, false);
        }
        assertEquals("exploration", read(combat, "$.view.type"));
        for (var player : List.of(leaving, partner)) {
            for (String direction : List.of("west", "south")) walk(api, player, path, direction);
        }
        command(api, leaving, path, Map.of("type", "interact", "member_id", "rogue_2"));
        command(api, partner, path, Map.of("type", "interact", "member_id", "rogue_2"));
        walk(api, partner, path, "east");
        walk(api, leaving, path, "west");
        combat = command(api, leaving, path, approach);
        for (int turn = 0; turn < 70 && "combat".equals(read(combat, "$.view.type")); turn++) {
            combat = battle(api, leaving, path, false);
        }
        assertEquals("exploration", read(combat, "$.view.type"));
        for (String direction : List.of("south", "west", "south")) walk(api, leaving, path, direction);
        assertEquals("room-8", read(ok(call(api, leaving, "GET", path, null, key())), "$.view.room_id"));
        assertEquals(0L, bountyCount(id));

        combat = command(api, partner, path, approach);
        for (int turn = 0; turn < 65 && !combat.body().contains("\"assistance_available\":true")
                && "combat".equals(read(combat, "$.view.type")); turn++) combat = battle(api, partner, path, true);
        assertEquals(true, read(combat, "$.assistance_available"));
        String assistance = "/bounties/v1/expeditions/" + id + "/assistance";
        ok(call(api, partner, "POST", assistance, Map.of("kind", "request"), key()));
        if (outcome == Extraction.RECONNECTING) {
            jdbc.sql("""
                    UPDATE bounty_coop_presence SET seen_at = clock_timestamp() - interval '5 seconds'
                    WHERE expedition_id = ? AND account_id = ?""")
                    .params(Long.parseLong(id), Long.parseLong(partner.id())).update();
            assertEquals("complete", read(command(api, leaving, path, Map.of("type", "extract")), "$.view.type"));
            assertEquals(0L, bountyCount(id));
            return;
        }
        assertEquals(409, call(api, partner, "POST", assistance, Map.of("kind", "agree", "confirmation", "unissued"), key()).statusCode());
        var warning = command(api, leaving, path, Map.of("type", "extract", "bounty_confirmation", "unissued"));
        String token = read(warning, "$.bounty_warning.confirmation");
        assertEquals("exploration", read(warning, "$.view.type"));
        assertEquals(0L, bountyCount(id));
        var offered = ok(call(api, partner, "GET", path, null, key()));
        assertEquals(token, read(offered, "$.extraction_offer"));
        if (outcome == Extraction.AGREED) ok(call(api, partner, "POST", assistance, Map.of("kind", "agree", "confirmation", token), key()));
        var accepted = command(api, leaving, path, Map.of("type", "extract", "bounty_confirmation", token));
        assertEquals("complete", read(accepted, "$.view.type"));
        assertEquals(outcome == Extraction.CONFIRMED ? 1L : 0L, bountyCount(id));
        if (outcome == Extraction.CONFIRMED) {
            assertEquals(1L, jdbc.sql("""
                    SELECT count(*) FROM bounty_contracts c JOIN coop_events e
                        ON (c.expedition_id, c.extraction_revision) = (e.expedition_id, e.revision)
                    WHERE c.expedition_id = ? AND e.event->'action'->>'bounty_confirmation' = ?""")
                    .params(Long.parseLong(id), token).query(Long.class).single());
        }
    }

    private long bountyCount(String id) {
        return jdbc.sql("SELECT count(*) FROM bounty_contracts WHERE expedition_id = ?")
                .param(Long.parseLong(id)).query(Long.class).single();
    }

    private HttpResponse<String> command(ApiClient api, Player player, String path, Map<String, Object> action) {
        Number revision = read(ok(call(api, player, "GET", path, null, key())), "$.revision");
        return ok(call(api, player, "POST", path + "/explore", Map.of("revision", revision, "action", action), key()));
    }

    private void walk(ApiClient api, Player player, String path, String direction) {
        command(api, player, path, Map.of("type", "move", "exit_id", direction));
    }

    private HttpResponse<String> battle(ApiClient api, Player player, String path, boolean pass) {
        var state = ok(call(api, player, "GET", path, null, key()));
        Number encounter = read(state, "$.encounter_id");
        Number decision = read(state, "$.decision_id");
        List<Map<String, Object>> actions = read(state, "$.view.actions");
        List<String> enemies = read(state, "$.view.combatants[?(@.side == 'enemy')].id");
        var action = Map.<String, Object>of("type", "pass_turn");
        if (!pass) for (var skill : actions) {
            var target = ((List<?>) skill.get("target_ids")).stream().filter(enemies::contains).findFirst();
            if (target.isPresent()) {
                action = Map.of("type", "use_skill", "skill_id", skill.get("skill_id"), "target_id", target.get());
                break;
            }
        }
        return ok(call(api, player, "POST", path + "/decide", Map.of("encounter_id", encounter, "decision_id", decision,
                "action", action), key()));
    }

    @Test
    void bountyNeedsScopedAssistanceAndPaysAValidTwoAccountHuntOnlyOnce() {
        var api = new ApiClient(port);
        var wanted = present(api);
        var partner = present(api);
        var hunter = present(api);
        String contract = qualifyFixture(api, wanted, partner, true);
        String papers = "/sanctuary/quest-board/v1/posts";
        jdbc.sql("UPDATE accounts SET roles = array_append(roles, 'ADMIN') WHERE id = ?")
                .param(Long.parseLong(partner.id())).update();
        var posting = call(api, partner, "POST", papers, Map.of("kind","bounty","audience","public","subject_id",contract,
                "expires_at",Instant.now().plusSeconds(3600).toString(),
                "content",Map.of("en",Map.of("title","Bounty","summary","Sanctuary warrant","body","Visit the bounty area."))),key());
        assertEquals(201, posting.statusCode(), posting.body());
        String paper = papers + "/" + ApiClient.<String>read(posting, "$.id");
        var published = ok(call(api,hunter,"GET",paper,null,key()));
        assertEquals(contract,read(published,"$.subject_id"));
        assertEquals(wanted.id(), read(published,"$.facts[0].value"));
        assertEquals("40 Gold", read(published,"$.facts[2].value"));
        String board = "/bounties/v1";
        assertEquals(409, call(api, hunter, "POST", board + "/contracts/" + contract + "/claim", null, key()).statusCode());
        assertEquals(409, call(api, wanted, "POST", board + "/contracts/" + contract + "/claim", null, key()).statusCode());
        for (var player : List.of(hunter, wanted)) ok(call(api, player, "POST", board + "/area", ROSTER, key()));
        String startKey = key();
        String claimPath = board + "/contracts/" + contract + "/claim";
        ok(call(api, wanted, "POST", "/sanctuary/leave", null, key()));
        ok(call(api, wanted, "POST", "/sanctuary/enter", null, key()));
        assertEquals(false, read(ok(call(api, hunter, "GET", board + "/board", null, key())), "$.contracts[0].wanted_ready"));
        assertEquals(409, call(api, hunter, "POST", claimPath, null, key()).statusCode());
        ok(call(api, wanted, "POST", board + "/area", ROSTER, key()));
        var concurrent = CompletableFuture.supplyAsync(() -> call(api, hunter, "POST", claimPath, null, startKey));
        var game = ok(call(api, hunter, "POST", claimPath, null, startKey));
        assertEquals(game.body(), ok(concurrent.join()).body());
        assertEquals(409, call(api, hunter, "POST", claimPath, null, key()).statusCode());
        String id = read(game, "$.id");
        String path = board + "/hunts/" + id;
        assertEquals(404, call(api, partner, "GET", path, null, key()).statusCode());
        long winner = Long.parseLong(hunter.id());
        var initial = game;
        String firstActor = read(initial, "$.turn_owner");
        Player spectator = firstActor.equals(hunter.id()) ? wanted : hunter;
        assertEquals(409, call(api, spectator, "POST", path + "/decide", Map.of("revision", 0, "action", Map.of("type", "pass_turn")), key()).statusCode());
        assertEquals(0, ((Number) read(ok(call(api, wanted, "GET", path, null, key())), "$.revision")).intValue());
        Map<String, Object> last = null;
        String finalKey = "";
        Player actor = hunter;
        for (int turn = 0; turn < 80 && "active".equals(read(game, "$.state")); turn++) {
            String owner = read(game, "$.turn_owner");
            actor = hunter.id().equals(owner) ? hunter : wanted;
            game = ok(call(api, actor, "GET", path, null, key()));
            List<Map<String, Object>> options = read(game, "$.view.actions");
            var action = actor == hunter ? attack(options, wanted.id()) : Map.<String, Object>of("type", "pass_turn");
            last = Map.of("revision", ((Number) read(game, "$.revision")).longValue(), "action", action);
            finalKey = key();
            var decidedBy = actor;
            var payload = last;
            var decisionKey = finalKey;
            var retry = CompletableFuture.supplyAsync(() -> call(api, decidedBy, "POST", path + "/decide", payload, decisionKey));
            game = ok(call(api, actor, "POST", path + "/decide", last, finalKey));
            assertEquals(game.body(), ok(retry.join()).body());
        }
        assertEquals("hunter_won", read(game, "$.state"));
        assertEquals("closed", read(ok(call(api,hunter,"GET",paper,null,key())),"$.status"));
        assertEquals(game.body(), ok(call(api, actor, "POST", path + "/decide", last, finalKey)).body());
        assertEquals(409, call(api, actor, "POST", path + "/decide", last, key()).statusCode());
        assertEquals(40, ((Number) read(ok(call(api, hunter, "GET", path, null, key())), "$.payout_gold")).intValue());
        assertEquals(1L, count("bounty_payouts", hunter));
        assertEquals(200, jdbc.sql("SELECT remaining_gold FROM bounty_budget WHERE version=1").query(Integer.class).single());
        assertEquals(0L, count("chronicle_entries", hunter));
        assertEquals(0L, count("chronicle_entries", wanted));
        tx.executeWithoutResult(status -> assertEquals(0, expeditions.detachedCompany(winner, 0).tradeCompany(winner).dust()));
        String second = qualifyFixture(api, wanted, partner, false);
        ok(call(api, wanted, "POST", board + "/area", ROSTER, key()));
        assertEquals(409, call(api, hunter, "POST", board + "/contracts/" + second + "/claim", null, key()).statusCode());
        assertTrue(ledger.reconcile().isEmpty());
    }

    private String qualifyFixture(ApiClient api, Player wanted, Player partner, boolean checkExclusions) {
        ok(call(api, wanted, "POST", "/sanctuary/enter", null, key()));
        ok(call(api, partner, "POST", "/sanctuary/enter", null, key()));
        var state = ok(call(api, wanted, "GET", "/coop/v1/current", null, key()));
        String lobby = "forming".equals(read(state, "$.status")) ? "/coop/v1/parties/" + read(state, "$.party_id") : lobby(api, wanted, partner);
        for (var player : List.of(wanted, partner)) ok(call(api, player, "POST", lobby + "/ready", ROSTER, key()));
        long expedition = Long.parseLong(read(ok(call(api, wanted, "POST", lobby + "/embark", EXPEDITION, key())), "$.expedition_id"));
        long leaving = Long.parseLong(wanted.id());
        long abandoned = Long.parseLong(partner.id());
        Instant now = Instant.parse("2026-11-28T00:00:00Z");
        String result = tx.execute(status -> {
            var coops = new CoopDecisionStore(jdbc);
            long revision = coops.lockExpedition(expedition).orElseThrow();
            coops.explore(expedition, revision, Map.of("fixture", "active encounter"),
                    new HostedCoopExpedition.Encounter(1, "room-2", abandoned, List.of(abandoned + ":knight_1", abandoned + ":rogue_2"), null));
            if (checkExclusions) assertTrue(bounties.warning(expedition, 1, leaving, abandoned, 1, now).isEmpty());
            bounties.signal(expedition, 1, abandoned, 1, "request", null);
            if (checkExclusions) {
                jdbc.sql("UPDATE bounty_coop_presence SET seen_at = ? WHERE expedition_id = ? AND account_id = ?")
                        .params(OffsetDateTime.parse("2026-11-27T23:59:45Z"), expedition, abandoned).update();
                assertTrue(bounties.warning(expedition, 1, leaving, abandoned, 1, now).isEmpty());
                assertTrue(bounties.warning(expedition, 1, leaving, abandoned, 1, now.plusSeconds(15).minusNanos(1000)).isEmpty());
                assertFalse(bounties.signal(expedition, 1, abandoned, 1, "agree", "unissued"));
                var issued = bounties.issue(expedition, bounties.warning(expedition, 1, leaving, abandoned, 1, now.plusSeconds(15)).orElseThrow());
                assertFalse(bounties.signal(expedition, 2, abandoned, 1, "agree", issued.confirmation()));
                assertTrue(bounties.signal(expedition, 1, abandoned, 1, "agree", issued.confirmation()));
                assertTrue(bounties.warning(expedition, 1, leaving, abandoned, 1, now.plusSeconds(15)).isEmpty());
                assertTrue(bounties.warning(expedition, 2, leaving, abandoned, 1, now.plusSeconds(15)).isPresent());
                bounties.signal(expedition, 1, abandoned, 1, "withdraw", null);
                assertTrue(bounties.warning(expedition, 1, leaving, abandoned, 1, now.plusSeconds(15)).isEmpty());
                bounties.signal(expedition, 1, abandoned, 1, "request", null);
            }
            var warning = bounties.issue(expedition, bounties.warning(expedition, 1, leaving, abandoned, 1, now.plusSeconds(45)).orElseThrow());
            coops.explore(expedition, 1, Map.of("fixture", "confirmed early extraction", "confirmation", warning.confirmation()), null);
            bounties.open(expedition, 2, warning);
            jdbc.sql("UPDATE coop_expedition_members SET released_at=clock_timestamp() WHERE expedition_id = ?").param(expedition).update();
            jdbc.sql("UPDATE coop_expeditions SET phase='settled' WHERE id = ?").param(expedition).update();
            return jdbc.sql("SELECT id::text FROM bounty_contracts WHERE expedition_id = ?").param(expedition).query(String.class).single();
        });
        ok(call(api, wanted, "POST", "/sanctuary/enter", null, key()));
        ok(call(api, wanted, "POST", "/parties/current/leave", null, key()));
        return result;
    }

    private static Map<String, Object> attack(List<Map<String, Object>> options, String enemyPrefix) {
        for (var skill : options) {
            for (Object target : (List<?>) skill.get("target_ids")) {
                if (target.toString().startsWith(enemyPrefix + ":")) {
                    return Map.of("type", "use_skill", "skill_id", skill.get("skill_id"), "target_id", target);
                }
            }
        }
        return Map.of("type", "pass_turn");
    }

    private long count(String table, Player player) {
        return jdbc.sql("SELECT count(*) FROM " + table + " WHERE account_id = ?").param(Long.parseLong(player.id())).query(Long.class).single();
    }

    private static String lobby(ApiClient api, Player host, Player guest) {
        var invitation = ok(call(api, host, "POST", "/sanctuary/invitations", Map.of("to", guest.id()), key()));
        String invite = read(invitation, "$.id");
        var accepted = ok(call(api, guest, "POST", "/sanctuary/invitations/" + invite + "/accept", null, key()));
        String party = read(accepted, "$.id");
        return "/coop/v1/parties/" + party;
    }

    private long active(Player player) {
        return jdbc.sql("SELECT count(*) FROM coop_expedition_members WHERE account_id = ? AND released_at IS NULL")
                .param(Long.parseLong(player.id())).query(Long.class).single();
    }

    private static Player present(ApiClient api) {
        var login = ok(api.signUp(key() + "@example.test"));
        var player = new Player(read(login, "$.accountId"), read(login, "$.accessToken"));
        ok(call(api, player, "POST", "/sanctuary/enter", null, key()));
        return player;
    }

    private static HttpResponse<String> call(ApiClient api, Player player, String method, String path, Object body, String key) {
        return api.call(method, path, body == null ? null : ContentJson.write(body), "Authorization", "Bearer " + player.token(), "Idempotency-Key", key);
    }

    private static HttpResponse<String> ok(HttpResponse<String> response) {
        assertTrue(response.statusCode() / 100 == 2, response.statusCode() + " " + response.body());
        return response;
    }

    private static String key() { return UUID.randomUUID().toString(); }
}
