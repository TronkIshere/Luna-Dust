package lunadust.server.forge;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lunadust.content.ContentJson;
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
        assertEquals(Map.of("L01", 4, "L13", 1, "canto1:mineral_moondew_stone", 2, "canto1:mineral_quartz", 1), stock);
        credit(account, "e", List.of());
        stock = read(call(api, token, "GET", null, null), "$.stock");
        assertEquals(Map.of("L01", 4, "L13", 1, "canto1:mineral_quartz", 1), stock);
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
