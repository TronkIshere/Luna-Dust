package lunadust.server.chain.solana;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import lunadust.server.chain.BlockchainPort.Attempt;
import lunadust.server.chain.BlockchainPort.Intent;
import lunadust.server.chain.BlockchainPort.Kind;
import lunadust.server.chain.BlockchainPort.Status;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.p2p.solanaj.core.Account;

/**
 * #141 devnet evidence (ADR-10 approves devnet): the adapter mints tLD on the official devnet mint to a fresh wallet and
 * reads it back. Opt-in: LUNA_SOLANA_DEVNET_KEYPAIR (the authority file outside the repository) and LUNA_SOLANA_DEVNET_MINT.
 */
@EnabledIfEnvironmentVariable(named = "LUNA_SOLANA_DEVNET_KEYPAIR", matches = ".+")
class SolanaDevnetSmokeTest {

    @Test
    void theAdapterMintsTldOnDevnet() throws Exception {
        SolanaChainAdapter adapter = new SolanaChainAdapter(SolanaChainAdapter.DEVNET, true,
                System.getenv("LUNA_SOLANA_DEVNET_KEYPAIR"), System.getenv("LUNA_SOLANA_DEVNET_MINT"),
                "TokenzQdBNbLqP5VEhdkAS6EPFLC1PHnBqCXEpPxuEb", 0);
        String wallet = new Account().getPublicKey().toBase58();
        Attempt attempt = adapter.submit(new Intent("devnet-smoke:" + wallet, Kind.MINT, Map.of("owner", wallet, "amount", 3)));
        Status status = attempt.status();
        for (int i = 0; i < 60 && status != Status.FINALIZED && status != Status.FAILED; i++) {
            Thread.sleep(2_000);  // public RPC: poll gently
            status = adapter.status(attempt.id());
        }
        System.out.println("DEVNET MINT 3 tLD to " + wallet + " -> " + status + " tx " + attempt.id());
        assertEquals(Status.FINALIZED, status);
        assertEquals(3, adapter.balance(wallet));
        System.out.println("DEVNET balance " + adapter.balance(wallet) + " tLD at " + wallet);
    }
}
