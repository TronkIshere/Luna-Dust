import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.HexFormat;

class WalletVerifier {
    private static final Clock CLOCK = Clock.systemUTC();
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Base64.Decoder DECODE = Base64.getDecoder();
    private static final Base64.Encoder ENCODE = Base64.getEncoder();
    private record Challenge(PublicKey wallet, byte[] message, Instant expires, boolean consumed) {}

    public static void main(String[] args) throws Exception {
        var ledger = new HashMap<String, Challenge>();
        var page = Files.readString(Path.of(args[0]));
        var server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            try (exchange) {
                var route = exchange.getRequestURI().getPath();
                if (route.equals("/")) {
                    respond(exchange, 200, "text/html", page);
                    return;
                }
                if (!exchange.getRequestMethod().equals("POST")) {
                    respond(exchange, 405, "text/plain", "method");
                    return;
                }
                try {
                    String[] fields = new String(exchange.getRequestBody().readNBytes(4096),
                            StandardCharsets.US_ASCII).split("\\n", -1);
                    if (route.equals("/nonce") && fields.length == 2) {
                        byte[] walletBytes = DECODE.decode(fields[0]);
                        PublicKey wallet = KeyFactory.getInstance("Ed25519")
                                .generatePublic(new X509EncodedKeySpec(walletBytes));
                        byte[] nonce = new byte[32];
                        RANDOM.nextBytes(nonce);
                        String id = HexFormat.of().formatHex(nonce);
                        String text = "Luna Dust E-13 wallet link\nprofile=local-test\nwallet="
                                + fields[0] + "\nnonce=" + id;
                        byte[] message = text.getBytes(StandardCharsets.US_ASCII);
                        // An already expired challenge injects elapsed TTL without a sleep.
                        Instant expires = CLOCK.instant().plusSeconds(fields[1].equals("expired") ? -1 : 60);
                        synchronized (ledger) {
                            ledger.put(id, new Challenge(wallet, message, expires, false));
                        }
                        respond(exchange, 200, "text/plain", id + "\n" + ENCODE.encodeToString(message));
                    } else if (route.equals("/verify") && fields.length == 3) {
                        String result;
                        synchronized (ledger) {
                            String id = fields[0];
                            var challenge = ledger.get(id);
                            result = verify(challenge, DECODE.decode(fields[1]), DECODE.decode(fields[2]));
                            if (result.equals("accepted")) {
                                ledger.put(id, new Challenge(challenge.wallet(), challenge.message(),
                                        challenge.expires(), true));
                            }
                        }
                        respond(exchange, result.equals("accepted") ? 200 : 400, "text/plain", result);
                    } else {
                        respond(exchange, 404, "text/plain", "unknown");
                    }
                } catch (IllegalArgumentException | GeneralSecurityException invalid) {
                    respond(exchange, 400, "text/plain", "invalid_encoding");
                }
            }
        });
        server.start();
        System.out.println(server.getAddress().getPort());
        System.out.flush();
    }

    private static String verify(Challenge challenge, byte[] received, byte[] bytes)
            throws GeneralSecurityException {
        if (challenge == null) return "unknown_nonce";
        if (challenge.consumed()) return "replayed";
        if (!CLOCK.instant().isBefore(challenge.expires())) return "expired";
        if (bytes.length != 64) return "bad_length";
        if (!MessageDigest.isEqual(challenge.message(), received)) return "altered";
        var signature = Signature.getInstance("Ed25519");
        signature.initVerify(challenge.wallet());
        signature.update(received);
        return signature.verify(bytes) ? "accepted" : "wrong_key";
    }

    private static void respond(HttpExchange exchange, int status, String type, String value) throws IOException {
        byte[] data = value.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", type + "; charset=utf-8");
        exchange.sendResponseHeaders(status, data.length);
        exchange.getResponseBody().write(data);
    }
}
