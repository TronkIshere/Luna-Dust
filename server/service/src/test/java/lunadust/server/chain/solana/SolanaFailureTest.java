package lunadust.server.chain.solana;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lunadust.content.ContentJson;
import lunadust.server.chain.BlockchainPort.AmbiguousSubmit;
import lunadust.server.chain.BlockchainPort.Attempt;
import lunadust.server.chain.BlockchainPort.Intent;
import lunadust.server.chain.BlockchainPort.Kind;
import lunadust.server.chain.BlockchainPort.Status;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.p2p.solanaj.core.Account;
import org.p2p.solanaj.core.AccountMeta;
import org.p2p.solanaj.core.PublicKey;
import org.p2p.solanaj.core.Transaction;
import org.p2p.solanaj.core.TransactionInstruction;
import org.p2p.solanaj.utils.Base58;
import org.p2p.solanaj.utils.TweetNaclFast;

/**
 * #142: Solana adapter failures without a validator. A scripted JSON-RPC endpoint on 127.0.0.1 answers per method, so
 * each failure is exact: RPC down, a lost send reply, a failed preflight, a transaction that executed and failed, and expiry.
 */
class SolanaFailureTest {
    private static final String TOKEN_PROGRAM = "TokenzQdBNbLqP5VEhdkAS6EPFLC1PHnBqCXEpPxuEb";

    private static final Pattern METHOD = Pattern.compile("\"method\":\"([a-zA-Z]+)\"");
    private static final Pattern TX = Pattern.compile("\"params\":\\[\"([A-Za-z0-9+/=]+)\"");

    /** method -> JSON-RPC body of the reply ("result" or "error" part), or null for a non-JSON 502 from a proxy. */
    private final Map<String, String> replies = new ConcurrentHashMap<>();
    private final Map<String, String> sent = new ConcurrentHashMap<>();
    private HttpServer server;
    private SolanaChainAdapter adapter;
    private Path keypair;

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            Matcher method = METHOD.matcher(body);
            String name = method.find() ? method.group(1) : "";
            Matcher tx = TX.matcher(body);
            if (name.equals("sendTransaction") && tx.find()) {
                sent.put("tx", tx.group(1));
            }
            String reply = replies.get(name);
            byte[] out = (reply == null ? "<html>502 Bad Gateway</html>" : "{\"jsonrpc\":\"2.0\",\"id\":1," + reply + "}")
                    .getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(reply == null ? 502 : 200, out.length);
            exchange.getResponseBody().write(out);
            exchange.close();
        });
        server.start();
        replies.put("getLatestBlockhash", "\"result\":{\"context\":{\"slot\":1},\"value\":{\"blockhash\":\""
                + new Account().getPublicKey().toBase58() + "\",\"lastValidBlockHeight\":100}}");
        keypair = Files.createTempFile("luna-authority", ".json");
        Files.writeString(keypair, Arrays.toString(toInts(new Account().getSecretKey())));
        adapter = new SolanaChainAdapter("http://127.0.0.1:" + server.getAddress().getPort(), false, keypair.toString(),
                new Account().getPublicKey().toBase58(), TOKEN_PROGRAM, 0);
    }

    @AfterEach
    void stop() throws Exception {
        server.stop(0);
        if (keypair != null) Files.deleteIfExists(keypair);
    }

    private static Intent mint() {
        return new Intent("mint:" + System.nanoTime(), Kind.MINT, Map.of("owner", new Account().getPublicKey().toBase58(), "amount", 1));
    }

    @Test
    void aDownRpcIsNeverASuccessAndSendsNothing() {
        server.stop(0);
        RuntimeException down = assertThrows(RuntimeException.class, () -> adapter.submit(mint()));
        assertFalse(down instanceof AmbiguousSubmit, "nothing was signed and sent: the outbox records unknown without an attempt");
        assertThrows(RuntimeException.class, () -> adapter.status("5".repeat(87)));
        assertThrows(RuntimeException.class, () -> adapter.balance(new Account().getPublicKey().toBase58()));
    }

    @Test
    void aLostSendReplyCarriesTheSignatureAndResolvesByStatus() {
        AmbiguousSubmit lost = assertThrows(AmbiguousSubmit.class, () -> adapter.submit(mint()));  // sendTransaction gets a 502
        byte[] tx = Base64.getDecoder().decode(sent.get("tx"));
        assertEquals(Base58.encode(Arrays.copyOfRange(tx, 1, 65)), lost.attemptId(), "the attempt ID is the transaction's signature");

        replies.put("getSignatureStatuses", "\"result\":{\"context\":{\"slot\":1},\"value\":[null]}");
        replies.put("getBlockHeight", "\"result\":90");
        assertEquals(Status.SUBMITTED, adapter.status(lost.attemptId()), "not seen yet, blockhash still valid");
        replies.put("getBlockHeight", "\"result\":101");
        assertEquals(Status.EXPIRED, adapter.status(lost.attemptId()), "not seen and past its last valid block height");
        replies.put("getSignatureStatuses", "\"result\":{\"context\":{\"slot\":1},\"value\":[{\"err\":null,\"confirmationStatus\":\"finalized\"}]}");
        assertEquals(Status.FINALIZED, adapter.status(lost.attemptId()), "it landed after all");
    }

    @Test
    void aFailedPreflightIsADefiniteFailure() {
        replies.put("sendTransaction", "\"error\":{\"code\":-32002,\"message\":\"Transaction simulation failed\"}");
        Attempt attempt = adapter.submit(mint());
        assertEquals(Status.FAILED, attempt.status());
        assertTrue(attempt.id().startsWith("rejected:"));
        assertEquals(Status.FAILED, adapter.status(attempt.id()));
    }

    @Test
    void anExecutedButFailedTransactionIsFailedNotFinalized() {
        replies.put("sendTransaction", "\"result\":\"sig\"");
        Attempt attempt = adapter.submit(mint());
        assertEquals(Status.SUBMITTED, attempt.status());
        replies.put("getSignatureStatuses", "\"result\":{\"context\":{\"slot\":1},\"value\":[{\"err\":{\"InstructionError\":[0,{\"Custom\":9}]},"
                + "\"confirmationStatus\":\"finalized\"}]}");
        assertEquals(Status.FAILED, adapter.status(attempt.id()), "E-17: a finalized transaction with an error failed");
    }

    @Test
    void marketDepositMatchesTheMintAmountWalletAndUniqueMemo() throws Exception {
        var market = new SolanaChainAdapter("http://127.0.0.1:" + server.getAddress().getPort(), false, keypair.toString(),
                new Account().getPublicKeyBase58(), TOKEN_PROGRAM, 6);
        var wallet = new Account().getPublicKeyBase58();
        byte[] mint = new byte[82];
        mint[44] = 6;
        mint[45] = 1;
        replies.put("getAccountInfo", "\"result\":" + ContentJson.write(Map.of("value",
                Map.of("owner", TOKEN_PROGRAM, "data", List.of(Base64.getEncoder().encodeToString(mint), "base64")))));
        market.verifyMarketMint();
        assertThrows(IllegalStateException.class, adapter::verifyMarketMint);

        var quote = market.marketDeposit(wallet, 2_000_000, "market-deposit-a");
        var keys = new ArrayList<>(List.of(wallet));
        for (var instruction : quote) {
            if (!keys.contains(instruction.program())) keys.add(instruction.program());
            for (var account : instruction.accounts()) if (!keys.contains(account.address())) keys.add(account.address());
        }
        var instructions = quote.stream().map(ix -> Map.of("programIdIndex", keys.indexOf(ix.program()), "data", ix.data(),
                "accounts", ix.accounts().stream().map(account -> keys.indexOf(account.address())).toList())).toList();
        var meta = new LinkedHashMap<String, Object>();
        meta.put("err", null);
        var transaction = Map.of("message", Map.of("header", Map.of("numRequiredSignatures", 1), "accountKeys", keys,
                "instructions", instructions));
        replies.put("getTransaction", "\"result\":" + ContentJson.write(Map.of("meta", meta, "transaction", transaction)));
        String signature = "8".repeat(88);
        assertTrue(market.finalized(signature, quote));
        assertFalse(market.finalized(signature, market.marketDeposit(wallet, 1_000_000, "market-deposit-a")));
        assertFalse(market.finalized(signature, market.marketDeposit(wallet, 2_000_000, "market-deposit-b")));
        assertFalse(market.finalized(signature, market.marketDeposit(new Account().getPublicKeyBase58(), 2_000_000, "market-deposit-a")));
    }

    @Test
    void walletSigningAcceptsOnlyTheExactSignedDepositDraft() throws Exception {
        var market = new SolanaChainAdapter("http://127.0.0.1:" + server.getAddress().getPort(), false, keypair.toString(),
                new Account().getPublicKeyBase58(), TOKEN_PROGRAM, 6);
        var wallet = new Account();
        String address = wallet.getPublicKeyBase58();
        var draft = market.prepareMarketDeposit(address, 4_000_000, "market-deposit-a");
        var wire = Base64.getDecoder().decode(draft.transaction());
        var signer = new TweetNaclFast.Signature(wallet.getPublicKey().toByteArray(), wallet.getSecretKey());
        byte[] signature = signer.detached(Arrays.copyOfRange(wire, 65, wire.length));
        System.arraycopy(signature, 0, wire, 1, signature.length);
        String signed = Base64.getEncoder().encodeToString(wire);
        assertEquals(Base58.encode(signature), market.marketDepositSignature(address, 4_000_000, "market-deposit-a", draft.blockhash(), signed));
        assertThrows(IllegalArgumentException.class, () ->
                market.marketDepositSignature(address, 5_000_000, "market-deposit-a", draft.blockhash(), signed));
        assertThrows(IllegalArgumentException.class, () ->
                market.marketDepositSignature(address, 4_000_000, "market-deposit-b", draft.blockhash(), signed));
        wire[2] ^= 1;
        String badSignature = Base64.getEncoder().encodeToString(wire);
        assertThrows(IllegalArgumentException.class, () ->
                market.marketDepositSignature(address, 4_000_000, "market-deposit-a", draft.blockhash(), badSignature));
    }

    @Test
    void walletRecompilationPreservesInstructionAccountsAndPrivileges() throws Exception {
        var market = new SolanaChainAdapter("http://127.0.0.1:" + server.getAddress().getPort(), false, keypair.toString(),
                new Account().getPublicKeyBase58(), TOKEN_PROGRAM, 6);
        var wallet = new Account();
        String address = wallet.getPublicKeyBase58();
        var draft = market.prepareMarketDeposit(address, 250_000, "recompiled-deposit");
        byte[] original = Base64.getDecoder().decode(draft.transaction());
        int accountCount = original[68];
        byte[] recompiled = original.clone();
        swapLegacyAccounts(recompiled, accountCount - 2, accountCount - 1);
        String signed = signLegacyDeposit(recompiled, wallet);
        assertEquals(Base58.encode(Arrays.copyOfRange(recompiled, 1, 65)),
                market.marketDepositSignature(address, 250_000, "recompiled-deposit", draft.blockhash(), signed));

        byte[] changedPrivileges = original.clone();
        swapLegacyAccounts(changedPrivileges, 1, accountCount - 1);
        String invalid = signLegacyDeposit(changedPrivileges, wallet);
        assertThrows(IllegalArgumentException.class, () ->
                market.marketDepositSignature(address, 250_000, "recompiled-deposit", draft.blockhash(), invalid));
    }

    @Test
    void phantomPriorityFeesAreCheckedOnSubmissionAndFinality() throws Exception {
        var market = new SolanaChainAdapter("http://127.0.0.1:" + server.getAddress().getPort(), false, keypair.toString(),
                new Account().getPublicKeyBase58(), TOKEN_PROGRAM, 6);
        var wallet = new Account();
        String address = wallet.getPublicKeyBase58();
        String memo = "phantom-deposit";
        var draft = market.prepareMarketDeposit(address, 250_000, memo);
        var steps = market.marketDeposit(address, 250_000, memo);
        byte[] actual = transactionWithPriority(wallet, draft.blockhash(), steps, "03d8b8050000000000");
        String encoded = Base64.getEncoder().encodeToString(actual);
        String signature = market.marketDepositSignature(address, 250_000, memo, draft.blockhash(), encoded);
        replies.put("getTransaction", "\"result\":" + ContentJson.write(Map.of(
                "meta", Map.of(), "transaction", List.of(encoded, "base64"))));
        assertTrue(market.marketDepositFinalized(signature, address, 250_000, memo));
        assertFalse(market.marketDepositFinalized(signature, address, 500_000, memo));
        assertFalse(market.marketDepositFinalized("8".repeat(88), address, 250_000, memo));

        byte[] overLimit = transactionWithPriority(wallet, draft.blockhash(), steps, "0340420f0000000000");
        assertThrows(IllegalArgumentException.class, () -> market.marketDepositSignature(address, 250_000, memo,
                draft.blockhash(), Base64.getEncoder().encodeToString(overLimit)));
    }

    private static byte[] transactionWithPriority(Account wallet, String blockhash,
            List<lunadust.server.chain.WeaponChain.Instruction> steps, String computePrice) {
        var budget = new PublicKey("ComputeBudget111111111111111111111111111111");
        var tx = new Transaction();
        tx.addInstruction(new TransactionInstruction(budget, List.of(), HexFormat.of().parseHex(computePrice)));
        tx.addInstruction(new TransactionInstruction(budget, List.of(), HexFormat.of().parseHex("02400d0300")));
        for (var step : steps) {
            var accounts = step.accounts().stream().map(meta ->
                    new AccountMeta(new PublicKey(meta.address()), meta.signer(), meta.writable())).toList();
            tx.addInstruction(new TransactionInstruction(new PublicKey(step.program()), accounts, Base58.decode(step.data())));
        }
        tx.setRecentBlockHash(blockhash);
        tx.sign(wallet);
        return tx.serialize();
    }

    private static void swapLegacyAccounts(byte[] wire, int first, int second) {
        // This fixture has one signature, a three-byte legacy header, and one-byte instruction lengths.
        int keyStart = 69;
        int firstKey = keyStart + first * 32;
        int secondKey = keyStart + second * 32;
        byte[] key = Arrays.copyOfRange(wire, firstKey, firstKey + 32);
        System.arraycopy(wire, secondKey, wire, firstKey, 32);
        System.arraycopy(key, 0, wire, secondKey, 32);
        int offset = keyStart + wire[68] * 32 + 32;
        int instructions = wire[offset++];
        for (int i = 0; i < instructions; i++) {
            swapIndex(wire, offset++, first, second);
            int accounts = wire[offset++];
            for (int account = 0; account < accounts; account++) {
                swapIndex(wire, offset++, first, second);
            }
            offset += 1 + wire[offset];
        }
    }

    private static void swapIndex(byte[] wire, int index, int first, int second) {
        if (wire[index] == first) wire[index] = (byte) second;
        else if (wire[index] == second) wire[index] = (byte) first;
    }

    private static String signLegacyDeposit(byte[] wire, Account wallet) {
        var signer = new TweetNaclFast.Signature(wallet.getPublicKey().toByteArray(), wallet.getSecretKey());
        byte[] signature = signer.detached(Arrays.copyOfRange(wire, 65, wire.length));
        System.arraycopy(signature, 0, wire, 1, signature.length);
        return Base64.getEncoder().encodeToString(wire);
    }

    private static int[] toInts(byte[] bytes) {
        int[] values = new int[bytes.length];
        for (int i = 0; i < bytes.length; i++) {
            values[i] = bytes[i] & 0xff;
        }
        return values;
    }
}
