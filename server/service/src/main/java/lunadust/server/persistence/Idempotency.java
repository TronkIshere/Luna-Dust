package lunadust.server.persistence;

import java.util.function.Supplier;
import lunadust.server.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Idempotency-Key handling (ADR-07 part 2). Exactly-once execution is not assumed; outcomes are effectively-once.
 *
 * <p>Guarantee boundaries:
 * <ul>
 *   <li><b>Database:</b> the claim row, the caller's effect and the stored response commit in one transaction or not at
 *       all; the primary key (account, scope, key) arbitrates concurrent duplicates.</li>
 *   <li><b>This class:</b> a duplicate gets the stored response and never re-runs the effect; a key reused with a different
 *       request is rejected ({@code idempotency_key_reused}, 422). If the effect throws, nothing is kept and a retry runs it.</li>
 *   <li><b>Caller:</b> the effect must only write through this transaction (same {@code JdbcClient}); side effects outside the
 *       database go to an outbox, never inline.</li>
 *   <li><b>Client:</b> reuse the same key for every retry of one intent, within the retention window (7 days).</li>
 * </ul>
 */
@Service
public class Idempotency {

    private final JdbcClient jdbc;
    private final TransactionTemplate tx;

    public Idempotency(JdbcClient jdbc, TransactionTemplate tx) {
        this.jdbc = jdbc;
        this.tx = tx;
    }

    public StoredResponse execute(long accountId, String scope, String key, String requestHash, Supplier<StoredResponse> effect) {
        if (key == null || key.isEmpty() || key.length() > 128) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "idempotency_key_required", "An Idempotency-Key header of 1 to 128 characters is required.");
        }
        return tx.execute(s -> {
            // Blocks behind a concurrent claim of the same key until it commits or rolls back.
            int claimed = jdbc.sql("""
                    INSERT INTO idempotency_records (account_id, scope, idempotency_key, request_hash) VALUES (?, ?, ?, ?)
                    ON CONFLICT DO NOTHING""").params(accountId, scope, key, requestHash).update();
            if (claimed == 1) {
                StoredResponse response = effect.get();
                // Return the stored form so the first reply and every duplicate are byte-identical.
                String stored = jdbc.sql("""
                        UPDATE idempotency_records SET response_status = ?, response_body = ?::jsonb
                        WHERE account_id = ? AND scope = ? AND idempotency_key = ? RETURNING response_body::text""")
                        .params(response.status(), response.body(), accountId, scope, key).query(String.class).single();
                return new StoredResponse(response.status(), stored);
            }
            record Prior(String hash, int status, String body) {}
            Prior prior = jdbc.sql("""
                    SELECT request_hash, response_status, response_body::text FROM idempotency_records
                    WHERE account_id = ? AND scope = ? AND idempotency_key = ?""").params(accountId, scope, key)
                    .query((rs, n) -> new Prior(rs.getString(1), rs.getInt(2), rs.getString(3))).single();
            if (!prior.hash().equals(requestHash)) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "idempotency_key_reused",
                        "This Idempotency-Key was already used for a different request.");
            }
            return new StoredResponse(prior.status(), prior.body());
        });
    }

    /** Retention (owner decision on #85): keys and stored responses are kept 7 days. The command log is permanent. */
    @Scheduled(cron = "${luna.idempotency.cleanup-cron:0 17 3 * * *}")
    public int removeExpired() {
        return jdbc.sql("DELETE FROM idempotency_records WHERE created_at < now() - interval '7 days'").update();
    }
}
