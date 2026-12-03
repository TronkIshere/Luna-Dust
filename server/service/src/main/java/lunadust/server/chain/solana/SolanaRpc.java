package lunadust.server.chain.solana;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import tools.jackson.databind.json.JsonMapper;

/**
 * Minimal Solana JSON-RPC (E-17), parsed with Jackson (RPC replies carry floats and nulls): solanaj 1.28.0 hides a signature's execution error, so sending and status reads go
 * through raw JSON-RPC. Rate limits (HTTP 429 or "Too many requests") are retried with back-off.
 *
 * <p>P14 OPS-01: endpoints are tried in order (primary, then fallbacks) only when one is unreachable. With an expected
 * genesis hash, every endpoint must prove that cluster identity before its first call, so no read or write can reach
 * another cluster; a mismatch is never failed over and every call keeps failing.
 */
final class SolanaRpc {

    /** The RPC answered with a JSON-RPC error (for example a failed preflight simulation). */
    static final class RpcError extends RuntimeException {
        RpcError(String message) {
            super(message);
        }
    }

    /** The endpoint could not be reached (network error); the next endpoint may be tried. */
    static final class Unreachable extends IllegalStateException {
        Unreachable(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /** The endpoint serves another cluster than the configured one. Calls are refused, never failed over. */
    static final class NetworkMismatch extends IllegalStateException {
        NetworkMismatch(String message) {
            super(message);
        }
    }

    private static final int ATTEMPTS = 6;
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private final List<URI> endpoints;
    private final String genesis;
    private final Map<URI, String> observed = new ConcurrentHashMap<>();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    SolanaRpc(String url) {
        this(List.of(url), null);
    }

    SolanaRpc(List<String> urls, String expectedGenesis) {
        this.endpoints = urls.stream().map(URI::create).toList();
        this.genesis = expectedGenesis == null || expectedGenesis.isBlank() ? null : expectedGenesis;
    }

    /** Calls a method on the first reachable verified endpoint; throws {@link RpcError} for a JSON-RPC error. */
    Object call(String method, List<Object> params) {
        Unreachable last = null;
        for (URI endpoint : endpoints) {
            try {
                verify(endpoint);
                return send(endpoint, method, params);
            } catch (Unreachable e) {
                last = e;
            }
        }
        throw last;
    }

    /** Fresh identity check of every endpoint: its genesis hash, or {@code null} when unreachable. */
    Map<String, String> probe() {
        var result = new java.util.LinkedHashMap<String, String>();
        for (URI endpoint : endpoints) {
            try {
                String hash = String.valueOf(send(endpoint, "getGenesisHash", List.of()));
                observed.put(endpoint, hash);
                result.put(endpoint.getHost(), hash);
            } catch (RuntimeException e) {
                result.put(endpoint.getHost(), null);
            }
        }
        return result;
    }

    String expectedGenesis() {
        return genesis;
    }

    private void verify(URI endpoint) {
        if (genesis == null) return;
        String hash = observed.get(endpoint);
        if (hash == null) {
            hash = String.valueOf(send(endpoint, "getGenesisHash", List.of()));
            observed.put(endpoint, hash);
        }
        if (!genesis.equals(hash)) throw new NetworkMismatch("Solana endpoint " + endpoint.getHost() + " is not the configured cluster");
    }

    private Object send(URI endpoint, String method, List<Object> params) {
        String body = JSON.writeValueAsString(Map.of("jsonrpc", "2.0", "id", 1, "method", method, "params", params));
        for (int attempt = 1; ; attempt++) {
            String reply;
            int status;
            try {
                HttpResponse<String> response = http.send(HttpRequest.newBuilder(endpoint).timeout(Duration.ofSeconds(30))
                        .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build(),
                        HttpResponse.BodyHandlers.ofString());
                reply = response.body();
                status = response.statusCode();
            } catch (IOException e) {
                throw new Unreachable("Solana RPC unreachable: " + e.getMessage(), e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("interrupted", e);
            }
            boolean limited = status == 429 || reply.contains("Too many requests");
            if (limited && attempt < ATTEMPTS) {
                sleep(1_000L * attempt);
                continue;
            }
            Map<?, ?> parsed = JSON.readValue(reply, Map.class);
            if (parsed.get("error") instanceof Map<?, ?> error) {
                throw new RpcError(String.valueOf(error.get("message")));
            }
            return parsed.get("result");
        }
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
