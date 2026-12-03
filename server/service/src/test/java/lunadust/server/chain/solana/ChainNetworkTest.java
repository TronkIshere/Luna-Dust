package lunadust.server.chain.solana;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lunadust.server.chain.BlockchainPort.Intent;
import lunadust.server.chain.BlockchainPort.Kind;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.p2p.solanaj.core.Account;

/** P14 OPS-01: cluster identity per endpoint, RPC fallback, and the three chain health states. */
class ChainNetworkTest {
    private static final String TOKEN_PROGRAM = "TokenzQdBNbLqP5VEhdkAS6EPFLC1PHnBqCXEpPxuEb";
    private static final Pattern METHOD = Pattern.compile("\"method\":\"([a-zA-Z]+)\"");
    private final List<HttpServer> servers = new ArrayList<>();
    private final List<String> calls = new ArrayList<>();
    private Path keypair;

    /** A scripted RPC answering as a cluster with the given genesis, the mint owned by the token program. */
    private String rpc(String genesis) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        Map<String, String> replies = new ConcurrentHashMap<>(Map.of(
                "getGenesisHash", "\"result\":\"" + genesis + "\"",
                "getTokenAccountBalance", "\"result\":{\"context\":{\"slot\":1},\"value\":{\"amount\":\"7\"}}",
                "getAccountInfo", "\"result\":{\"context\":{\"slot\":1},\"value\":{\"owner\":\"" + TOKEN_PROGRAM + "\",\"executable\":true}}",
                "getLatestBlockhash", "\"result\":{\"context\":{\"slot\":1},\"value\":{\"blockhash\":\"" + new Account().getPublicKey().toBase58()
                        + "\",\"lastValidBlockHeight\":100}}"));
        server.createContext("/", exchange -> {
            Matcher m = METHOD.matcher(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            String name = m.find() ? m.group(1) : "";
            synchronized (calls) { calls.add(server.getAddress().getPort() + ":" + name); }
            byte[] out = ("{\"jsonrpc\":\"2.0\",\"id\":1," + replies.getOrDefault(name, "\"error\":{\"message\":\"unscripted\"}") + "}")
                    .getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, out.length);
            exchange.getResponseBody().write(out);
            exchange.close();
        });
        server.start();
        servers.add(server);
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    private SolanaChainAdapter adapter(String primary, String fallback, String genesis) throws Exception {
        keypair = Files.createTempFile("luna-authority", ".json");
        int[] secret = new int[64];
        byte[] bytes = new Account().getSecretKey();
        for (int i = 0; i < 64; i++) secret[i] = bytes[i] & 0xff;
        Files.writeString(keypair, java.util.Arrays.toString(secret));
        return new SolanaChainAdapter(primary, fallback, genesis, new Account().getPublicKey().toBase58(), false, keypair.toString(),
                new Account().getPublicKey().toBase58(), TOKEN_PROGRAM, 6);
    }

    @AfterEach
    void stop() throws Exception {
        servers.forEach(s -> s.stop(0));
        if (keypair != null) Files.deleteIfExists(keypair);
    }

    @Test
    void remoteEndpointsNeedApprovalAndTheDevnetIdentity() {
        String devnet = SolanaChainAdapter.DEVNET_GENESIS;
        assertDoesNotThrow(() -> SolanaChainAdapter.requireAllowed("https://devnet.helius-rpc.com/", true, devnet));
        assertThrows(IllegalStateException.class, () -> SolanaChainAdapter.requireAllowed("https://devnet.helius-rpc.com/", false, devnet));
        assertThrows(IllegalStateException.class, () -> SolanaChainAdapter.requireAllowed("https://devnet.helius-rpc.com/", true, ""),
                "a missing network identity fails startup");
        assertThrows(IllegalStateException.class, () -> SolanaChainAdapter.requireAllowed("https://api.mainnet-beta.solana.com", true, devnet));
        assertThrows(IllegalStateException.class, () -> SolanaChainAdapter.requireAllowed("http://devnet.example.com", true, devnet));
    }

    @Test
    void anEndpointOfAnotherClusterReceivesNoWriteAndFailsReadiness() throws Exception {
        var a = adapter(rpc("mainnet-genesis"), "", "expected-genesis");
        assertThrows(IllegalStateException.class, () -> a.submit(new Intent("mint:1", Kind.MINT, Map.of("owner", new Account().getPublicKey().toBase58(), "amount", 1))));
        assertFalse(calls.stream().anyMatch(c -> c.endsWith(":sendTransaction") || c.endsWith(":getLatestBlockhash")), calls.toString());
        assertEquals("mismatch", a.network().get("state"));
    }

    @Test
    void anUnreachablePrimaryFailsOverToAVerifiedFallback() throws Exception {
        String dead = rpc("g");
        servers.getFirst().stop(0);
        String fallback = rpc("g");
        var a = adapter(dead, fallback, "g");
        assertEquals(7L, a.balance(new Account().getPublicKey().toBase58()), "reads are served by the fallback");
        assertTrue(calls.stream().allMatch(c -> c.startsWith(fallback.substring(fallback.lastIndexOf(':') + 1) + ":")));
        assertEquals("healthy", a.network().get("state"));
    }

    @Test
    void noReachableEndpointIsDegradedNotFatal() throws Exception {
        String dead = rpc("g");
        servers.getFirst().stop(0);
        var a = adapter(dead, "", "g");
        assertEquals("degraded", a.network().get("state"));
        assertEquals("UP", new ChainHealth(adapter(rpc("g"), "", "g")).health().getStatus().getCode());
        assertEquals("DEGRADED", new ChainHealth(a).health().getStatus().getCode());
    }
}
