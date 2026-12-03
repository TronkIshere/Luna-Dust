package lunadust.server.chain;

import java.util.Map;

/**
 * The only way the backend reaches a chain (ADR-10). Adapters (mock #137, local validator and devnet #138) implement it;
 * the game domain never calls it directly, it writes {@link ChainOutbox} intents instead. An adapter never decides a
 * gameplay outcome: it submits what the outbox asks and reports what it observes.
 */
public interface BlockchainPort {

    enum Kind { MINT, FREEZE, THAW, BURN, TRANSFER, WEAPON_MINT, DEVNET_SOL, ASSET_EXPORT, ASSET_RELEASE, ASSET_REGISTER_LEGACY }

    /** What the chain reported. UNKNOWN means the outcome cannot be told yet; it must not be resubmitted blindly. */
    enum Status { SUBMITTED, CONFIRMED, FINALIZED, FAILED, EXPIRED, UNKNOWN }

    /** One request to the chain. {@code key} is the outbox intent key and stays the same across attempts. */
    record Intent(String key, Kind kind, Map<String, Object> payload) {}

    /** A submitted attempt: the chain-side identity (for Solana, the transaction signature) and its first status. */
    record Attempt(String id, Status status) {}

    /**
     * The transaction was signed and possibly sent, but the reply was lost. Its attempt ID (for Solana, the signature)
     * is known, so its status can be looked up later instead of guessed.
     */
    final class AmbiguousSubmit extends RuntimeException {
        private final String attemptId;

        public AmbiguousSubmit(String attemptId, String message, Throwable cause) {
            super(message, cause);
            this.attemptId = attemptId;
        }

        public String attemptId() {
            return attemptId;
        }
    }

    /**
     * Submits an intent once. {@link AmbiguousSubmit} means it may have been sent (status can be looked up); any other
     * exception means the outcome is unknown and nothing identifies a sent transaction.
     */
    Attempt submit(Intent intent);

    /** Observes a previous attempt. Throwing means the status could not be read now. */
    Status status(String attemptId);

    /** The tLD balance a wallet holds on chain (0 if it has no token account). Throwing means it could not be read. */
    long balance(String owner);

    /** The wallet that holds the authority's own tLD (the target of TRANSFER and BURN). */
    String treasury();
}
