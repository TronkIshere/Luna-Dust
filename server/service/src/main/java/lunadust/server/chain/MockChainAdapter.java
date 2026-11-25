package lunadust.server.chain;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * In-memory chain for tests (#137, E-12 lifecycle). Every lifecycle state and failure mode is reachable by an outcome,
 * set globally ({@code luna.chain.mock.outcome}) or per intent key ({@link #script}). The effect (a tLD balance change)
 * lands exactly once, at FINALIZED, or at submit for {@code lost-ack}.
 *
 * <p>Retry rule, as for a real chain client: a new attempt for an intent is created only after its previous attempt
 * ended definitively ({@code failed} or {@code expired}); any other resubmission returns the existing attempt.
 */
@Component
@ConditionalOnProperty(name = "luna.chain.adapter", havingValue = "mock")
public class MockChainAdapter implements BlockchainPort {

    /** finalized (default), failed, expired, dropped, lost-ack, timeout-before-send, unknown-status, status-error. */
    public enum Outcome { FINALIZED, FAILED, EXPIRED, DROPPED, LOST_ACK, TIMEOUT_BEFORE_SEND, UNKNOWN_STATUS, STATUS_ERROR }

    private static final int DROPPED_POLLS = 3;  // a dropped attempt stays SUBMITTED, then its blockhash expires

    private final Outcome defaultOutcome;
    private final long latencyMs;
    private final Map<String, Outcome> scripts = new ConcurrentHashMap<>();
    private final Map<String, Attempt> current = new ConcurrentHashMap<>();  // intent key -> latest attempt
    private final Map<String, Run> runs = new ConcurrentHashMap<>();         // attempt id -> progress
    private final Map<String, Long> balances = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    private static final class Run {
        final Intent intent;
        final Outcome outcome;
        Status status = Status.SUBMITTED;
        int polls;
        boolean applied;

        Run(Intent intent, Outcome outcome) {
            this.intent = intent;
            this.outcome = outcome;
        }
    }

    public MockChainAdapter(@Value("${luna.chain.mock.outcome:finalized}") String outcome,
                            @Value("${luna.chain.mock.latency-ms:0}") long latencyMs) {
        this.defaultOutcome = Outcome.valueOf(outcome.toUpperCase().replace('-', '_'));
        this.latencyMs = latencyMs;
    }

    /** Sets the outcome of the next attempt for one intent key (tests, failure drills). */
    public void script(String key, Outcome outcome) {
        scripts.put(key, outcome);
    }

    static final String TREASURY = "mock-treasury";

    /** The simulated on-chain tLD balance of a wallet (or, for payloads without an owner, a game account). */
    @Override
    public long balance(String owner) {
        if (balanceError) {
            throw new IllegalStateException("mock: balance RPC unavailable");
        }
        return balances.getOrDefault(owner, 0L);
    }

    @Override
    public String treasury() {
        return TREASURY;
    }

    private volatile boolean balanceError;

    /** Failure drills for reconciliation: an out-of-band balance change, or an unreadable balance. */
    public void inject(String owner, long delta) {
        balances.merge(owner, delta, Long::sum);
    }

    public void balanceUnavailable(boolean unavailable) {
        balanceError = unavailable;
    }

    @Override
    public synchronized Attempt submit(Intent intent) {
        pause();
        Attempt previous = current.get(intent.key());
        if (previous != null && runs.get(previous.id()).status != Status.FAILED && runs.get(previous.id()).status != Status.EXPIRED) {
            return new Attempt(previous.id(), runs.get(previous.id()).status);  // never a second live attempt
        }
        Outcome outcome = scripts.getOrDefault(intent.key(), defaultOutcome);
        scripts.remove(intent.key());
        if (outcome == Outcome.TIMEOUT_BEFORE_SEND) {
            throw new IllegalStateException("mock: timeout before the transaction was sent");
        }
        String id = "mock-" + sequence.incrementAndGet();
        Run run = new Run(intent, outcome);
        runs.put(id, run);
        current.put(intent.key(), new Attempt(id, Status.SUBMITTED));
        if (outcome == Outcome.LOST_ACK) {
            run.status = Status.FINALIZED;
            apply(run);
            throw new AmbiguousSubmit(id, "mock: sent and landed, but the acknowledgement was lost", null);
        }
        return new Attempt(id, Status.SUBMITTED);
    }

    @Override
    public synchronized Status status(String attemptId) {
        pause();
        Run run = runs.get(attemptId);
        if (run == null) {
            throw new IllegalArgumentException("mock: unknown attempt " + attemptId);
        }
        switch (run.outcome) {
            case STATUS_ERROR -> throw new IllegalStateException("mock: status RPC unavailable");
            case UNKNOWN_STATUS -> { return Status.UNKNOWN; }
            case FAILED -> run.status = Status.FAILED;
            case EXPIRED -> run.status = Status.EXPIRED;
            case DROPPED -> run.status = ++run.polls < DROPPED_POLLS ? Status.SUBMITTED : Status.EXPIRED;
            default -> run.status = run.status == Status.SUBMITTED ? Status.CONFIRMED : Status.FINALIZED;
        }
        if (run.status == Status.FINALIZED) {
            apply(run);
        }
        return run.status;
    }

    private void apply(Run run) {
        if (run.applied) {
            return;
        }
        run.applied = true;
        Map<String, Object> p = run.intent.payload();
        switch (run.intent.kind()) {
            case MINT -> balances.merge(String.valueOf(p.getOrDefault("owner", p.get("account"))), amount(p), Long::sum);
            case TRANSFER -> {
                balances.merge(TREASURY, -amount(p), Long::sum);
                balances.merge(String.valueOf(p.get("to")), amount(p), Long::sum);
            }
            case BURN -> balances.merge(TREASURY, -amount(p), Long::sum);
            default -> { }  // FREEZE/THAW change asset state, not balances
        }
    }

    private static long amount(Map<String, Object> payload) {
        return ((Number) payload.get("amount")).longValue();
    }

    private void pause() {
        if (latencyMs > 0) {
            try {
                Thread.sleep(latencyMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
