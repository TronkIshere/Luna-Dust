package lunadust.server.chain;

import java.util.List;
import java.util.Map;
import lunadust.content.ContentJson;
import lunadust.server.chain.solana.SolanaChainAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Drains the chain outbox (ADR-10). Exists only with {@code luna.chain.enabled=true}; then an adapter must be present,
 * otherwise startup fails.
 *
 * <p>An intent is claimed ({@code submitting}) and committed before the chain is called, and the result is stored in a
 * second transaction. So a crash or a failed commit after a successful submit can never cause a second submit: the
 * intent stays {@code submitting} and is parked as {@code unknown}. A thrown submit or an UNKNOWN observation is parked
 * the same way; reconciliation (#140) decides, because the chain may already hold the transaction.
 */
@Component
@ConditionalOnProperty(name = "luna.chain.enabled", havingValue = "true")
public class ChainOutboxWorker {

    private static final Logger LOG = LoggerFactory.getLogger(ChainOutboxWorker.class);
    private static final int BATCH = 20;

    private final JdbcClient jdbc;
    private final TransactionTemplate tx;
    private final BlockchainPort port;

    public ChainOutboxWorker(JdbcClient jdbc, TransactionTemplate tx, BlockchainPort port) {
        this.jdbc = jdbc;
        this.tx = tx;
        this.port = port;
    }

    @Scheduled(fixedDelayString = "${luna.chain.poll-ms:2000}", initialDelayString = "${luna.chain.initial-delay-ms:2000}")
    public void tick() {
        parkInterrupted();
        submitCreated();
        observeSubmitted();
    }

    /** A claim older than a minute was interrupted between submit and record: its outcome is unknown. */
    private void parkInterrupted() {
        if (port instanceof SolanaChainAdapter) {
            jdbc.sql("""
                    UPDATE chain_outbox SET status='created', updated_at=now() WHERE (kind IN ('weapon_mint','devnet_sol')
                        OR intent_key LIKE 'market-ld:%')
                    AND status='submitting' AND signed_wire IS NULL AND updated_at < now() - interval '1 minute'""").update();
        }
        jdbc.sql("""
                UPDATE chain_outbox SET status = 'unknown', last_error = 'interrupted', updated_at = now()
                WHERE status = 'submitting' AND updated_at < now() - interval '1 minute'""").update();
    }

    private void submitCreated() {
        record Row(long id, String key, String kind, String payload, int attempt) {}
        List<Row> claimed = tx.execute(s -> {
            List<Row> rows = jdbc.sql("""
                    SELECT id, intent_key, kind, payload::text, attempts+1 FROM chain_outbox WHERE status = 'created'
                    ORDER BY id LIMIT ? FOR UPDATE SKIP LOCKED""").param(BATCH)
                    .query((rs, n) -> new Row(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getInt(5))).list();
            for (Row row : rows) {
                jdbc.sql("UPDATE chain_outbox SET status = 'submitting', attempts = attempts + 1, updated_at = now() WHERE id = ?")
                        .param(row.id()).update();
            }
            return rows;
        });
        for (Row row : claimed) {
            @SuppressWarnings("unchecked")
            Map<String, Object> payload = (Map<String, Object>) ContentJson.read(row.payload());
            BlockchainPort.Intent intent = new BlockchainPort.Intent(row.key(),
                    BlockchainPort.Kind.valueOf(row.kind().toUpperCase()), payload);
            if (port instanceof SolanaChainAdapter solana &&
                    (intent.kind() == BlockchainPort.Kind.WEAPON_MINT || intent.kind() == BlockchainPort.Kind.DEVNET_SOL
                            || intent.key().startsWith("market-ld:"))) {
                try {
                    var signed = solana.prepare(intent);
                    int stored = jdbc.sql("""
                            UPDATE chain_outbox SET status='submitted',attempt_id=?,signed_wire=?,last_valid_height=?,updated_at=now()
                            WHERE id=? AND attempts=? AND status='submitting'""")
                            .params(signed.signature(), signed.wire(), signed.expiry(), row.id(), row.attempt()).update();
                    if (stored == 1) solana.broadcast(signed);
                } catch (RuntimeException unavailable) {
                    LOG.warn("Bridge submission will resume from its durable transaction for {}", row.key(), unavailable);
                }
                continue;
            }
            try {
                BlockchainPort.Attempt attempt = port.submit(intent);
                record(row.id(), attempt.status(), attempt.id(), null);
            } catch (BlockchainPort.AmbiguousSubmit e) {
                LOG.warn("Chain submit reply lost for {} (attempt {})", row.key(), e.attemptId(), e);
                record(row.id(), BlockchainPort.Status.UNKNOWN, e.attemptId(), "AmbiguousSubmit");
            } catch (RuntimeException e) {
                LOG.warn("Chain submit outcome unknown for {}", row.key(), e);
                record(row.id(), BlockchainPort.Status.UNKNOWN, null, e.getClass().getSimpleName());
            }
        }
    }

    private void observeSubmitted() {
        record Row(long id, String attempt, String wire, long expiry) {}
        List<Row> rows = jdbc.sql("""
                SELECT id, attempt_id, signed_wire, last_valid_height FROM chain_outbox WHERE status IN ('submitted', 'confirmed') ORDER BY id LIMIT ?""")
                .param(BATCH).query((rs, n) -> new Row(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getLong(4))).list();
        for (Row row : rows) {
            try {
                if (row.wire() != null && port instanceof SolanaChainAdapter solana) {
                    var signed = new SolanaChainAdapter.Signed(row.attempt(), row.wire(), row.expiry());
                    var observed = solana.status(signed);
                    if (observed == BlockchainPort.Status.SUBMITTED) solana.broadcast(signed);
                    record(row.id(), observed, row.attempt(), null);
                } else {
                    record(row.id(), port.status(row.attempt()), row.attempt(), null);
                }
            } catch (RuntimeException e) {
                LOG.warn("Chain status unavailable for attempt {}", row.attempt(), e);  // observed again next tick
            }
        }
    }

    private void record(long id, BlockchainPort.Status status, String attempt, String error) {
        jdbc.sql("""
                UPDATE chain_outbox SET status = ?, attempt_id = coalesce(?, attempt_id), last_error = ?, updated_at = now()
                WHERE id = ? AND status NOT IN ('finalized','failed','expired')""")
                .params(status.name().toLowerCase(), attempt, error, id).update();
    }
}
