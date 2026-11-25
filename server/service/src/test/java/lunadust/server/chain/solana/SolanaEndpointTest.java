package lunadust.server.chain.solana;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** #138 AC 2: no devnet or mainnet endpoint is usable without an explicit approval flag. */
class SolanaEndpointTest {

    @Test
    void onlyLocalValidatorsAndApprovedDevnetAreAllowed() {
        assertDoesNotThrow(() -> SolanaChainAdapter.requireAllowed("http://127.0.0.1:8899", false));
        assertDoesNotThrow(() -> SolanaChainAdapter.requireAllowed("http://localhost:8899", false));
        assertThrows(IllegalStateException.class, () -> SolanaChainAdapter.requireAllowed("https://api.devnet.solana.com", false));
        assertDoesNotThrow(() -> SolanaChainAdapter.requireAllowed("https://api.devnet.solana.com", true));
        for (String forbidden : new String[] {"https://api.mainnet-beta.solana.com", "https://api.testnet.solana.com",
                "https://rpc.example.com", "https://api.devnet.solana.com.evil.example"}) {
            assertThrows(IllegalStateException.class, () -> SolanaChainAdapter.requireAllowed(forbidden, true), forbidden);
        }
    }
}
