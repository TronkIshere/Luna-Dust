package lunadust.server.coop;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import lunadust.content.ContentJson;
import lunadust.runtime.HostedCoopExpedition;
import lunadust.server.persistence.Idempotency;
import lunadust.server.persistence.StoredResponse;
import lunadust.server.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/bounties/v1")
final class BountyController {
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_.:/-]{0,127}");
    private final CoopService expeditions;
    private final BountyHunts hunts;
    private final Idempotency idempotency;

    BountyController(CoopService expeditions, BountyHunts hunts, Idempotency idempotency) {
        this.expeditions = expeditions;
        this.hunts = hunts;
        this.idempotency = idempotency;
    }

    @GetMapping("/board")
    Map<String, Object> board(@AuthenticationPrincipal Jwt token) { return hunts.board(account(token)); }

    @PostMapping("/area")
    Map<String, Object> optIn(@AuthenticationPrincipal Jwt token, @RequestBody String body) {
        var fields = fields(body, Set.of("roster"));
        if (!(fields.get("roster") instanceof List<?> ids) || ids.size() != 2
                || ids.stream().anyMatch(id -> !(id instanceof String text) || !ID.matcher(text).matches())) throw bad();
        return hunts.optIn(account(token), ids.stream().map(String.class::cast).toList());
    }

    @DeleteMapping("/area")
    Map<String, Object> optOut(@AuthenticationPrincipal Jwt token) { return hunts.optOut(account(token)); }

    @PostMapping("/expeditions/{id}/assistance")
    ResponseEntity<String> assistance(@AuthenticationPrincipal Jwt token, @PathVariable long id, @RequestBody String body,
                                       @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        long account = account(token);
        var fields = fields(body, Set.of("kind"), Set.of("kind", "confirmation"));
        if (!(fields.get("kind") instanceof String kind) || !Set.of("request", "withdraw", "agree").contains(kind)) throw bad();
        String confirmation = null;
        if (kind.equals("agree")) {
            if (!(fields.get("confirmation") instanceof String value) || !ID.matcher(value).matches()) throw bad();
            confirmation = value;
        } else if (fields.containsKey("confirmation")) throw bad();
        String tokenValue = confirmation;
        return once(account, "assistance", id, key, body, () -> expeditions.assistance(id, account, kind, tokenValue));
    }

    @PostMapping("/contracts/{id}/claim")
    ResponseEntity<String> claim(@AuthenticationPrincipal Jwt token, @PathVariable long id,
                                  @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        long account = account(token);
        return once(account, "claim", id, key, "", () -> hunts.claim(account, id));
    }

    @GetMapping("/hunts/{id}")
    Map<String, Object> hunt(@AuthenticationPrincipal Jwt token, @PathVariable long id) { return hunts.current(account(token), id); }

    @PostMapping("/hunts/{id}/decide")
    ResponseEntity<String> decide(@AuthenticationPrincipal Jwt token, @PathVariable long id, @RequestBody String body,
                                   @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        long account = account(token);
        var fields = fields(body, Set.of("revision", "action"));
        if (!(fields.get("revision") instanceof Long revision) || revision < 0 || !(fields.get("action") instanceof Map<?, ?>)) throw bad();
        return once(account, "decide", id, key, body, () -> hunts.decide(account, id, revision, fields.get("action")));
    }

    private ResponseEntity<String> once(long actor, String scope, long id, String key, String body, Supplier<Map<String, Object>> action) {
        try {
            var response = idempotency.execute(actor, "bounty.v1." + scope, key, hash(id + ":" + body),
                    () -> new StoredResponse(200, ContentJson.write(action.get())));
            return ResponseEntity.status(response.status()).contentType(MediaType.APPLICATION_JSON).body(response.body());
        } catch (HostedCoopExpedition.Refused invalid) {
            throw new ApiException(HttpStatus.CONFLICT, invalid.getMessage(), "This hunt action is unavailable.");
        } catch (IllegalArgumentException invalid) {
            throw bad();
        }
    }

    @SafeVarargs
    private static Map<?, ?> fields(String body, Set<String>... allowed) {
        try {
            if (ContentJson.read(body) instanceof Map<?, ?> map) {
                for (var keys : allowed) if (map.keySet().equals(keys)) return map;
            }
        } catch (IllegalArgumentException ignored) { }
        throw bad();
    }

    private static String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private static long account(Jwt token) { return Long.parseLong(token.getSubject()); }
    private static ApiException bad() { return new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "Invalid bounty request."); }
}
