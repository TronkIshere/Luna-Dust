package lunadust.server.chain;

import java.util.Map;
import lunadust.content.ContentJson;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

/**
 * Writes chain intents inside the caller's transaction (ADR-07 part 2, ADR-10): the intent commits or rolls back with
 * the game outcome that caused it. With {@code luna.chain.enabled=false} (the default) nothing is written, so gameplay
 * is unchanged. An intent key is written at most once.
 */
@Service
public class ChainOutbox {

    private final JdbcClient jdbc;
    private final boolean enabled;

    public ChainOutbox(JdbcClient jdbc, @Value("${luna.chain.enabled:false}") boolean enabled) {
        this.jdbc = jdbc;
        this.enabled = enabled;
    }

    public boolean enabled() {
        return enabled;
    }

    /** Records an intent; a repeated key is ignored. Returns true when a new intent was written. */
    public boolean enqueue(String key, BlockchainPort.Kind kind, Map<String, Object> payload) {
        if (!enabled) {
            return false;
        }
        if (key == null || key.isBlank() || key.length() > 200) {
            throw new IllegalArgumentException("A chain intent needs a key of 1 to 200 characters.");
        }
        if (payload.get("amount") instanceof Number amount && amount.longValue() <= 0) {
            throw new IllegalArgumentException("A chain intent amount must be positive.");
        }
        return jdbc.sql("""
                INSERT INTO chain_outbox (intent_key, kind, payload) VALUES (?, ?, ?::jsonb)
                ON CONFLICT (intent_key) DO NOTHING""")
                .params(key, kind.name().toLowerCase(), ContentJson.write(payload)).update() == 1;
    }
}
