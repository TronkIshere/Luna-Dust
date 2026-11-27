package lunadust.server.expeditions;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.http.HttpResponse;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import lunadust.content.ContentJson;
import lunadust.rules.ExpeditionConsequences.GearKind;
import lunadust.runtime.FallenGear;
import lunadust.server.ApiClient;
import lunadust.server.TestDatabase;
import lunadust.server.economy.Ledger;
import lunadust.server.web.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestDatabase.class)
class FallenRecoveryApiTest {
    private static final String PATH = "/recovery/v1/contracts";
    @Value("${local.server.port}") int port;
    @Autowired FallenRecoveryStore store;
    @Autowired Expeditions expeditions;
    @Autowired Settlements settlements;
    @Autowired JdbcClient jdbc;
    @Autowired Ledger ledger;
    @Autowired TransactionTemplate tx;

    private record Player(long id, String token) {}

    @Test
    void soloWipeKeepsItsMapAndReconcilesConcurrentRecoveryAndExpiry() throws Exception {
        var api = new ApiClient(port);
        var owner = player(api);
        var outsider = player(api);
        long id = tx.execute(status -> {
            var death = Map.of("member_id", "knight_1", "place", "room-2");
            var receipt = Map.of("ending", "party_wipe", "dust_awarded", 0, "deaths", List.of(death), "burns", List.of());
            settlements.project(owner.id(), Map.of("session_id", "solo-wipe", "view", Map.of("settlement", receipt)));
            return store.open(owner.id(), "solo-wipe", null, 1, origin());
        });
        String path = PATH + "/" + id;
        var listed = ok(call(api, owner, "GET", PATH, null));
        long remaining = ((Number) read(listed, "$.contracts[0].remaining_ms")).longValue();
        assertTrue(remaining > 3_580_000 && remaining <= 3_600_000);
        assertEquals(417, ((Number) read(listed, "$.contracts[0].seed")).intValue());
        assertEquals(404, call(api, outsider, "GET", path, null).statusCode());
        assertEquals("room-1", read(ok(call(api, owner, "POST", path + "/start", null)), "$.room_id"));
        assertEquals(409, call(api, owner, "POST", path + "/claim", Map.of("item_id", "blade")).statusCode());
        assertEquals(409, call(api, owner, "POST", path + "/move", Map.of("from", "room-1", "room_id", "missing")).statusCode());
        var move = Map.of("from", "room-1", "room_id", "room-2");
        assertEquals("room-2", read(ok(call(api, owner, "POST", path + "/move", move)), "$.room_id"));
        assertEquals("room-2", read(ok(call(api, owner, "POST", path + "/move", move)), "$.room_id"));
        try (var workers = Executors.newVirtualThreadPerTaskExecutor()) {
            var claim = Map.of("item_id", "blade");
            var first = workers.submit(() -> call(api, owner, "POST", path + "/claim", claim));
            var second = workers.submit(() -> call(api, owner, "POST", path + "/claim", claim));
            assertEquals("recovered", read(ok(first.get()), "$.state"));
            assertEquals("recovered", read(ok(second.get()), "$.state"));
        }
        assertEquals(1L, effectCount(id));
        tx.executeWithoutResult(status -> {
            var home = expeditions.detachedCompany(owner.id(), 0).tradeCompany(owner.id());
            assertTrue(home.inventory().gear().containsKey("account:" + owner.id() + ":blade"));
            assertEquals(0, home.dust());
        });
        jdbc.sql("UPDATE fallen_recovery_contracts SET expires_at = clock_timestamp() - interval '1 second' WHERE id = ?").param(id).update();
        assertEquals(409, call(api, owner, "POST", path + "/claim", Map.of("item_id", "coat")).statusCode());
        store.expireDue();
        store.expireDue();
        assertEquals(List.of("burned", "recovered"), store.items(id).stream().map(FallenRecoveryStore.Item::state).sorted().toList());
        assertEquals(List.of("coat"), jdbc.sql("SELECT item_id FROM item_burns WHERE account_id = ?")
                .param(owner.id()).query(String.class).list());
        assertEquals(1L, jdbc.sql("SELECT count(*) FROM chronicle_entries WHERE account_id = ?")
                .param(owner.id()).query(Long.class).single());
        assertTrue(ledger.reconcile().isEmpty());
    }

    @Test
    void exactSixtyMinuteBoundaryAndRollbackDoNotSkipOrDuplicateCustody() {
        var owner = player(new ApiClient(port));
        long id = tx.execute(status -> store.open(owner.id(), "boundary", null, 1, origin()));
        tx.executeWithoutResult(status -> store.enter(id, "room-2"));
        assertThrows(IllegalStateException.class, () -> tx.executeWithoutResult(status -> {
            var contract = store.contract(owner.id(), id, true);
            store.recover(contract, owner.id(), 0, "blade", contract.expiry().minusNanos(1_000_000));
            throw new IllegalStateException("Rollback the complete custody transaction");
        }));
        assertEquals(0L, effectCount(id));
        assertTrue(store.items(id).stream().allMatch(item -> item.state().equals("fallen")));
        tx.executeWithoutResult(status -> {
            var contract = store.contract(owner.id(), id, true);
            OffsetDateTime deadline = contract.expiry();
            assertThrows(ApiException.class, () -> store.recover(contract, owner.id(), 0, "coat", deadline));
            store.recover(contract, owner.id(), 0, "blade", deadline.minusNanos(1_000_000));
        });
        assertEquals(1L, effectCount(id));
        assertFalse(store.items(id).stream().anyMatch(item -> item.id().equals("coat") && item.state().equals("recovered")));
    }

    private static FallenGear.Origin origin() {
        var rooms = Map.of("room-1", Map.of("x", 0, "y", 0, "exits", Map.of("east", "room-2")),
                "room-2", Map.of("x", 1, "y", 0, "exits", Map.of("west", "room-1")));
        return new FallenGear.Origin(417, "expedition", "easy", Map.of("id", "fixture"), Map.of("entry", "room-1", "rooms", rooms),
                List.of(new FallenGear.Item("blade", "knight_sword", GearKind.WEAPON, "knight_1", "room-2"),
                        new FallenGear.Item("coat", "knight_mail", GearKind.ARMOR, "knight_1", "room-2")));
    }

    private long effectCount(long id) {
        return jdbc.sql("SELECT count(*) FROM fallen_recovery_effects WHERE contract_id = ?")
                .param(id).query(Long.class).single();
    }

    private static Player player(ApiClient api) {
        var login = ok(api.signUp(UUID.randomUUID() + "@example.test"));
        return new Player(Long.parseLong(read(login, "$.accountId")), read(login, "$.accessToken"));
    }

    private static HttpResponse<String> call(ApiClient api, Player player, String method, String path, Object body) {
        return api.call(method, path, body == null ? null : ContentJson.write(body), "Authorization", "Bearer " + player.token());
    }

    private static HttpResponse<String> ok(HttpResponse<String> response) {
        assertTrue(response.statusCode() / 100 == 2, response.statusCode() + " " + response.body());
        return response;
    }
}
