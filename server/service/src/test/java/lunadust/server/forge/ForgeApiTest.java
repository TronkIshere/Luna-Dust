package lunadust.server.forge;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lunadust.content.ContentJson;
import lunadust.rules.ExpeditionConsequences.GearKind;
import lunadust.runtime.ForgeWear;
import lunadust.runtime.TradeInventory;
import lunadust.server.ApiClient;
import lunadust.server.TestDatabase;
import lunadust.server.economy.Ledger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestDatabase.class)
class ForgeApiTest {
    @Value("${local.server.port}") int port;
    @Autowired Ledger ledger;
    @Autowired JdbcClient jdbc;

    @Test
    void batchesDebitGoldAndLootOnlyOnceAndConsumeOldestMoondew() {
        var api = new ApiClient(port);
        var login = api.signUp(UUID.randomUUID() + "@example.test");
        String token = read(login, "$.accessToken");
        long account = Long.parseLong(read(login, "$.accountId"));
        var blank = call(api, token, "GET", null, null);
        assertEquals(200, blank.statusCode(), blank.body());
        assertEquals(65, ((List<?>) read(blank, "$.recipes")).size());
        assertEquals(409, call(api, token, "POST", "{\"recipe\":\"L13\",\"batches\":1}", UUID.randomUUID().toString()).statusCode());

        credit(account, "a", List.of(ore("iron_ore", 6), ore("coal", 2), ore("moondew_stone", 2), ore("quartz", 2)));
        credit(account, "b", List.of(ore("moondew_stone", 2)));
        long bank = ledger.open("system:forge-test-emission", "system", null, "gold");
        long player = ledger.open("player:gold:" + account, "player", account, "gold");
        ledger.post("forge-test:" + account, "test credit", List.of(new Ledger.Leg(bank, -20), new Ledger.Leg(player, 20)));

        String key = UUID.randomUUID().toString();
        var first = call(api, token, "POST", "{\"recipe\":\"L01\",\"batches\":2}", key);
        assertEquals(200, first.statusCode(), first.body());
        assertEquals(first.body(), call(api, token, "POST", "{\"recipe\":\"L01\",\"batches\":2}", key).body());
        assertEquals(422, call(api, token, "POST", "{\"recipe\":\"L01\",\"batches\":1}", key).statusCode());
        assertEquals(409, call(api, token, "POST", "{\"recipe\":\"L01\",\"batches\":1}", UUID.randomUUID().toString()).statusCode());
        assertEquals(12L, ledger.balance(player));

        var refine = call(api, token, "POST", "{\"recipe\":\"L13\",\"batches\":1}", UUID.randomUUID().toString());
        assertEquals(200, refine.statusCode(), refine.body());
        assertEquals(9L, ledger.balance(player));
        credit(account, "c", List.of());
        credit(account, "d", List.of());
        var stock = (Map<?, ?>) read(call(api, token, "GET", null, null), "$.stock");
        assertEquals(Map.of("L01", 4, "L13", 1, "S01", 2, "S02", 2, "canto1:mineral_moondew_stone", 2, "canto1:mineral_quartz", 1), stock);
        credit(account, "e", List.of());
        stock = read(call(api, token, "GET", null, null), "$.stock");
        assertEquals(Map.of("L01", 4, "L13", 1, "S01", 2, "S02", 2, "canto1:mineral_quartz", 1), stock);
    }

    @Test
    void craftedWeaponAndSuppliesJoinTheAuthoritativeCompany() {
        var api = new ApiClient(port);
        var login = api.signUp(UUID.randomUUID() + "@example.test");
        String token = read(login, "$.accessToken");
        long account = Long.parseLong(read(login, "$.accountId"));
        credit(account, "forge-stock", List.of(ore("iron_ore", 3), ore("coal", 2), ore("flint", 1)));
        long bank = ledger.open("system:forge-test-emission", "system", null, "gold");
        long player = ledger.open("player:gold:" + account, "player", account, "gold");
        ledger.post("forge-test:" + account, "test credit", List.of(new Ledger.Leg(bank, -50), new Ledger.Leg(player, 50)));

        forge(api, token, "L01");
        forge(api, token, "K01");
        var weapon = forge(api, token, "V01");
        String id = ((List<String>) read(weapon, "$.gear_ids")).getFirst();
        var equip = api.call("POST", "/sanctuary/forge/maintenance", ContentJson.write(Map.of(
                "operation", "equip", "item", id, "member", "knight_1")),
                "Authorization", "Bearer " + token, "Idempotency-Key", UUID.randomUUID().toString());
        assertEquals(200, equip.statusCode(), equip.body());
        forge(api, token, "D01");
        var view = call(api, token, "GET", null, null);
        assertEquals("knight_1", ((List<?>) read(view, "$.equipment[?(@.id == '" + id + "')].member")).getFirst());
        assertEquals(30, ((List<?>) read(view, "$.equipment[?(@.id == '" + id + "')].wear.durability")).getFirst());
        assertEquals(2, (int) read(view, "$.stock.D01"));
        assertEquals(28L, ledger.balance(player));
        var supply = api.call("GET", "/sanctuary/provisions/v1", null, "Authorization", "Bearer " + token);
        assertEquals(2, (int) read(supply, "$.stock['canto1:forge_d01']"));

        String session = "field-craft";
        var start = expedition(api, token, session, 1, Map.of("type", "start_run", "scenario_id", "expedition",
                "party_ids", List.of("knight_1"), "supplies", List.of(Map.of("id", "canto1:forge_d01", "quantity", 2))));
        assertEquals(200, start.statusCode(), start.body());
        assertEquals("exploration", read(start, "$.view.type"), start.body());
        assertEquals(88, (int) read(start, "$.view.light"));
        var used = expedition(api, token, session, 2, Map.of("type", "use_field_item",
                "member_id", "knight_1", "item_id", "canto1:forge_d01"));
        assertEquals(200, used.statusCode(), used.body());
        assertEquals(100, (int) read(used, "$.view.light"));
        assertEquals(1, ((List<?>) read(used, "$.view.expedition.pack")).size());
        assertEquals("V01", read(used, "$.view.expedition.forge_gear[0].wear.recipe"));
        assertEquals(used.body(), expedition(api, token, session, 2, Map.of("type", "use_field_item",
                "member_id", "knight_1", "item_id", "canto1:forge_d01")).body());
    }

    @Test
    void repairAndSalvageAreAtomicAndRememberTheOriginalGearId() {
        var api = new ApiClient(port);
        var login = api.signUp(UUID.randomUUID() + "@example.test");
        String token = read(login, "$.accessToken");
        long account = Long.parseLong(read(login, "$.accountId"));
        String common = "account:" + account + ":forge:fixture:1";
        String scrap = "account:" + account + ":forge:fixture:2";
        var inventory = new TradeInventory(Map.of(
                common, new TradeInventory.Item("canto1:knight_longsword", GearKind.WEAPON, null, true, null,
                        ForgeWear.starter("knight_sword").lose(20)),
                scrap, new TradeInventory.Item("canto1:forge_v06", GearKind.WEAPON, null, true, null,
                        new ForgeWear("V06", 42, 0, 5, 0, 0, "S05"))),
                Map.of("canto1:forge_s01", 3), Set.of(), 0);
        jdbc.sql("""
                INSERT INTO forge_inventory_events (account_id, after_seq, request_key, operation, receipt, effect)
                VALUES (?, 0, 'fixture', 'craft', '{}'::jsonb, ?::jsonb)
                """).params(account, ContentJson.write(Map.of("inventory", inventory.snapshot(), "dust_delta", 0))).update();
        long bank = ledger.open("system:forge-test-emission", "system", null, "gold");
        long player = ledger.open("player:gold:" + account, "player", account, "gold");
        ledger.post("forge-test:" + account, "test credit", List.of(new Ledger.Leg(bank, -2), new Ledger.Leg(player, 2)));

        String retry = UUID.randomUUID().toString();
        var patch = maintain(api, token, "patch", common, retry);
        assertEquals(200, patch.statusCode(), patch.body());
        assertEquals(25, (int) read(patch, "$.wear.durability"));
        assertEquals(2, (int) read(patch, "$.wear.patches"));
        assertEquals(patch.body(), maintain(api, token, "patch", common, retry).body());
        var overhaul = maintain(api, token, "overhaul", common, UUID.randomUUID().toString());
        assertEquals(200, overhaul.statusCode(), overhaul.body());
        assertEquals(common, read(overhaul, "$.gear_id"));
        assertEquals(30, (int) read(overhaul, "$.wear.durability"));
        assertEquals(3, (int) read(overhaul, "$.wear.patches"));
        assertEquals(0L, ledger.balance(player));

        var salvaged = maintain(api, token, "salvage", scrap, UUID.randomUUID().toString());
        assertEquals(200, salvaged.statusCode(), salvaged.body());
        assertEquals(409, maintain(api, token, "salvage", scrap, UUID.randomUUID().toString()).statusCode());
        var view = call(api, token, "GET", null, null);
        Map<?, ?> stock = read(view, "$.stock");
        assertEquals(1, stock.get("canto1:mineral_deep_anchor_stone"));
        assertEquals(false, stock.containsKey("S01"));
    }

    private static HttpResponse<String> maintain(ApiClient api, String token, String operation, String id, String key) {
        return api.call("POST", "/sanctuary/forge/maintenance",
                ContentJson.write(Map.of("operation", operation, "item", id)),
                "Authorization", "Bearer " + token, "Idempotency-Key", key);
    }

    private static HttpResponse<String> expedition(ApiClient api, String token, String session, int seq, Map<String, Object> action) {
        var envelope = Map.of("type", "command_request", "request_id", "field-" + seq, "session_id", session,
                "expected_revision", seq - 1, "idempotency_key", "field-" + seq,
                "versions", Map.of("contract", "v2", "rules", "p3", "content", "p3"), "command", action);
        return api.post("/expeditions/" + session + "/commands", ContentJson.write(Map.of("seq", seq, "command", envelope)),
                "Authorization", "Bearer " + token);
    }

    private static HttpResponse<String> forge(ApiClient api, String token, String code) {
        var response = call(api, token, "POST", ContentJson.write(Map.of("recipe", code, "batches", 1)), UUID.randomUUID().toString());
        assertEquals(200, response.statusCode(), response.body());
        return response;
    }

    private static HttpResponse<String> call(ApiClient api, String token, String verb, String body, String key) {
        return key == null ? api.call(verb, "/sanctuary/forge", body, "Authorization", "Bearer " + token)
                : api.call(verb, "/sanctuary/forge", body, "Authorization", "Bearer " + token, "Idempotency-Key", key);
    }

    private void credit(long account, String run, List<Map<String, Object>> pack) {
        jdbc.sql("""
                INSERT INTO settlements (account_id, expedition_id, ending, dust_awarded, receipt)
                VALUES (?, ?, 'partial_extraction', 0, ?::jsonb)""")
                .params(account, run, ContentJson.write(Map.of("returned_pack", pack))).update();
    }

    private static Map<String, Object> ore(String item, int quantity) {
        return Map.of("id", "canto1:mineral_" + item, "kind", "mineral", "quantity", quantity);
    }
}
