package lunadust.server.chain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import lunadust.server.chain.BlockchainPort.Intent;
import lunadust.server.chain.BlockchainPort.Kind;
import lunadust.server.chain.BlockchainPort.Status;
import lunadust.server.chain.MockChainAdapter.Outcome;
import org.junit.jupiter.api.Test;

/** #137: every lifecycle state and failure mode is reachable, and retries never duplicate an effect. */
class MockChainAdapterTest {

    private static Intent mint(String key, String account, long amount) {
        return new Intent(key, Kind.MINT, Map.of("account", account, "amount", amount));
    }

    /** Polls until a final status or the poll limit; returns every status observed. */
    private static List<Status> drive(MockChainAdapter chain, String attempt) {
        List<Status> seen = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            Status status = chain.status(attempt);
            seen.add(status);
            if (Set.of(Status.FINALIZED, Status.FAILED, Status.EXPIRED, Status.UNKNOWN).contains(status)) {
                break;
            }
        }
        return seen;
    }

    @Test
    void everyStateAndFailureModeIsReachable() {
        MockChainAdapter chain = new MockChainAdapter("finalized", 0);
        EnumSet<Status> reached = EnumSet.noneOf(Status.class);

        chain.script("ok", Outcome.FINALIZED);
        BlockchainPort.Attempt ok = chain.submit(mint("ok", "a", 5));
        reached.add(ok.status());
        List<Status> lifecycle = drive(chain, ok.id());
        assertEquals(List.of(Status.CONFIRMED, Status.FINALIZED), lifecycle);
        reached.addAll(lifecycle);

        for (Outcome outcome : List.of(Outcome.FAILED, Outcome.EXPIRED, Outcome.DROPPED, Outcome.UNKNOWN_STATUS)) {
            String key = "k-" + outcome;
            chain.script(key, outcome);
            List<Status> seen = drive(chain, chain.submit(mint(key, "a", 1)).id());
            reached.addAll(seen);
            Status last = seen.getLast();
            assertEquals(switch (outcome) {
                case FAILED -> Status.FAILED;
                case EXPIRED, DROPPED -> Status.EXPIRED;
                default -> Status.UNKNOWN;
            }, last, outcome.name());
        }
        assertEquals(EnumSet.allOf(Status.class), reached, "all six statuses are reachable");

        chain.script("timeout", Outcome.TIMEOUT_BEFORE_SEND);
        assertThrows(IllegalStateException.class, () -> chain.submit(mint("timeout", "b", 7)));
        assertEquals(0, chain.balance("b"), "nothing landed before the send");
        chain.script("lost", Outcome.LOST_ACK);
        BlockchainPort.AmbiguousSubmit lost = assertThrows(BlockchainPort.AmbiguousSubmit.class, () -> chain.submit(mint("lost", "c", 7)));
        assertEquals(7, chain.balance("c"), "the transaction landed even though the acknowledgement was lost");
        assertEquals(Status.FINALIZED, chain.status(lost.attemptId()), "its attempt ID lets reconciliation look it up");
        chain.script("rpc", Outcome.STATUS_ERROR);
        String rpc = chain.submit(mint("rpc", "d", 1)).id();
        assertThrows(IllegalStateException.class, () -> chain.status(rpc));
        assertThrows(IllegalArgumentException.class, () -> chain.status("no-such-attempt"));
    }

    @Test
    void retriesNeverDuplicateEffects() {
        MockChainAdapter chain = new MockChainAdapter("finalized", 0);
        Random random = new Random(137);
        Outcome[] outcomes = Outcome.values();
        int resolvable = 0;
        for (int run = 0; run < 1_000; run++) {
            String key = "run-" + run;
            String account = "acct-" + run;
            Outcome first = outcomes[random.nextInt(outcomes.length)];
            chain.script(key, first);
            // A worker and a reconciler retry aggressively: resubmit after every observation.
            for (int round = 0; round < 6; round++) {
                try {
                    BlockchainPort.Attempt attempt = chain.submit(mint(key, account, 10));
                    try {
                        chain.status(attempt.id());
                    } catch (RuntimeException statusUnavailable) {
                        // observed again next round
                    }
                } catch (RuntimeException ambiguous) {
                    // timeout or lost acknowledgement: retry with the same intent
                }
            }
            long balance = chain.balance(account);
            assertTrue(balance == 0 || balance == 10, "run " + run + " (" + first + ") applied " + balance);
            if (first != Outcome.UNKNOWN_STATUS && first != Outcome.STATUS_ERROR) {
                resolvable++;
                assertEquals(10, balance, "run " + run + " (" + first + ") lands exactly once after retries");
            }
        }
        assertTrue(resolvable > 700, "most runs exercise a resolvable outcome");
    }
}
