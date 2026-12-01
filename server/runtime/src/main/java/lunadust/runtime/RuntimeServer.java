package lunadust.runtime;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import lunadust.content.ContentCatalog;
import lunadust.content.ContentJson;
import lunadust.wire.WireContract;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.SecureRandom;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.function.Function;
import java.util.function.IntSupplier;

/** Private Java authority host for a single local game process. */
public final class RuntimeServer {
    private RuntimeServer() {}

    public static void main(String[] args) throws IOException, InterruptedException {
        if (args.length == 3 && args[0].equals("--replay")) {
            RuntimeReplay.verify(Path.of(args[1]), Path.of(args[2]));
            return;
        }
        if (args.length == 3 && args[0].equals("--ranked-replay")) {
            RankedSessions.replay(Path.of(args[1]), Path.of(args[2]));
            return;
        }
        if (args.length == 3 && args[0].equals("--expedition-replay")) {
            ExpeditionSessions.replay(Path.of(args[1]), Path.of(args[2]));
            return;
        }
        if ((args.length == 4 || args.length == 5) && args[0].equals("--simulate")) {
            ExpeditionSimulator.main(java.util.Arrays.copyOfRange(args, 1, args.length));
            return;
        }
        if (args.length == 5 && args[0].equals("--campaign")) {
            ExpeditionSimulator.campaign(Path.of(args[1]), Integer.parseInt(args[2]), Integer.parseInt(args[3]),
                    Integer.parseInt(args[4]));
            return;
        }
        if (args.length != 3 || !args[2].matches("[a-f0-9]{32}")) {
            throw new IllegalArgumentException("Usage: RuntimeServer <package> <ready-file> <session-token>");
        }
        Path root = Path.of(args[0]);
        Path ready = Path.of(args[1]);
        String token = args[2];
        var catalogue = ContentCatalog.load(root.resolve("content/slice.json"));
        var wire = new WireContract(root.resolve("contracts/v1/schema.json"));
        Path modifier = root.resolve("content/modifier.json");
        WorldModifier.load(modifier);
        IntSupplier seeds = new SecureRandom()::nextInt;
        if (System.getenv("LUNADUST_TEST_SEED") != null) {
            int seed = Integer.parseInt(System.getenv("LUNADUST_TEST_SEED"));
            seeds = () -> seed;
        }
        var authority = new SessionAuthority(catalogue, wire, () -> WorldModifier.load(modifier),
                seeds, RuntimeServer::writeTrace);

        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 8);
        String healthPath = "/" + token + "/health";
        server.createContext(healthPath, exchange -> health(exchange, healthPath, catalogue.hash));
        String commandPath = "/" + token + "/command";
        server.createContext(commandPath, exchange -> command(exchange, commandPath, wire, authority::reply));
        if (Files.isRegularFile(root.resolve("content/p3/ranked_encounters.json"))) {
            var rankedWire = new WireContract(root.resolve("contracts/v2/schema.json"));
            var rankedContent = RankedEncounterContent.load(root);
            var ranked = new RankedSessions(rankedContent, rankedWire, seeds, RuntimeServer::writeTrace);
            String rankedPath = "/" + token + "/ranked";
            server.createContext(rankedPath, exchange -> command(exchange, rankedPath, rankedWire, ranked::reply));
            registerPresentation(server, rankedPath, ranked::presentation);
            if (Files.isRegularFile(root.resolve("content/p3/expedition.json"))) {
                var canto = CantoExpeditions.load(root);
                IntSupplier expeditionSeeds = canto != null && canto.version() >= 4 && System.getenv("LUNADUST_TEST_SEED") == null
                        ? CantoDungeon.localSeeds(ready.resolveSibling("canto-dungeon-v4-seeds")) : seeds;
                var expeditions = new ExpeditionSessions(ExpeditionContent.load(root, rankedContent), ranked, rankedWire,
                        () -> WorldModifier.load(modifier), expeditionSeeds, RuntimeServer::writeTrace,
                        new LocalSettlement(System.getenv("LUNADUST_TEST_TRACE") == null
                                ? ready.resolveSibling("settlements-v1.json") : null), canto);
                if (canto != null && canto.version() >= OssuaryDungeon.VERSION && System.getenv("LUNADUST_TEST_SEED") == null) {
                    expeditions.useOssuarySeeds(tier -> CantoDungeon.localSeeds(ready.resolveSibling("ossuary-" + tier + "-seeds")).getAsInt());
                }
                if (canto != null && canto.version() >= DungeonRotation.VERSION && System.getenv("LUNADUST_TEST_SEED") == null) {
                    expeditions.useLayoutHistory(scenario -> CantoDungeon.reserveOrdinal(
                            ready.resolveSibling("layout-v9-" + scenario.replace(':', '_'))), ready.getParent().toString());
                }
                String expeditionPath = "/" + token + "/expedition";
                server.createContext(expeditionPath,
                        exchange -> command(exchange, expeditionPath, rankedWire, expeditions::reply));
                registerPresentation(server, expeditionPath, expeditions::presentation);
            }
        }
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

    private static void command(HttpExchange exchange, String path, WireContract wire,
                                Function<Object, Map<String, Object>> reply) throws IOException {
        try (exchange) {
            if (!exchange.getRequestMethod().equals("POST") || !exchange.getRequestURI().getPath().equals(path)) {
                exchange.sendResponseHeaders(404, -1);
                return;
            }
            Map<String, Object> response;
            byte[] input = exchange.getRequestBody().readNBytes(65537);
            try {
                Object message = input.length <= 65536
                        ? ContentJson.read(StandardCharsets.UTF_8.newDecoder()
                                .decode(java.nio.ByteBuffer.wrap(input)).toString()) : null;
                response = reply.apply(message);
            } catch (IllegalArgumentException | java.nio.charset.CharacterCodingException malformed) {
                response = SessionAuthority.error("invalid", "invalid_message", false);
            }
            if (!wire.validResponse(response)) {
                exchange.sendResponseHeaders(500, -1);
                return;
            }
            byte[] body = ContentJson.write(response).getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
        }
    }

    private interface Presentation {
        Map<String, Object> read(String session, long revision, String skill, String target);
    }

    private static void registerPresentation(HttpServer server, String parent, Presentation projector) {
        String path = parent + "/presentation/v1";
        server.createContext(path, exchange -> {
            try (exchange) {
                if (!exchange.getRequestMethod().equals("POST") || !exchange.getRequestURI().getPath().equals(path)) {
                    exchange.sendResponseHeaders(404, -1);
                    return;
                }
                var input = exchange.getRequestBody().readNBytes(4097);
                Map<String, Object> response = Map.of();
                try {
                    if (input.length <= 4096 && ContentJson.read(new String(input, StandardCharsets.UTF_8)) instanceof Map<?, ?> request
                            && request.get("expedition") instanceof String session && request.get("revision") instanceof Long revision
                            && request.get("skill") instanceof String skill && request.get("target") instanceof String target) {
                        response = projector.read(session, revision, skill, target);
                    }
                } catch (IllegalArgumentException malformed) {
                    exchange.sendResponseHeaders(400, -1);
                    return;
                }
                var body = ContentJson.write(response).getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
                exchange.sendResponseHeaders(response.isEmpty() ? 404 : 200, body.length);
                exchange.getResponseBody().write(body);
            }
        });
    }

    private static void writeTrace(Map<String, Object> trace) {
        String output = System.getenv("LUNADUST_TEST_TRACE");
        if (output != null) {
            try {
                // A .jsonl target keeps every expedition of a consecutive loop, one trace per line.
                var options = output.endsWith(".jsonl") ? new java.nio.file.OpenOption[] {
                        java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND}
                        : new java.nio.file.OpenOption[0];
                Files.writeString(Path.of(output), ContentJson.write(trace) + "\n", options);
            } catch (IOException invalidOutput) {
                System.err.println("Could not write the requested replay trace");
            }
        }
    }
}
