package lunadust.server.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;
import lunadust.server.TestDatabase;
import lunadust.server.web.ApiException;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Failure injection for ADR-07 part 2 (#85). Each run injects one failure: a sequential duplicate, a concurrent duplicate,
 * a crash inside the transaction (the effect is written, then the transaction aborts), or a response lost after commit
 * (the client retries). A crash is simulated in-process by an exception before commit; E-10 measured real JVM halts.
 */
@SpringBootTest
@Import(TestDatabase.class)
class EffectivelyOnceTest {

    static final int RUNS = 1_000;
    static final ExecutorService POOL = Executors.newFixedThreadPool(2);

    @Autowired JdbcClient jdbc;
    @Autowired Idempotency idempotency;
    @Autowired SequencedCommands commands;
    long account;

    @BeforeEach
    void setUp() {
        jdbc.sql("CREATE TABLE IF NOT EXISTS test_effects (id bigint GENERATED ALWAYS AS IDENTITY, source text NOT NULL, run int NOT NULL)").update();
        account = jdbc.sql("INSERT INTO accounts (email, password_hash) VALUES (gen_random_uuid() || '@example.test', 'x') RETURNING id")
                .query(Long.class).single();
    }

    @AfterAll
    static void stop() {
        POOL.shutdown();
    }

    private Supplier<StoredResponse> effect(String source, int run) {
        return () -> {
            jdbc.sql("INSERT INTO test_effects (source, run) VALUES (?, ?)").params(source, run).update();
            return new StoredResponse(200, "{\"run\":" + run + "}");
        };
    }

    private Supplier<StoredResponse> crashingEffect(String source, int run) {
        return () -> {
            effect(source, run).get();
            throw new IllegalStateException("injected crash before commit");
        };
    }

    private void concurrently(Runnable a, Runnable b) throws Exception {
        CyclicBarrier start = new CyclicBarrier(2);
        CompletableFuture<Void> first = CompletableFuture.runAsync(() -> { await(start); a.run(); }, POOL);
        CompletableFuture<Void> second = CompletableFuture.runAsync(() -> { await(start); b.run(); }, POOL);
        CompletableFuture.allOf(first, second).get();
    }

    private static void await(CyclicBarrier barrier) {
        try {
            barrier.await();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void idempotencyKeysHaveNoDuplicateEffectsUnderInjectedFailures() throws Exception {
        String source = "key-" + account;
        for (int run = 0; run < RUNS; run++) {
            String key = "run-" + run;
            int r = run;
            Runnable once = () -> idempotency.execute(account, "test", key, "h", effect(source, r));
            switch (run % 4) {
                case 0 -> { once.run(); once.run(); }
                case 1 -> concurrently(once, once);
                case 2 -> {
                    assertThrows(IllegalStateException.class, () -> idempotency.execute(account, "test", key, "h", crashingEffect(source, r)));
                    once.run();
                }
                default -> {
                    String first = idempotency.execute(account, "test", key, "h", effect(source, r)).body();  // lost in transit
                    assertEquals(first, idempotency.execute(account, "test", key, "h", effect(source, r)).body(), "byte-identical replay");
                }
            }
        }
        assertOneEffectPerRun(source);
        assertEquals(RUNS, jdbc.sql("SELECT count(*) FROM idempotency_records WHERE account_id = ? AND response_status = 200")
                .param(account).query(Long.class).single(), "every committed claim has its stored response (no partial writes)");
    }

    @Test
    void sequencedCommandsHaveNoDuplicateEffectsUnderInjectedFailures() throws Exception {
        String source = "seq-" + account;
        String resource = "res-" + account;
        for (int run = 0; run < RUNS; run++) {
            long seq = run + 1;
            int r = run;
            Runnable once = () -> commands.apply("test", resource, seq, "{\"op\":" + r + "}", effect(source, r));
            switch (run % 4) {
                case 0 -> { once.run(); once.run(); }
                case 1 -> concurrently(once, once);
                case 2 -> {
                    assertThrows(IllegalStateException.class, () -> commands.apply("test", resource, seq, "{}", crashingEffect(source, r)));
                    once.run();
                }
                default -> {
                    String first = commands.apply("test", resource, seq, "{}", effect(source, r)).body();
                    assertEquals(first, commands.apply("test", resource, seq, "{}", effect(source, r)).body(), "byte-identical replay");
                }
            }
        }
        assertOneEffectPerRun(source);
        assertEquals(RUNS, jdbc.sql("SELECT last_seq FROM sequenced_resources WHERE resource_type = 'test' AND resource_id = ?")
                .param(resource).query(Long.class).single());
        assertEquals(RUNS, jdbc.sql("SELECT count(*) FROM command_log WHERE resource_type = 'test' AND resource_id = ?")
                .param(resource).query(Long.class).single());
    }

    private void assertOneEffectPerRun(String source) {
        List<Integer> counts = jdbc.sql("SELECT count(*)::int FROM test_effects WHERE source = ? GROUP BY run ORDER BY run")
                .param(source).query(Integer.class).list();
        assertEquals(RUNS, counts.size(), "every run has an effect");
        assertEquals(List.of(1), counts.stream().distinct().toList(), "no run has more than one effect");
    }

    @Test
    void aSequenceGapReturnsTheDocumentedConflictWithTheCurrentSequence() {
        String resource = "gap-" + account;
        commands.apply("test", resource, 1, "{}", effect("gap", 1));
        ApiException e = assertThrows(ApiException.class, () -> commands.apply("test", resource, 3, "{}", effect("gap", 3)));
        assertEquals(409, e.status().value());
        assertEquals("seq_gap", e.code());
        assertEquals("1", e.properties().get("last_seq"));
        assertEquals("invalid_request", assertThrows(ApiException.class, () -> commands.apply("test", resource, 0, "{}", effect("gap", 0))).code());
    }

    @Test
    void aKeyReusedForADifferentRequestIsRejected() {
        idempotency.execute(account, "test", "reuse", "hash-a", effect("reuse", 1));
        ApiException e = assertThrows(ApiException.class, () -> idempotency.execute(account, "test", "reuse", "hash-b", effect("reuse", 2)));
        assertEquals(422, e.status().value());
        assertEquals("idempotency_key_reused", e.code());
        assertEquals("idempotency_key_required", assertThrows(ApiException.class,
                () -> idempotency.execute(account, "test", "", "h", effect("reuse", 3))).code());
    }

    @Test
    void expiredKeysAreRemovedAfterSevenDays() {
        idempotency.execute(account, "test", "old", "h", effect("ttl", 1));
        idempotency.execute(account, "test", "new", "h", effect("ttl", 2));
        jdbc.sql("UPDATE idempotency_records SET created_at = now() - interval '8 days' WHERE account_id = ? AND idempotency_key = 'old'")
                .param(account).update();
        idempotency.removeExpired();
        assertEquals(List.of("new"), jdbc.sql("SELECT idempotency_key FROM idempotency_records WHERE account_id = ?")
                .param(account).query(String.class).list());
    }
}
