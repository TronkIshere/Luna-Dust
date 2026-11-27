package lunadust.server.coop;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lunadust.content.ContentJson;
import lunadust.server.ApiClient;
import lunadust.server.TestDatabase;
import lunadust.server.economy.Ledger;
import lunadust.server.expeditions.Expeditions;
import lunadust.runtime.HostedCoopExpedition;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"luna.test-endpoints=true", "luna.coop.fixture-seed=417"})
@Import(TestDatabase.class)
class CoopApiTest {
    @Value("${local.server.port}") int port;
    @Autowired JdbcClient jdbc;
    @Autowired Ledger ledger;
    @Autowired TransactionTemplate tx;
    @Autowired Expeditions expeditions;

    record Player(String id, String token) {}
    private static final Map<String, Object> ROSTER = Map.of("roster", List.of("knight_1", "rogue_2"));
    private static final Map<String, Object> EXPEDITION = Map.of("scenario_id", "expedition", "tier", "easy");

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
        String inventoryId = "account:" + host.id() + ":" + gear;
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
