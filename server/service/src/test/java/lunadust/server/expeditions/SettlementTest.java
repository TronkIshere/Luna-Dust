package lunadust.server.expeditions;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lunadust.content.ContentJson;
import lunadust.server.ApiClient;
import lunadust.server.TestDatabase;
import lunadust.server.economy.Ledger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

/** #91: effectively-once settlement of the authoritative receipt into ledger, Chronicle, burns and settlements. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestDatabase.class)
class SettlementTest {

    @Value("${local.server.port}") int port;
    @Autowired Settlements settlements;
    @Autowired JdbcClient jdbc;
    @Autowired Ledger ledger;
    @Autowired TransactionTemplate tx;
    @Autowired PrometheusMeterRegistry metrics;

    @AfterEach
    void clearFaults() {
        settlements.faults = step -> { };
    }

    private long newAccount() {
        return jdbc.sql("INSERT INTO accounts (email, password_hash) VALUES (gen_random_uuid() || '@example.test', 'x') RETURNING id")
                .query(Long.class).single();
    }

    /** Rows owned by one account, as one comparable string. */
    private String state(long account) {
        return String.join(" | ",
                jdbc.sql("SELECT coalesce(string_agg(expedition_id || ':' || ending || ':' || dust_awarded, ',' ORDER BY expedition_id), '') FROM settlements WHERE account_id = ?").param(account).query(String.class).single(),
                jdbc.sql("SELECT count(*)::text FROM chronicle_entries WHERE account_id = ?").param(account).query(String.class).single(),
                jdbc.sql("SELECT count(*)::text FROM item_burns WHERE account_id = ?").param(account).query(String.class).single(),
                jdbc.sql("SELECT coalesce((SELECT balance FROM ledger_accounts WHERE code = ?), 0)::text").param("player:" + account).query(String.class).single(),
                jdbc.sql("SELECT count(*)::text FROM audit_log WHERE actor_account_id = ? AND action = 'expedition.settled'").param(account).query(String.class).single());
    }

    private long outcomes(long account) {
        return jdbc.sql("SELECT count(*) FROM telemetry_events WHERE account_id = ? AND event = 'expedition_outcome'")
                .param(account).query(Long.class).single();
    }

    /** A reply whose view carries a GDD §9 receipt, in the authority's receipt shape. */
    private static Map<String, Object> reply(String expedition, String ending, int dust, int deaths, int burns) {
        List<Object> dead = new java.util.ArrayList<>();
        List<Object> burned = new java.util.ArrayList<>();
        for (int i = 0; i < deaths; i++) {
            dead.add(Map.of("character", "Name " + i, "member_id", "knight_" + i, "portrait", "p", "history", List.of(),
                    "cause", "combat", "place", "room-3", "epitaph", "e"));
        }
        for (int i = 0; i < burns; i++) {
            burned.add(Map.of("item", "knight_sword", "item_id", "item-" + i, "source", "death", "quantity", 1, "member_id", "knight_0"));
        }
        Map<String, Object> receipt = Map.of("ending", ending, "dust_awarded", dust, "deaths", dead, "burns", burned,
                "secured_loot", List.of(), "forfeited_loot", List.of(), "returned_pack", List.of(), "recovered_gear", List.of(),
                "equipped_gear", List.of(), "survivors", List.of());
        return Map.of("session_id", expedition, "view", Map.of("ending", ending, "settlement", receipt));
    }

    private void settle(long account, Map<String, Object> reply) {
        tx.executeWithoutResult(s -> settlements.project(account, reply));
    }

    @Test
    void balanceEndpointRequiresAuthenticationAndShowsSeparateCurrencies() {
        ApiClient api = new ApiClient(port);
        var login = api.signUp(UUID.randomUUID() + "@example.test");
        String token = read(login, "$.accessToken");
        long account = Long.parseLong(read(login, "$.accountId"));
        settle(account, reply("balance-run", "partial_extraction", 5, 0, 0));
        var balances = api.call("GET", "/economy/v1/balances", null, "Authorization", "Bearer " + token);
        assertEquals(200, balances.statusCode());
        assertEquals(40, ((Number) read(balances, "$.gold")).intValue());
        assertEquals(5, ((Number) read(balances, "$.luna_dust")).intValue());
        assertEquals(401, api.call("GET", "/economy/v1/balances", null).statusCode());
    }

    @Test
    void goldAwardsAreAtomicAndRetriesDoNotDuplicateThem() {
        long account = newAccount();
        var receipt = reply("gold-run", "full_extraction", 0, 0, 0);
        settlements.faults = step -> { if (step.equals("settlement")) throw new IllegalStateException("injected"); };
        assertThrows(IllegalStateException.class, () -> settle(account, receipt));
        assertEquals(0L, jdbc.sql("SELECT count(*) FROM gold_expedition_awards WHERE account_id = ?")
                .param(account).query(Long.class).single());
        settlements.faults = step -> { };
        settle(account, receipt);
        settle(account, receipt);
        assertEquals(100, ledger.balance(ledger.open("player:gold:" + account, "player", account, "gold")));
        assertEquals(1L, jdbc.sql("SELECT count(*) FROM gold_expedition_awards WHERE account_id = ?")
                .param(account).query(Long.class).single());
        assertEquals(List.of(), ledger.reconcile());
    }

    @Test
    void everyRowOfTheEndingsTableIsSettled() {
        long account = newAccount();
        // GDD §9: extraction with objective (full LD), without (partial LD), Desperate Retreat (none), party wipe (none, burns).
        settle(account, reply("full", "full_extraction", 30, 0, 0));
        settle(account, reply("partial", "partial_extraction", 12, 1, 2));
        settle(account, reply("retreat", "desperate_retreat", 0, 0, 1));
        settle(account, reply("wipe", "party_wipe", 0, 4, 4));
        assertEquals("full:full_extraction:30,partial:partial_extraction:12,retreat:desperate_retreat:0,wipe:party_wipe:0 | 5 | 7 | 42 | 4",
                state(account));
        assertEquals(0, jdbc.sql("SELECT count(*) FROM settlements WHERE account_id = ? AND dust_awarded = 0 AND ledger_tx IS NOT NULL")
                .param(account).query(Long.class).single(), "no ledger transaction without an award");
        assertEquals(List.of(), ledger.reconcile());
    }

    @Test
    void duplicateSettlementsChangeNothing() {
        long account = newAccount();
        Map<String, Object> wipe = reply("wipe", "party_wipe", 0, 2, 3);
        Map<String, Object> full = reply("full", "full_extraction", 25, 0, 0);
        settle(account, wipe);
        settle(account, full);
        String once = state(account);
        settle(account, wipe);
        settle(account, full);
        assertEquals(once, state(account));
        assertEquals(1, jdbc.sql("SELECT count(*) FROM ledger_transactions WHERE idempotency_key = ?")
                .param("settlement:" + account + ":full").query(Long.class).single());
    }

    @Test
    void aCrashAfterAnyStepRollsBackAndTheRetryReachesTheSameState() {
        long clean = newAccount();
        settle(clean, reply("exp", "partial_extraction", 12, 1, 2));
        String expected = state(clean);
        for (String step : Settlements.STEPS) {
            long account = newAccount();
            settlements.faults = s -> {
                if (s.equals(step)) {
                    assertEquals(1, metrics.get("luna.settlement.pending").longTaskTimer().activeTasks());
                    assertTrue(metrics.scrape().contains("luna_settlement_pending_seconds_max"));
                    throw new IllegalStateException("injected crash after " + step);
                }
            };
            assertThrows(IllegalStateException.class, () -> settle(account, reply("exp", "partial_extraction", 12, 1, 2)), step);
            assertEquals(0, metrics.get("luna.settlement.pending").longTaskTimer().activeTasks());
            assertEquals("| 0 | 0 | 0 | 0", state(account).trim(), "nothing survives a crash after " + step);
            settlements.faults = s -> { };
            settle(account, reply("exp", "partial_extraction", 12, 1, 2));
            assertEquals(0, metrics.get("luna.settlement.pending").longTaskTimer().activeTasks());
            assertEquals(expected, state(account), "the retry after a crash at " + step + " matches a clean run");
        }
        assertEquals(List.of(), ledger.reconcile());
    }

    @Test
    void anExpeditionEndingThroughTheApiSettlesOnceAndSurvivesACrash() {
        ApiClient api = new ApiClient(port);
        HttpResponse<String> login = api.signUp(UUID.randomUUID() + "@example.test");
        String token = read(login, "$.accessToken");
        long account = Long.parseLong(read(login, "$.accountId"));
        Map<String, Object> versions = Map.of("contract", "v2", "rules", "p3", "content", "p3");
        String start = ContentJson.write(Map.of("type", "command_request", "request_id", "s", "session_id", "run", "versions", versions,
                "expected_revision", 0, "idempotency_key", "s", "command", Map.of("type", "start_run", "scenario_id", "expedition",
                        "party_roles", List.of("knight", "rogue", "barber_surgeon", "dustreader"))));
        String retreat = ContentJson.write(Map.of("type", "command_request", "request_id", "r", "session_id", "run", "versions", versions,
                "expected_revision", 1, "idempotency_key", "r", "command", Map.of("type", "desperate_retreat")));
        String auth = "Bearer " + token;
        api.post("/expeditions/run/commands", "{\"seq\":1,\"command\":" + start + "}", "Authorization", auth);

        settlements.faults = s -> {
            if (s.equals("settlement")) {
                throw new IllegalStateException("injected crash before commit");
            }
        };
        HttpResponse<String> crashed = api.post("/expeditions/run/commands", "{\"seq\":2,\"command\":" + retreat + "}", "Authorization", auth);
        assertEquals(500, crashed.statusCode());
        assertEquals("internal_error", (String) read(crashed, "$.code"));
        assertEquals("| 0 | 0 | 0 | 0", state(account).trim());
        assertEquals(0, outcomes(account), "telemetry rolls back with the command (#112)");
        settlements.faults = s -> { };

        HttpResponse<String> settled = api.post("/expeditions/run/commands", "{\"seq\":2,\"command\":" + retreat + "}", "Authorization", auth);
        assertEquals(200, settled.statusCode(), settled.body());
        assertEquals("desperate_retreat", (String) read(settled, "$.view.ending"));
        String after = state(account);
        assertEquals(after, state(account));
        assertEquals(settled.body(), api.post("/expeditions/run/commands", "{\"seq\":2,\"command\":" + retreat + "}",
                "Authorization", auth).body(), "a duplicate delivery returns the stored reply");
        assertEquals(after, state(account), "and settles nothing more");
        assertEquals(1, outcomes(account), "the outcome event is recorded once");
        assertEquals(1, jdbc.sql("SELECT count(*) FROM settlements WHERE account_id = ?").param(account).query(Long.class).single());
    }

    @Test
    void theLedgerFollowsTheSanctuaryBalanceIncludingSpending() {
        long account = newAccount();
        settle(account, reply("full", "full_extraction", 30, 0, 0));
        Map<String, Object> afterAward = Map.of("view", Map.of("type", "sanctuary", "dust", 30));
        Map<String, Object> afterRest = Map.of("view", Map.of("type", "sanctuary", "dust", 20));
        tx.executeWithoutResult(s -> settlements.mirrorDust(account, 5, afterAward));
        tx.executeWithoutResult(s -> settlements.mirrorDust(account, 6, afterRest));
        tx.executeWithoutResult(s -> settlements.mirrorDust(account, 6, afterRest));  // duplicate: same key
        assertEquals(20, ledger.balance(ledger.open("player:" + account, "player", account)));
        assertEquals(List.of(10L), jdbc.sql("""
                SELECT e.amount FROM ledger_entries e JOIN ledger_transactions t ON t.id = e.transaction_id
                JOIN ledger_accounts a ON a.id = e.account_id WHERE t.idempotency_key LIKE ? AND a.code = ?""")
                .params("dust:" + account + ":%", Settlements.SINK).query(Long.class).list(), "the rest cost reached the sink once");
        assertEquals(List.of(), ledger.reconcile());
    }
}
