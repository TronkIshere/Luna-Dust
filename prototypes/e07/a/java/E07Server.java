import com.sun.net.httpserver.*;
import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Option A: Java-authoritative rules behind a localhost HTTP server (JDK only).
 *   java E07Server <port> <content.json>
 * GET /health; POST /combat (setup) -> {combat, hash}; POST /command {combat, skill, target} -> {events, hash, over}; POST /quit
 */
public final class E07Server {
    static Path contentPath; static long contentMtime = -1; static E07Rules rules;
    static final Map<String, E07Rules.State> combats = new ConcurrentHashMap<>();
    static int nextId = 1;

    /** Reloads content when the file changed (data-edit iteration loop). */
    @SuppressWarnings("unchecked")
    static synchronized E07Rules rules() throws IOException {
        long m = Files.getLastModifiedTime(contentPath).toMillis();
        if (m != contentMtime) { rules = new E07Rules((Map<String, Object>) E07Json.parse(Files.readString(contentPath))); contentMtime = m; }
        return rules;
    }

    public static void main(String[] a) throws Exception {
        contentPath = Path.of(a[1]);
        rules();
        // Bound to loopback only: nothing outside this machine can send commands.
        HttpServer srv = HttpServer.create(new InetSocketAddress("127.0.0.1", Integer.parseInt(a[0])), 0);
        srv.createContext("/", ex -> {
            try {
                String path = ex.getRequestURI().getPath();
                String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                Object resp = switch (path) {
                    case "/health" -> Map.of("ok", true);
                    case "/combat" -> createCombat(body);
                    case "/command" -> command(body);
                    case "/quit" -> { new Thread(() -> { srv.stop(0); System.exit(0); }).start(); yield Map.of("ok", true); }
                    default -> null;
                };
                send(ex, resp == null ? 404 : 200, resp == null ? Map.of("error", "not_found") : resp);
            } catch (Exception e) {
                send(ex, 400, Map.of("error", "bad_request", "detail", String.valueOf(e.getMessage())));
            }
        });
        srv.start();
        System.out.println("E07Server listening on 127.0.0.1:" + a[0]);
    }

    @SuppressWarnings("unchecked")
    static Object createCombat(String body) throws IOException {
        Map<String, Object> setup = (Map<String, Object>) E07Json.parse(body);
        E07Rules.State s = rules().create(setup);
        String id;
        synchronized (E07Server.class) { id = "c" + nextId++; }
        combats.put(id, s);
        return Map.of("combat", id, "hash", E07Rules.hash(s));
    }

    @SuppressWarnings("unchecked")
    static Object command(String body) throws IOException {
        Map<String, Object> c = (Map<String, Object>) E07Json.parse(body);
        E07Rules.State s = combats.get((String) c.get("combat"));
        if (s == null) throw new IllegalArgumentException("unknown combat");
        List<String> ev;
        synchronized (s) { ev = rules().apply(s, (String) c.get("skill"), ((Number) c.get("target")).intValue()); }
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("events", ev); r.put("hash", E07Rules.hash(s)); r.put("over", s.over);
        return r;
    }

    static void send(HttpExchange ex, int code, Object resp) throws IOException {
        byte[] b = E07Json.write(resp).getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json");
        ex.sendResponseHeaders(code, b.length);
        try (OutputStream o = ex.getResponseBody()) { o.write(b); }
    }
}
