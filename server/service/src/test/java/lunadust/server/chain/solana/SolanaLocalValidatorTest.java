package lunadust.server.chain.solana;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import lunadust.server.chain.BlockchainPort.Attempt;
import lunadust.server.chain.BlockchainPort.Intent;
import lunadust.server.chain.BlockchainPort.Kind;
import lunadust.server.chain.BlockchainPort.Status;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.p2p.solanaj.core.Account;
import org.p2p.solanaj.core.AccountMeta;
import org.p2p.solanaj.core.PublicKey;
import org.p2p.solanaj.core.Transaction;
import org.p2p.solanaj.core.TransactionInstruction;

/**
 * #138 AC 1 on a running local validator with the Core program cloned (DEVELOPMENT_ENVIRONMENT §4.7). Opt-in:
 * set LUNA_SOLANA_TEST_RPC=http://127.0.0.1:8899. Mint, transfer, burn, freeze and thaw all go through the port.
 */
@EnabledIfEnvironmentVariable(named = "LUNA_SOLANA_TEST_RPC", matches = "http://(127\\.0\\.0\\.1|localhost):\\d+")
class SolanaLocalValidatorTest {

    static final PublicKey TOKEN_2022 = new PublicKey("TokenzQdBNbLqP5VEhdkAS6EPFLC1PHnBqCXEpPxuEb");
    static String url;
    static SolanaRpc rpc;
    static Account authority;
    static Account mint;
    static SolanaChainAdapter adapter;

    @BeforeAll
    static void setUp() throws Exception {
        url = System.getenv("LUNA_SOLANA_TEST_RPC");
        rpc = new SolanaRpc(url);
        authority = new Account();
        confirm(String.valueOf(rpc.call("requestAirdrop", List.of(authority.getPublicKey().toBase58(), 2_000_000_000L))));
        mint = new Account();
        long rent = ((Number) rpc.call("getMinimumBalanceForRentExemption", List.of(82))).longValue();
        ByteBuffer create = ByteBuffer.allocate(52).order(ByteOrder.LITTLE_ENDIAN).putInt(0).putLong(rent).putLong(82);
        create.put(TOKEN_2022.toByteArray());
        ByteArrayOutputStream init = new ByteArrayOutputStream();
        init.write(20);  // InitializeMint2
        init.write(0);   // decimals 0 (ADR-10)
        init.writeBytes(authority.getPublicKey().toByteArray());
        init.write(0);   // no freeze authority (ADR-10)
        send(List.of(authority, mint),
                new TransactionInstruction(SolanaChainAdapter.SYSTEM, List.of(new AccountMeta(authority.getPublicKey(), true, true),
                        new AccountMeta(mint.getPublicKey(), true, true)), create.array()),
                new TransactionInstruction(TOKEN_2022, List.of(new AccountMeta(mint.getPublicKey(), false, true)), init.toByteArray()));
        Path keypair = Files.createTempFile("luna-authority", ".json");
        Files.writeString(keypair, Arrays.toString(toInts(authority.getSecretKey())));
        adapter = new SolanaChainAdapter(url, false, keypair.toString(), mint.getPublicKey().toBase58(), TOKEN_2022.toBase58(), 0);
    }

    private static int[] toInts(byte[] bytes) {
        int[] values = new int[bytes.length];
        for (int i = 0; i < bytes.length; i++) {
            values[i] = bytes[i] & 0xff;
        }
        return values;
    }

    private Status run(Kind kind, Map<String, Object> payload) throws Exception {
        Attempt attempt = adapter.submit(new Intent(kind + ":" + System.nanoTime(), kind, payload));
        Status status = attempt.status();
        for (int i = 0; i < 80 && status != Status.FINALIZED && status != Status.FAILED && status != Status.EXPIRED; i++) {
            Thread.sleep(500);
            status = adapter.status(attempt.id());
        }
        System.out.println("SOLANA " + kind + " " + payload + " -> " + status + " " + attempt.id());
        return status;
    }

    private static long balance(PublicKey owner) {
        Map<?, ?> result = (Map<?, ?>) rpc.call("getTokenAccountBalance", List.of(adapter.tokenAccount(owner).toBase58(), Map.of("commitment", "finalized")));
        return Long.parseLong(String.valueOf(((Map<?, ?>) result.get("value")).get("amount")));
    }

    @Test
    void mintTransferBurnFreezeAndThawThroughThePort() throws Exception {
        Account player = new Account();
        Account friend = new Account();
        assertEquals(Status.FINALIZED, run(Kind.MINT, Map.of("owner", player.getPublicKey().toBase58(), "amount", 5)));
        assertEquals(5, balance(player.getPublicKey()));

        assertEquals(Status.FINALIZED, run(Kind.MINT, Map.of("owner", authority.getPublicKey().toBase58(), "amount", 10)));
        assertEquals(Status.FINALIZED, run(Kind.TRANSFER, Map.of("to", friend.getPublicKey().toBase58(), "amount", 3)));
        assertEquals(3, balance(friend.getPublicKey()));
        assertEquals(Status.FINALIZED, run(Kind.BURN, Map.of("amount", 2)));
        assertEquals(5, balance(authority.getPublicKey()));

        // A Core asset in a collection, owned by the player, created with PermanentFreezeDelegate { frozen: false }.
        confirm(String.valueOf(rpc.call("requestAirdrop", List.of(player.getPublicKey().toBase58(), 100_000_000L))));
        Account collection = new Account();
        Account asset = new Account();
        send(List.of(authority, collection), core(21, List.of(meta(collection, true, true), meta(authority, false, false),
                meta(authority, true, true), meta(SolanaChainAdapter.SYSTEM, false, false)), "LunaDust Local Test", "https://example.invalid/c.json", null));
        send(List.of(authority, asset), core(20, List.of(meta(asset, true, true), meta(collection, false, true), meta(authority, true, false),
                meta(authority, true, true), meta(player.getPublicKey(), false, false), meta(SolanaChainAdapter.CORE, false, false),
                meta(SolanaChainAdapter.SYSTEM, false, false), meta(SolanaChainAdapter.CORE, false, false)), "Badge", "https://example.invalid/b.json",
                new byte[] {5, 0, 1, 2}));
        Map<String, Object> target = Map.of("asset", asset.getPublicKey().toBase58(), "collection", collection.getPublicKey().toBase58());

        assertEquals(Status.FINALIZED, run(Kind.FREEZE, target));
        assertNotNull(transferAsset(asset, collection, player, friend), "a frozen asset cannot be transferred");
        assertEquals(Status.FINALIZED, run(Kind.THAW, target));
        assertEquals(null, transferAsset(asset, collection, player, friend), "a thawed asset transfers");
    }

    @Test
    void errorsAreDefiniteOrUnknownAsDocumented() throws Exception {
        assertEquals(Status.FAILED, run(Kind.MINT, Map.of("owner", "not-a-key", "amount", 1)), "invalid payload, never sent");
        assertEquals(Status.FAILED, run(Kind.MINT, Map.of("owner", authority.getPublicKey().toBase58(), "amount", 0)), "non-positive amount");
        assertEquals(Status.FAILED, run(Kind.TRANSFER, Map.of("to", new Account().getPublicKey().toBase58(), "amount", 1_000_000)),
                "preflight rejects a transfer above the balance");
        String unknownSignature = "5".repeat(87);
        assertEquals(Status.UNKNOWN, adapter.status(unknownSignature), "a signature never seen and with no expiry known");
    }

    /** Core TransferV1 signed by the owner; returns the on-chain error, or null when it succeeded. */
    private static Object transferAsset(Account asset, Account collection, Account owner, Account to) throws Exception {
        String signature;
        try {
            signature = send(List.of(owner), new TransactionInstruction(SolanaChainAdapter.CORE, List.of(
                    meta(asset, false, true), meta(collection, false, false), meta(owner, true, true), meta(owner, true, false),
                    meta(to, false, false), meta(SolanaChainAdapter.CORE, false, false), meta(SolanaChainAdapter.CORE, false, false)),
                    new byte[] {14, 0}));
        } catch (SolanaRpc.RpcError preflight) {
            return preflight.getMessage();
        }
        Map<?, ?> result = (Map<?, ?>) rpc.call("getSignatureStatuses", List.of(List.of(signature), Map.of("searchTransactionHistory", true)));
        return ((Map<?, ?>) ((List<?>) result.get("value")).getFirst()).get("err");
    }

    private static TransactionInstruction core(int instruction, List<AccountMeta> accounts, String name, String uri, byte[] plugin) {
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        data.write(instruction);
        if (instruction == 20) {
            data.write(0);  // DataState::AccountState
        }
        writeString(data, name);
        writeString(data, uri);
        if (plugin == null) {
            data.write(0);
        } else {
            data.write(1);
            data.writeBytes(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(1).array());
            data.writeBytes(plugin);
        }
        data.write(0);  // externalPluginAdapters: None
        return new TransactionInstruction(SolanaChainAdapter.CORE, accounts, data.toByteArray());
    }

    private static void writeString(ByteArrayOutputStream out, String value) {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        out.writeBytes(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(bytes.length).array());
        out.writeBytes(bytes);
    }

    private static AccountMeta meta(Account account, boolean signer, boolean writable) {
        return new AccountMeta(account.getPublicKey(), signer, writable);
    }

    private static AccountMeta meta(PublicKey key, boolean signer, boolean writable) {
        return new AccountMeta(key, signer, writable);
    }

    private static String send(List<Account> signers, TransactionInstruction... instructions) throws Exception {
        Map<?, ?> latest = (Map<?, ?>) ((Map<?, ?>) rpc.call("getLatestBlockhash", List.of(Map.of("commitment", "confirmed")))).get("value");
        Transaction tx = new Transaction();
        for (TransactionInstruction instruction : instructions) {
            tx.addInstruction(instruction);
        }
        tx.setRecentBlockHash(String.valueOf(latest.get("blockhash")));
        tx.sign(signers);
        String signature = String.valueOf(rpc.call("sendTransaction", List.of(
                java.util.Base64.getEncoder().encodeToString(tx.serialize()), Map.of("encoding", "base64", "skipPreflight", true))));
        return confirm(signature);
    }

    private static String confirm(String signature) throws Exception {
        for (int i = 0; i < 80; i++) {
            Map<?, ?> result = (Map<?, ?>) rpc.call("getSignatureStatuses", List.of(List.of(signature)));
            Object entry = ((List<?>) result.get("value")).getFirst();
            if (entry instanceof Map<?, ?> status && "finalized".equals(status.get("confirmationStatus"))) {
                return signature;
            }
            Thread.sleep(500);
        }
        throw new IllegalStateException("not finalized: " + signature);
    }

}
