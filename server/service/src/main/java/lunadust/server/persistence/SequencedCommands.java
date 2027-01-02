package lunadust.server.persistence;

import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import lunadust.server.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Per-resource sequence numbers over the append-only command log (ADR-06, ADR-07 part 2).
 *
 * <p>Guarantee boundaries:
 * <ul>
 *   <li><b>Database:</b> a row lock on the resource serialises writers; the command, its response, the caller's effect and
 *       {@code last_seq} commit together. The log primary key (type, id, seq) forbids a second entry for a seq.</li>
 *   <li><b>This class:</b> {@code seq = last_seq + 1} applies the command; a seq already applied returns the stored response
 *       without re-running the effect; a gap fails with {@code seq_gap} (409) carrying {@code last_seq}.</li>
 *   <li><b>Client:</b> send one command at a time per resource, reuse the same seq for every retry, and resync from
 *       {@code last_seq} after a 409.</li>
 * </ul>
 */
@Service
public class SequencedCommands {

    private final JdbcClient jdbc;
    private final TransactionTemplate tx;

    public SequencedCommands(JdbcClient jdbc, TransactionTemplate tx) {
        this.jdbc = jdbc;
        this.tx = tx;
    }

    public StoredResponse apply(String type, String id, long seq, String commandJson, Supplier<StoredResponse> effect) {
        return apply(type, id, seq, effect, () -> commandJson);
    }

    /** As above, but the logged command is produced after the effect (for data the effect decides, such as a version). */
    public StoredResponse apply(String type, String id, long seq, Supplier<StoredResponse> effect, Supplier<String> logged) {
        if (seq < 1) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "seq must be a positive integer.");
        }
        return tx.execute(s -> {
            long last = lock(type, id);
            if (seq <= last) {
                Optional<StoredResponse> stored = jdbc.sql("""
                        SELECT (response->>'status')::int, (response->'body')::text FROM command_log
                        WHERE resource_type = ? AND resource_id = ? AND seq = ?""").params(type, id, seq)
                        .query((rs, n) -> new StoredResponse(rs.getInt(1), rs.getString(2))).optional();
                return stored.orElseThrow();
            }
            if (seq != last + 1) {
                throw new ApiException(HttpStatus.CONFLICT, "seq_gap", false,
                        "Commands must be sent in order; resync from last_seq.", Map.of("last_seq", Long.toString(last)));
            }
            StoredResponse response = effect.get();
            // Return the stored form so the first reply and every replay are byte-identical.
            String stored = jdbc.sql("""
                    INSERT INTO command_log (resource_type, resource_id, seq, command, response)
                    VALUES (?, ?, ?, ?::jsonb, jsonb_build_object('status', ?, 'body', ?::jsonb))
                    RETURNING (response->'body')::text""")
                    .params(type, id, seq, logged.get(), response.status(), response.body()).query(String.class).single();
            jdbc.sql("UPDATE sequenced_resources SET last_seq = ? WHERE resource_type = ? AND resource_id = ?")
                    .params(seq, type, id).update();
            return new StoredResponse(response.status(), stored);
        });
    }

    /**
     * Locks two numeric account streams in ascending order and supplies their current sequences in caller order.
     * The effect joins this transaction. Apply both stream entries and all corresponding storage changes here.
     * The effect must never acquire a JVM account lock while either database row is held.
     */
    public <T> T withLockedAccounts(String type, long first, long second, BiFunction<Long, Long, T> effect) {
        if (first <= 0 || second <= 0 || first == second) {
            throw new IllegalArgumentException("Two distinct positive account IDs are required.");
        }
        long lowerId = Math.min(first, second);
        long higherId = Math.max(first, second);
        return tx.execute(s -> {
            long lowerSeq = lock(type, Long.toString(lowerId));
            long higherSeq = lock(type, Long.toString(higherId));
            return first == lowerId ? effect.apply(lowerSeq, higherSeq) : effect.apply(higherSeq, lowerSeq);
        });
    }

    /** Use the same numeric lock order as trades. */
    public <T> T withLockedAccounts(String type, java.util.List<Long> accounts,
                                    java.util.function.Function<java.util.Map<Long, Long>, T> effect) {
        var ordered = new java.util.TreeSet<>(accounts);
        if (ordered.isEmpty() || ordered.getFirst() <= 0 || ordered.size() != accounts.size())
            throw new IllegalArgumentException("Expected distinct positive accounts");
        return tx.execute(status -> {
            var sequences = new java.util.TreeMap<Long, Long>();
            for (long id : ordered) sequences.put(id, lock(type, Long.toString(id)));
            return effect.apply(java.util.Map.copyOf(sequences));
        });
    }

    public <T> T withLockedAccount(String type, long account, java.util.function.LongFunction<T> effect) {
        return tx.execute(status -> effect.apply(lock(type, Long.toString(account))));
    }

    private long lock(String type, String id) {
        jdbc.sql("INSERT INTO sequenced_resources (resource_type, resource_id) VALUES (?, ?) ON CONFLICT DO NOTHING")
                .params(type, id).update();
        return jdbc.sql("SELECT last_seq FROM sequenced_resources WHERE resource_type = ? AND resource_id = ? FOR UPDATE")
                .params(type, id).query(Long.class).single();
    }
}
