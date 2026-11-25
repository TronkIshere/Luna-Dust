package lunadust.server.chain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import lunadust.server.TestDatabase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

/** #136 with the chain enabled and a scripted port: transactional intents and the worker's lifecycle handling. */
@SpringBootTest(properties = {"luna.chain.enabled=true", "luna.chain.poll-ms=3600000", "luna.chain.initial-delay-ms=3600000"})
@Import({TestDatabase.class, ChainOutboxTest.ScriptedPort.class})
class ChainOutboxTest {

    /** A port whose next answers the test sets. */
    @TestConfiguration(proxyBeanMethods = false)
    static class ScriptedPort {
        static final List<String> SUBMITTED = new ArrayList<>();
        static final AtomicReference<Object> NEXT_SUBMIT = new AtomicReference<>();
        static final AtomicReference<BlockchainPort.Status> NEXT_STATUS = new AtomicReference<>();

        @Bean
        BlockchainPort port() {
            return new BlockchainPort() {
                public Attempt submit(Intent intent) {
                    SUBMITTED.add(intent.key());
                    Object next = NEXT_SUBMIT.get();
                    if (next instanceof RuntimeException e) {
                        throw e;
                    }
                    return new Attempt("sig-" + intent.key(), (Status) next);
                }

                public Status status(String attemptId) {
                    return NEXT_STATUS.get();
                }

                public long balance(String owner) {
                    return 0;
                }

                public String treasury() {
                    return "scripted-treasury";
                }
            };
        }
    }

    @Autowired ChainOutbox outbox;
    @Autowired ChainOutboxWorker worker;
    @Autowired JdbcClient jdbc;
    @Autowired TransactionTemplate tx;
    String key;

    @BeforeEach
    void reset() {
        key = "mint:test:" + UUID.randomUUID();
        ScriptedPort.SUBMITTED.clear();
        ScriptedPort.NEXT_SUBMIT.set(BlockchainPort.Status.SUBMITTED);
        ScriptedPort.NEXT_STATUS.set(BlockchainPort.Status.FINALIZED);
    }

    private String status() {
        return jdbc.sql("SELECT status FROM chain_outbox WHERE intent_key = ?").param(key).query(String.class).optional().orElse("absent");
    }

    @Test
    void intentsCommitAndRollBackWithTheGameTransaction() {
        assertThrows(IllegalStateException.class, () -> tx.executeWithoutResult(s -> {
            outbox.enqueue(key, BlockchainPort.Kind.MINT, Map.of("account", "1", "amount", 5));
            throw new IllegalStateException("game transaction fails");
        }));
        assertEquals("absent", status(), "a rolled-back game transaction leaves no intent");
        tx.executeWithoutResult(s -> assertTrue(outbox.enqueue(key, BlockchainPort.Kind.MINT, Map.of("account", "1", "amount", 5))));
        assertFalse(outbox.enqueue(key, BlockchainPort.Kind.MINT, Map.of("account", "1", "amount", 5)), "a repeated key is ignored");
        assertEquals("created", status());
    }

    @Test
    void theWorkerSubmitsOnceAndFollowsTheChainToFinality() {
        outbox.enqueue(key, BlockchainPort.Kind.MINT, Map.of("account", "1", "amount", 5));
        worker.tick();
        assertEquals(List.of(key), ScriptedPort.SUBMITTED.stream().filter(key::equals).toList());
        assertEquals("finalized", status(), "submitted, then observed as finalized in the same tick");
        worker.tick();
        assertEquals(1, ScriptedPort.SUBMITTED.stream().filter(key::equals).count(), "never submitted twice");
        assertEquals("sig-" + key, jdbc.sql("SELECT attempt_id FROM chain_outbox WHERE intent_key = ?").param(key).query(String.class).single());
    }

    @Test
    void anAmbiguousSubmitIsParkedAndNotResubmitted() {
        ScriptedPort.NEXT_SUBMIT.set(new IllegalStateException("timeout after sending"));
        outbox.enqueue(key, BlockchainPort.Kind.MINT, Map.of("account", "1", "amount", 5));
        worker.tick();
        worker.tick();
        assertEquals("unknown", status());
        assertEquals(1, ScriptedPort.SUBMITTED.stream().filter(key::equals).count(), "an unknown outcome is not retried blindly");
        assertEquals("IllegalStateException", jdbc.sql("SELECT last_error FROM chain_outbox WHERE intent_key = ?").param(key).query(String.class).single());
    }

    @Test
    void definiteFailuresAndUnreadableStatusesAreRecorded() {
        ScriptedPort.NEXT_SUBMIT.set(BlockchainPort.Status.FAILED);
        outbox.enqueue(key, BlockchainPort.Kind.MINT, Map.of("account", "1", "amount", 5));
        worker.tick();
        assertEquals("failed", status());

        key = "mint:test:" + UUID.randomUUID();
        ScriptedPort.NEXT_SUBMIT.set(BlockchainPort.Status.SUBMITTED);
        ScriptedPort.NEXT_STATUS.set(BlockchainPort.Status.UNKNOWN);
        outbox.enqueue(key, BlockchainPort.Kind.MINT, Map.of("account", "1", "amount", 5));
        worker.tick();
        assertEquals("unknown", status(), "an unknown observation is parked for reconciliation");
    }

    @Test
    void anInterruptedClaimBecomesUnknown() {
        outbox.enqueue(key, BlockchainPort.Kind.MINT, Map.of("account", "1", "amount", 5));
        jdbc.sql("UPDATE chain_outbox SET status = 'submitting', updated_at = now() - interval '2 minutes' WHERE intent_key = ?").param(key).update();
        worker.tick();
        assertEquals("unknown", status());
        assertTrue(ScriptedPort.SUBMITTED.stream().noneMatch(key::equals), "a claim that may have reached the chain is not resubmitted");
    }

    @Test
    void invalidIntentsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> outbox.enqueue("", BlockchainPort.Kind.MINT, Map.of("amount", 1)));
        assertThrows(IllegalArgumentException.class, () -> outbox.enqueue(key, BlockchainPort.Kind.MINT, Map.of("amount", 0)));
        outbox.enqueue(key, BlockchainPort.Kind.MINT, Map.of("account", "1", "amount", 5));
        assertThrows(org.springframework.dao.DataAccessException.class,
                () -> jdbc.sql("DELETE FROM chain_outbox WHERE intent_key = ?").param(key).update(), "outbox rows are never deleted");
    }
}
