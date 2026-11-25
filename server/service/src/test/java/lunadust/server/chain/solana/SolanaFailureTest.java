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
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lunadust.server.chain.BlockchainPort.AmbiguousSubmit;
import lunadust.server.chain.BlockchainPort.Attempt;
import lunadust.server.chain.BlockchainPort.Intent;
import lunadust.server.chain.BlockchainPort.Kind;
import lunadust.server.chain.BlockchainPort.Status;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.p2p.solanaj.core.Account;
import org.p2p.solanaj.utils.Base58;

/**
 * #142: Solana adapter failures without a validator. A scripted JSON-RPC endpoint on 127.0.0.1 answers per method, so
 * each failure is exact: RPC down, a lost send reply, a failed preflight, a transaction that executed and failed, and expiry.
 */
class SolanaFailureTest {

    private static final Pattern METHOD = Pattern.compile("\"method\":\"([a-zA-Z]+)\"");
    private static final Pattern TX = Pattern.compile("\"params\":\\[\"([A-Za-z0-9+/=]+)\"");

    /** method -> JSON-RPC body of the reply ("result" or "error" part), or null for a non-JSON 502 from a proxy. */
    private final Map<String, String> replies = new ConcurrentHashMap<>();
    private final Map<String, String> sent = new ConcurrentHashMap<>();
    private HttpServer server;
    private SolanaChainAdapter adapter;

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
        Path keypair = Files.createTempFile("luna-authority", ".json");
        Files.writeString(keypair, Arrays.toString(toInts(new Account().getSecretKey())));
        adapter = new SolanaChainAdapter("http://127.0.0.1:" + server.getAddress().getPort(), false, keypair.toString(),
                new Account().getPublicKey().toBase58(), "TokenzQdBNbLqP5VEhdkAS6EPFLC1PHnBqCXEpPxuEb", 0);
    }

    @AfterEach
    void stop() {
        server.stop(0);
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

    private static int[] toInts(byte[] bytes) {
        int[] values = new int[bytes.length];
        for (int i = 0; i < bytes.length; i++) {
            values[i] = bytes[i] & 0xff;
        }
        return values;
    }
}
