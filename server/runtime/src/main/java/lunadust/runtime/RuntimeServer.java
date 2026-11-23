package lunadust.runtime;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import lunadust.content.ContentCatalog;
import lunadust.wire.WireContract;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.CountDownLatch;

/** Private Java authority host for a single local game process. */
public final class RuntimeServer {
    private RuntimeServer() {}

    public static void main(String[] args) throws IOException, InterruptedException {
        if (args.length != 3 || !args[2].matches("[a-f0-9]{32}")) {
            throw new IllegalArgumentException("Usage: RuntimeServer <package> <ready-file> <session-token>");
        }
        Path root = Path.of(args[0]);
        Path ready = Path.of(args[1]);
        String token = args[2];
        var catalogue = ContentCatalog.load(root.resolve("content/slice.json"));
        new WireContract(root.resolve("contracts/v1/schema.json"));

        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 8);
        String healthPath = "/" + token + "/health";
        server.createContext(healthPath, exchange -> health(exchange, healthPath, catalogue.hash));
        Runtime.getRuntime().addShutdownHook(new Thread(() -> server.stop(0)));
        server.start();

        Path pending = ready.resolveSibling(ready.getFileName() + ".tmp");
        try {
            String data = "{\"port\":" + server.getAddress().getPort() + ",\"content_hash\":\"" + catalogue.hash + "\"}";
            Files.writeString(pending, data);
            Files.move(pending, ready, StandardCopyOption.ATOMIC_MOVE);
            new CountDownLatch(1).await();
        } finally {
            server.stop(0);
            Files.deleteIfExists(pending);
            Files.deleteIfExists(ready);
        }
    }

    private static void health(HttpExchange exchange, String path, String hash) throws IOException {
        try (exchange) {
            if (!exchange.getRequestMethod().equals("GET") || !exchange.getRequestURI().getPath().equals(path)) {
                exchange.sendResponseHeaders(404, -1);
                return;
            }
            byte[] content = hash.getBytes(StandardCharsets.US_ASCII);
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=us-ascii");
            exchange.sendResponseHeaders(200, content.length);
            exchange.getResponseBody().write(content);
        }
    }
}
