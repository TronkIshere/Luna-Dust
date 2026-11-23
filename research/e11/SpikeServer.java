import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

class SpikeServer {
    private static final class Session {
        final String refresh = UUID.randomUUID().toString();
        volatile String access = UUID.randomUUID().toString();
        final Set<String> applied = ConcurrentHashMap.newKeySet();
        final AtomicInteger steps = new AtomicInteger();
    }

    public static void main(String[] args) throws IOException {
        var sessions = new ConcurrentHashMap<String, Session>();
        var dropped = ConcurrentHashMap.<String>newKeySet();
        var server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.createContext("/", exchange -> {
            try (exchange) {
                var path = exchange.getRequestURI().getPath();
                var headers = exchange.getRequestHeaders();
                String id = headers.getFirst("X-Session");
                if (path.equals("/login")) {
                    var session = new Session();
                    var sessionId = UUID.randomUUID().toString();
                    sessions.put(sessionId, session);
                    respond(exchange, 200, """
                            {"session":"%s","access":"%s","refresh":"%s"}
                            """.formatted(sessionId, session.access, session.refresh));
                    return;
                }
                var session = id == null ? null : sessions.get(id);
                if (session == null) {
                    error(exchange, 404, "unknown_session", false);
                    return;
                }
                if (path.equals("/expire")) {
                    session.access = UUID.randomUUID().toString();
                    respond(exchange, 200, "{}");
                    return;
                }
                if (path.equals("/refresh")) {
                    if (!session.refresh.equals(headers.getFirst("X-Refresh"))) {
                        error(exchange, 401, "invalid_refresh", false);
                        return;
                    }
                    session.access = UUID.randomUUID().toString();
                    respond(exchange, 200, "{\"access\":\"" + session.access + "\"}");
                    return;
                }
                if (!("Bearer " + session.access).equals(headers.getFirst("Authorization"))) {
                    error(exchange, 401, "expired_access", true);
                    return;
                }
                if (path.equals("/apply")) {
                    var key = headers.getFirst("Idempotency-Key");
                    if (key == null || key.isBlank()) {
                        error(exchange, 400, "missing_key", false);
                        return;
                    }
                    synchronized (session) {
                        if (session.applied.add(key)) {
                            session.steps.incrementAndGet();
                        }
                    }
                    if ("1".equals(headers.getFirst("X-Drop")) && dropped.add(id + "/" + key)) {
                        try {
                            Thread.sleep(350);
                        } catch (InterruptedException interrupted) {
                            Thread.currentThread().interrupt();
                        }
                        return;
                    }
                } else if (path.equals("/resume")) {
                    if ("1".equals(headers.getFirst("X-Drop"))) {
                        return;
                    }
                } else {
                    error(exchange, 404, "unknown_route", false);
                    return;
                }
                var count = session.steps.get();
                var digest = MessageDigest.getInstance("SHA-256");
                var hash = HexFormat.of().formatHex(digest.digest(("steps=" + count).getBytes(StandardCharsets.UTF_8)));
                respond(exchange, 200, "{\"steps\":" + count + ",\"hash\":\"" + hash + "\"}");
            } catch (java.security.NoSuchAlgorithmException impossible) {
                throw new IllegalStateException(impossible);
            }
        });
        server.start();
        System.out.println(server.getAddress().getPort());
        System.out.flush();
    }

    private static void error(HttpExchange exchange, int status, String code, boolean retryable)
            throws IOException {
        respond(exchange, status, "{\"code\":\"" + code + "\",\"retryable\":" + retryable + "}");
    }

    private static void respond(HttpExchange exchange, int status, String json) throws IOException {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, body.length);
        exchange.getResponseBody().write(body);
    }
}
