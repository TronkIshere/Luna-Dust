package lunadust.server.chain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import lunadust.server.TestDatabase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

/** #140: game records against the (mock) chain. Each test leaves the chain consistent again. */
@SpringBootTest(properties = {"luna.chain.enabled=true", "luna.chain.adapter=mock", "luna.chain.poll-ms=3600000",
        "luna.chain.initial-delay-ms=3600000", "luna.chain.reconcile-ms=3600000"})
@Import(TestDatabase.class)
class ChainReconcilerTest {

    @Autowired ChainOutbox outbox;
    @Autowired ChainOutboxWorker worker;
    @Autowired ChainReconciler reconciler;
    @Autowired MockChainAdapter chain;
    @Autowired JdbcClient jdbc;

    @AfterEach
    void healthy() {
        chain.balanceUnavailable(false);
    }

    private String wallet() {
        return "wallet-" + UUID.randomUUID();
    }

    private String mint(String owner, long amount, MockChainAdapter.Outcome outcome) {
        String key = "mint:" + UUID.randomUUID();
        if (outcome != null) {
            chain.script(key, outcome);
        }
        outbox.enqueue(key, BlockchainPort.Kind.MINT, Map.of("owner", owner, "amount", amount));
        worker.tick();
        worker.tick();
        return key;
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> mismatches(Map<String, Object> report) {
        return (List<Map<String, Object>>) report.get("mismatches");
    }

    @Test
    void aCleanStateReportsZeroMismatches() {
        mint(wallet(), 7, null);
        outbox.enqueue("transfer:" + UUID.randomUUID(), BlockchainPort.Kind.MINT, Map.of("owner", chain.treasury(), "amount", 10));
        worker.tick();
        worker.tick();
        outbox.enqueue("transfer:" + UUID.randomUUID(), BlockchainPort.Kind.TRANSFER, Map.of("to", wallet(), "amount", 4));
        outbox.enqueue("burn:" + UUID.randomUUID(), BlockchainPort.Kind.BURN, Map.of("amount", 1));
        worker.tick();
        worker.tick();
        Map<String, Object> report = reconciler.reconcile();
        assertEquals(List.of(), mismatches(report), report.toString());
        assertEquals(0, jdbc.sql("SELECT mismatches FROM chain_reconciliations ORDER BY id DESC LIMIT 1").query(Integer.class).single());
    }

    @Test
    void anInjectedMismatchIsDetectedReportedAndAlerted() {
        String owner = wallet();
        mint(owner, 5, null);
        chain.inject(owner, 3);  // the chain changed outside the game's records
        Map<String, Object> report = reconciler.reconcile();
        chain.inject(owner, -3);
        assertEquals(1, mismatches(report).size(), report.toString());
        Map<String, Object> row = mismatches(report).getFirst();
        assertEquals("balance_mismatch", row.get("kind"));
        assertEquals(owner, row.get("wallet"));
        assertEquals(5L, ((Number) row.get("expected")).longValue());
        assertEquals(8L, ((Number) row.get("actual")).longValue());
        assertTrue(jdbc.sql("SELECT count(*) FROM audit_log WHERE action = 'chain.reconciliation_alert'").query(Long.class).single() > 0);
        assertEquals(List.of(), mismatches(reconciler.reconcile()), "consistent again after the drill");
    }

    @Test
    void unknownIntentsAreResolvedWhenTheChainProvesThemAndReportedWhenNot() {
        String landed = mint(wallet(), 6, MockChainAdapter.Outcome.LOST_ACK);
        String owner = wallet();
        String lost = mint(owner, 9, MockChainAdapter.Outcome.TIMEOUT_BEFORE_SEND);
        assertEquals("unknown", status(landed));
        assertEquals("unknown", status(lost));

        Map<String, Object> report = reconciler.reconcile();
        assertTrue(((List<?>) report.get("resolved_unknown")).contains(landed), report.toString());
        assertEquals("finalized", status(landed), "the balance proves the lost acknowledgement landed");
        assertEquals("not_landed", mismatches(report).getFirst().get("kind"));
        assertEquals(lost, mismatches(report).getFirst().get("intent"));
        assertEquals("unknown", status(lost), "a transfer that never landed is reported, not replayed automatically");
        jdbc.sql("UPDATE chain_outbox SET status = 'failed' WHERE intent_key = ?").param(lost).update();  // operator decision
    }

    @Test
    void anUnreadableChainIsReportedNotIgnored() {
        mint(wallet(), 2, null);
        chain.balanceUnavailable(true);
        Map<String, Object> report = reconciler.reconcile();
        assertEquals("chain_unavailable", report.get("error"));
        assertTrue(jdbc.sql("SELECT mismatches FROM chain_reconciliations ORDER BY id DESC LIMIT 1").query(Integer.class).single() > 0);
    }

    private String status(String key) {
        return jdbc.sql("SELECT status FROM chain_outbox WHERE intent_key = ?").param(key).query(String.class).single();
    }
}
