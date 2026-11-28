package lunadust.server.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import lunadust.server.TestDatabase;
import lunadust.server.economy.Ledger.Leg;
import lunadust.server.web.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
@Import(TestDatabase.class)
class LedgerTest {

    @Autowired Ledger ledger;
    @Autowired JdbcClient jdbc;
    long system;
    long player;
    String run;

    @BeforeEach
    void accounts() {
        run = UUID.randomUUID().toString();
        system = ledger.open("system-" + run, "system", null);
        player = ledger.open("player-" + run, "player", null);
    }

    private String key(String name) {
        return run + "-" + name;
    }

    private ApiException rejected(Runnable post) {
        return assertThrows(ApiException.class, post::run);
    }

    @Test
    void currenciesHaveSeparateBalancesAndCannotBeMixed() {
        long goldPool = ledger.open("gold-system-" + run, "system", null, "gold");
        long goldPlayer = ledger.open("gold-player-" + run, "player", null, "gold");
        ledger.post(key("gold-award"), "gold award", List.of(new Leg(goldPool, -30), new Leg(goldPlayer, 30)));
        assertEquals(30, ledger.balance(goldPlayer));
        assertEquals(0, ledger.balance(player));
        assertEquals("ledger_unbalanced", rejected(() -> ledger.post(key("mixed"), null,
                List.of(new Leg(goldPlayer, -1), new Leg(player, 1)))).code());
        assertEquals("ledger_account_conflict", rejected(() -> ledger.open("player-" + run, "player", null, "gold")).code());
        assertEquals(30, ledger.balance(goldPlayer));
        assertTrue(ledger.reconcile().isEmpty());
    }

    @Test
    void unbalancedTransactionsAreRejected() {
        assertEquals("ledger_unbalanced", rejected(() -> ledger.post(key("a"), null, List.of(new Leg(system, -5), new Leg(player, 4)))).code());
        assertEquals("ledger_unbalanced", rejected(() -> ledger.post(key("b"), null, List.of(new Leg(player, 5)))).code());
        assertEquals("ledger_unbalanced", rejected(() -> ledger.post(key("c"), null, List.of(new Leg(system, 0), new Leg(player, 0)))).code());
        assertEquals("ledger_unbalanced", rejected(() -> ledger.post(key("d"), null,
                List.of(new Leg(system, Long.MAX_VALUE), new Leg(player, 1), new Leg(player, Long.MIN_VALUE)))).code());
        assertEquals(422, rejected(() -> ledger.post(key("e"), null, List.of(new Leg(system, -1), new Leg(player, 2)))).status().value());
        assertEquals(0, ledger.balance(player));
        assertEquals(0L, jdbc.sql("SELECT count(*) FROM ledger_transactions WHERE idempotency_key LIKE ?").param(run + "%").query(Long.class).single());
    }

    @Test
    void concurrentDebitsCannotMakeAPlayerBalanceNegative() throws Exception {
        ledger.post(key("fund"), "fund", List.of(new Leg(system, -100), new Leg(player, 100)));
        ExecutorService pool = Executors.newFixedThreadPool(8);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<String>> results = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            String k = key("debit-" + i);
            Callable<String> debit = () -> {
                start.await();
                try {
                    ledger.post(k, "debit", List.of(new Leg(player, -10), new Leg(system, 10)));
                    return "ok";
                } catch (ApiException e) {
                    return e.code();
                }
            };
            results.add(pool.submit(debit));
        }
        start.countDown();
        List<String> outcomes = new ArrayList<>();
        for (Future<String> f : results) {
            outcomes.add(f.get());
        }
        pool.shutdown();
        assertEquals(10, outcomes.stream().filter("ok"::equals).count(), outcomes.toString());
        assertEquals(10, outcomes.stream().filter("insufficient_funds"::equals).count(), outcomes.toString());
        assertEquals(0, ledger.balance(player));
        assertEquals(List.of(), ledger.reconcile());
    }

    @Test
    void theSameKeyAppliedTwiceCreatesOneTransaction() throws Exception {
        List<Leg> credit = List.of(new Leg(system, -7), new Leg(player, 7));
        long first = ledger.post(key("once"), null, credit);
        assertEquals(first, ledger.post(key("once"), null, credit));
        ExecutorService pool = Executors.newFixedThreadPool(2);
        Future<Long> a = pool.submit(() -> ledger.post(key("race"), null, credit));
        Future<Long> b = pool.submit(() -> ledger.post(key("race"), null, credit));
        assertEquals(a.get(), b.get());
        pool.shutdown();
        assertEquals(14, ledger.balance(player));
        assertEquals(2L, jdbc.sql("SELECT count(*) FROM ledger_transactions WHERE idempotency_key LIKE ?").param(run + "%").query(Long.class).single());
    }

    @Test
    void reconciliationReportsZeroDiscrepanciesOnATestDataset() {
        long other = ledger.open("player2-" + run, "player", null);
        for (int i = 0; i < 50; i++) {
            ledger.post(key("t" + i), null, List.of(new Leg(system, -(i + 3)), new Leg(player, i + 1), new Leg(other, 2)));
        }
        long tx = ledger.post(key("spend"), null, List.of(new Leg(player, -40), new Leg(system, 40)));
        ledger.reverse(tx, key("spend-reversal"));
        assertEquals(List.of(), ledger.reconcile());
        assertEquals(1275, ledger.balance(player));

        // A balance changed outside the ledger is caught.
        jdbc.sql("UPDATE ledger_accounts SET balance = balance + 1 WHERE id = ?").param(other).update();
        assertEquals(List.of(new Ledger.Discrepancy("account", other, 1)), ledger.reconcile());
        jdbc.sql("UPDATE ledger_accounts SET balance = balance - 1 WHERE id = ?").param(other).update();
    }

    @Test
    void reversalsAndMissingAccountsUseDocumentedErrors() {
        long tx = ledger.post(key("fund"), null, List.of(new Leg(system, -5), new Leg(player, 5)));
        ledger.post(key("spend"), null, List.of(new Leg(player, -5), new Leg(system, 5)));
        assertEquals("insufficient_funds", rejected(() -> ledger.reverse(tx, key("late-reversal"))).code());
        assertEquals("ledger_transaction_not_found", rejected(() -> ledger.reverse(-1, key("none"))).code());
        assertEquals("ledger_account_not_found", rejected(() -> ledger.post(key("ghost"), null, List.of(new Leg(system, -1), new Leg(-1, 1)))).code());
        assertEquals("invalid_request", rejected(() -> ledger.post("", null, List.of(new Leg(system, -1), new Leg(player, 1)))).code());
        assertTrue(ledger.reconcile().isEmpty());
        assertEquals(player, ledger.open("player-" + run, "player", null), "opening an existing code returns it");
    }
}
