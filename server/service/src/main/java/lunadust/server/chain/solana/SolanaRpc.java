package lunadust.server.chain.solana;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import tools.jackson.databind.json.JsonMapper;

/**
 * Minimal Solana JSON-RPC (E-17), parsed with Jackson (RPC replies carry floats and nulls): solanaj 1.28.0 hides a signature's execution error, so sending and status reads go
 * through raw JSON-RPC. Rate limits (HTTP 429 or "Too many requests") are retried with back-off.
 */
final class SolanaRpc {

    /** The RPC answered with a JSON-RPC error (for example a failed preflight simulation). */
    static final class RpcError extends RuntimeException {
        RpcError(String message) {
            super(message);
        }
    }

    private static final int ATTEMPTS = 6;
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private final URI endpoint;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    SolanaRpc(String url) {
        this.endpoint = URI.create(url);
    }

    /** Calls a method and returns its {@code result}; throws {@link RpcError} for a JSON-RPC error. */
    Object call(String method, List<Object> params) {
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
                throw new IllegalStateException("Solana RPC unreachable: " + e.getMessage(), e);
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
