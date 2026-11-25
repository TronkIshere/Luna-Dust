package lunadust.server.chain.solana;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lunadust.server.chain.BlockchainPort;
import org.p2p.solanaj.core.Account;
import org.p2p.solanaj.core.AccountMeta;
import org.p2p.solanaj.core.PublicKey;
import org.p2p.solanaj.core.Transaction;
import org.p2p.solanaj.core.TransactionInstruction;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Solana adapter (#138, ADR-10, E-14, E-17) for a local validator or, with explicit approval, devnet. Mainnet is never
 * accepted. The server authority (a keypair file outside the repository) pays fees, holds the tLD mint authority and
 * the Core collection update authority.
 *
 * <p>Payloads: MINT {owner, amount} mints tLD to the owner's token account; TRANSFER {to, amount} and BURN {amount}
 * move or burn tLD held by the authority; FREEZE / THAW {asset, collection} set a Core asset's PermanentFreezeDelegate.
 * A preflight rejection or an invalid payload is a definite FAILED; a network error while sending throws (unknown).
 * Status reads the execution error from raw JSON-RPC, and a signature missing past its blockhash expiry is EXPIRED.
 */
@Component
@ConditionalOnProperty(name = "luna.chain.adapter", havingValue = "solana")
public class SolanaChainAdapter implements BlockchainPort {

    static final PublicKey SYSTEM = new PublicKey("11111111111111111111111111111111");
    static final PublicKey ATA = new PublicKey("ATokenGPvbdGVxr1b2hvZbsiqW5xWH25efTNsLJA8knL");
    static final PublicKey CORE = new PublicKey("CoREENxT6tW1HoK8ypY1SxRMZTcVPm7R94rH4PZNhX7d");
    static final String DEVNET = "https://api.devnet.solana.com";

    private final SolanaRpc rpc;
    private final Account authority;
    private final PublicKey mint;
    private final PublicKey tokenProgram;
    private final int decimals;
    private final Map<String, Long> expiries = new ConcurrentHashMap<>();  // signature -> last valid block height

    public SolanaChainAdapter(@Value("${luna.chain.solana.rpc}") String url,
                              @Value("${luna.chain.solana.devnet-approved:false}") boolean devnetApproved,
                              @Value("${luna.chain.solana.authority-keypair}") String keypair,
                              @Value("${luna.chain.solana.mint}") String mint,
                              @Value("${luna.chain.solana.token-program:TokenzQdBNbLqP5VEhdkAS6EPFLC1PHnBqCXEpPxuEb}") String tokenProgram,
                              @Value("${luna.chain.solana.decimals:0}") int decimals) throws IOException {
        requireAllowed(url, devnetApproved);
        this.rpc = new SolanaRpc(url);
        this.authority = Account.fromJson(Files.readString(Path.of(keypair)));
        this.mint = new PublicKey(mint);
        this.tokenProgram = new PublicKey(tokenProgram);
        this.decimals = decimals;
    }

    /** Local validators always; devnet only with the approval flag (ADR-10); anything else, including mainnet, never. */
    static void requireAllowed(String url, boolean devnetApproved) {
        String host = URI.create(url).getHost();
        boolean local = "127.0.0.1".equals(host) || "localhost".equals(host);
        if (local) {
            return;
        }
        if (DEVNET.equals(url.replaceAll("/+$", "")) && devnetApproved) {
            return;
        }
        throw new IllegalStateException("Solana endpoint not allowed: " + url
                + (DEVNET.equals(url.replaceAll("/+$", "")) ? " (set luna.chain.solana.devnet-approved=true)" : " (local validator or approved devnet only)"));
    }

    @Override
    public Attempt submit(Intent intent) {
        TransactionInstruction[] instructions;
        try {
            instructions = instructions(intent);
        } catch (RuntimeException invalid) {
            return new Attempt("invalid:" + intent.key(), Status.FAILED);  // never sent
        }
        Map<?, ?> latest = (Map<?, ?>) ((Map<?, ?>) rpc.call("getLatestBlockhash", List.of(Map.of("commitment", "confirmed")))).get("value");
        Transaction tx = new Transaction();
        for (TransactionInstruction instruction : instructions) {
            tx.addInstruction(instruction);
        }
        tx.setRecentBlockHash(String.valueOf(latest.get("blockhash")));
        tx.sign(authority);
        byte[] serialized = tx.serialize();
        String encoded = Base64.getEncoder().encodeToString(serialized);
        // One signer: the signature is bytes 1..64 (after the compact signature count); known before sending.
        String signature = org.p2p.solanaj.utils.Base58.encode(java.util.Arrays.copyOfRange(serialized, 1, 65));
        expiries.put(signature, ((Number) latest.get("lastValidBlockHeight")).longValue());
        try {
            rpc.call("sendTransaction", List.of(encoded, Map.of("encoding", "base64", "preflightCommitment", "confirmed")));
            return new Attempt(signature, Status.SUBMITTED);
        } catch (SolanaRpc.RpcError rejected) {
            expiries.remove(signature);
            return new Attempt("rejected:" + intent.key(), Status.FAILED);  // preflight failed: nothing was broadcast
        } catch (RuntimeException lost) {
            throw new AmbiguousSubmit(signature, "send reply lost: " + lost.getMessage(), lost);  // may have landed
        }
    }

    @Override
    public Status status(String attemptId) {
        if (attemptId.startsWith("invalid:") || attemptId.startsWith("rejected:")) {
            return Status.FAILED;
        }
        Map<?, ?> result = (Map<?, ?>) rpc.call("getSignatureStatuses", List.of(List.of(attemptId), Map.of("searchTransactionHistory", true)));
        Object entry = ((List<?>) result.get("value")).getFirst();
        if (entry instanceof Map<?, ?> status) {
            if (status.get("err") != null) {
                return Status.FAILED;  // executed and failed (E-17: solanaj would show this as finalized)
            }
            return switch (String.valueOf(status.get("confirmationStatus"))) {
                case "finalized" -> Status.FINALIZED;
                case "confirmed" -> Status.CONFIRMED;
                default -> Status.SUBMITTED;
            };
        }
        Long expiry = expiries.get(attemptId);
        if (expiry == null) {
            return Status.UNKNOWN;  // not seen and no expiry known (for example after a restart): reconcile
        }
        long height = ((Number) rpc.call("getBlockHeight", List.of(Map.of("commitment", "confirmed")))).longValue();
        return height > expiry ? Status.EXPIRED : Status.SUBMITTED;
    }

    @Override
    public long balance(String owner) {
        try {
            Map<?, ?> result = (Map<?, ?>) rpc.call("getTokenAccountBalance",
                    List.of(tokenAccount(new PublicKey(owner)).toBase58(), Map.of("commitment", "finalized")));
            return Long.parseLong(String.valueOf(((Map<?, ?>) result.get("value")).get("amount")));
        } catch (SolanaRpc.RpcError missing) {
            if (String.valueOf(missing.getMessage()).contains("could not find account")) {
                return 0;  // no token account yet
            }
            throw missing;
        }
    }

    @Override
    public String treasury() {
        return authority.getPublicKey().toBase58();
    }

    TransactionInstruction[] instructions(Intent intent) {
        Map<String, Object> p = intent.payload();
        return switch (intent.kind()) {
            case MINT -> {
                PublicKey owner = new PublicKey(String.valueOf(p.get("owner")));
                PublicKey account = tokenAccount(owner);
                yield new TransactionInstruction[] {createTokenAccount(owner, account), token(7, amount(p), null,
                        new AccountMeta(mint, false, true), new AccountMeta(account, false, true), new AccountMeta(authority.getPublicKey(), true, false))};
            }
            case TRANSFER -> {
                PublicKey to = new PublicKey(String.valueOf(p.get("to")));
                PublicKey destination = tokenAccount(to);
                yield new TransactionInstruction[] {createTokenAccount(to, destination), token(12, amount(p), (byte) decimals,
                        new AccountMeta(tokenAccount(authority.getPublicKey()), false, true), new AccountMeta(mint, false, false),
                        new AccountMeta(destination, false, true), new AccountMeta(authority.getPublicKey(), true, false))};
            }
            case BURN -> new TransactionInstruction[] {token(8, amount(p), null,
                    new AccountMeta(tokenAccount(authority.getPublicKey()), false, true), new AccountMeta(mint, false, true),
                    new AccountMeta(authority.getPublicKey(), true, false))};
            case FREEZE, THAW -> new TransactionInstruction[] {coreFreeze(new PublicKey(String.valueOf(p.get("asset"))),
                    new PublicKey(String.valueOf(p.get("collection"))), intent.kind() == Kind.FREEZE)};
        };
    }

    private static long amount(Map<String, Object> payload) {
        long amount = ((Number) payload.get("amount")).longValue();
        if (amount <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
        return amount;
    }

    /** The owner's associated token account for the tLD mint under the configured token program. */
    PublicKey tokenAccount(PublicKey owner) {
        return PublicKey.findProgramAddress(List.of(owner.toByteArray(), tokenProgram.toByteArray(), mint.toByteArray()), ATA).getAddress();
    }

    private TransactionInstruction createTokenAccount(PublicKey owner, PublicKey account) {
        return new TransactionInstruction(ATA, List.of(new AccountMeta(authority.getPublicKey(), true, true),
                new AccountMeta(account, false, true), new AccountMeta(owner, false, false), new AccountMeta(mint, false, false),
                new AccountMeta(SYSTEM, false, false), new AccountMeta(tokenProgram, false, false)), new byte[] {1});  // idempotent
    }

    private TransactionInstruction token(int instruction, long amount, Byte decimalsOrNull, AccountMeta... accounts) {
        ByteBuffer data = ByteBuffer.allocate(decimalsOrNull == null ? 9 : 10).order(ByteOrder.LITTLE_ENDIAN);
        data.put((byte) instruction).putLong(amount);
        if (decimalsOrNull != null) {
            data.put(decimalsOrNull);
        }
        return new TransactionInstruction(tokenProgram, List.of(accounts), data.array());
    }

    /** Core UpdatePluginV1 (6) with PermanentFreezeDelegate { frozen } (E-17 encoding). */
    private TransactionInstruction coreFreeze(PublicKey asset, PublicKey collection, boolean frozen) {
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        data.writeBytes(new byte[] {6, 5, (byte) (frozen ? 1 : 0)});
        return new TransactionInstruction(CORE, List.of(new AccountMeta(asset, false, true), new AccountMeta(collection, false, true),
                new AccountMeta(authority.getPublicKey(), true, true), new AccountMeta(authority.getPublicKey(), true, false),
                new AccountMeta(SYSTEM, false, false), new AccountMeta(CORE, false, false)), data.toByteArray());
    }
}
