package lunadust.server.forge;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import lunadust.server.chain.MarketDustChain;
import lunadust.content.ContentJson;
import lunadust.server.persistence.StoredResponse;
import lunadust.server.web.ApiException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
@ConditionalOnProperty(name = "luna.market.bridge-enabled", havingValue = "true")
class MarketDustBridgeController {
    private static final String ROOT = "/sanctuary/market/v1/bridge";
    private final MarketDustBridge bridge;

    MarketDustBridgeController(MarketDustBridge bridge) { this.bridge = bridge; }

    @GetMapping(path = "/wallet/market.html", produces = MediaType.TEXT_HTML_VALUE)
    String page() throws IOException {
        return new ClassPathResource("wallet/market.html").getContentAsString(StandardCharsets.UTF_8);
    }

    @GetMapping(path = "/wallet/market.js", produces = "text/javascript")
    String script() throws IOException {
        return new ClassPathResource("wallet/market.js").getContentAsString(StandardCharsets.UTF_8);
    }

    @GetMapping(ROOT)
    Map<String, Object> history(@AuthenticationPrincipal Jwt token) {
        return bridge.history(Long.parseLong(token.getSubject()));
    }

    @PostMapping(ROOT + "/deposits")
    ResponseEntity<String> quote(@AuthenticationPrincipal Jwt token, @RequestBody String request,
                                 @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        return response(bridge.quote(Long.parseLong(token.getSubject()), amount(request), key));
    }

    @PostMapping(ROOT + "/deposits/{id}/confirm")
    ResponseEntity<String> confirm(@AuthenticationPrincipal Jwt token, @PathVariable UUID id, @RequestBody String request,
                                   @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        if (!(body(request).get("signature") instanceof String sig) || !sig.matches("[1-9A-HJ-NP-Za-km-z]{64,90}")) throw invalid();
        return response(bridge.confirm(Long.parseLong(token.getSubject()), id, sig, key));
    }

    @GetMapping(ROOT + "/deposits/{id}/transaction")
    MarketDustChain.DepositTransaction transaction(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
        return bridge.prepareDeposit(Long.parseLong(token.getSubject()), id);
    }

    @PostMapping(ROOT + "/deposits/{id}/transaction")
    ResponseEntity<Map<String, Object>> send(@AuthenticationPrincipal Jwt token, @PathVariable UUID id, @RequestBody String request) {
        Map<?, ?> fields = body(request);
        if (!(fields.get("blockhash") instanceof String hash) || !hash.matches("[1-9A-HJ-NP-Za-km-z]{32,44}")
                || !(fields.get("transaction") instanceof String wire) || !wire.matches("[A-Za-z0-9+/]{88,1644}={0,2}")) {
            throw invalid();
        }
        return ResponseEntity.accepted().body(bridge.submitDeposit(Long.parseLong(token.getSubject()), id, hash, wire));
    }

    @PostMapping(ROOT + "/withdrawals")
    ResponseEntity<String> withdraw(@AuthenticationPrincipal Jwt token, @RequestBody String request,
                                    @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        return response(bridge.withdraw(Long.parseLong(token.getSubject()), amount(request), key));
    }

    @GetMapping("/admin/market/v1/bridge/reserve")
    Map<String, Object> reserve() {
        return bridge.reserveReport();
    }

    private static ResponseEntity<String> response(StoredResponse reply) {
        return ResponseEntity.status(reply.status()).contentType(MediaType.APPLICATION_JSON).body(reply.body());
    }

    private static Map<?, ?> body(String raw) {
        try {
            if (ContentJson.read(raw) instanceof Map<?, ?> request) return request;
        } catch (IllegalArgumentException ignored) {
            // Non-object and malformed payloads share the request error.
        }
        throw invalid();
    }

    private static long amount(String raw) {
        if (!(body(raw).get("amount_minor") instanceof Long amount) || amount < 10_000 || amount > 100_000_000
                || amount % 10_000 != 0) throw invalid();
        return amount;
    }

    private static ApiException invalid() {
        return new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "Provide a valid transfer, proof or amount.");
    }
}
