package lunadust.server.sanctuary;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.function.Supplier;
import lunadust.content.ContentJson;
import lunadust.server.persistence.Idempotency;
import lunadust.server.persistence.StoredResponse;
import lunadust.server.web.ApiException;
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

/**
 * Shared Sanctuary over HTTP/JSON request-response, polled by the client (ADR-09, push deferred). The account is always
 * the token's subject: no request names whose presence it moves. Enter, leave and moves are idempotent by state and seq;
 * invitation and party mutations take an {@code Idempotency-Key}.
 */
@RestController
class SanctuaryController {

    private final Sanctuary sanctuary;
    private final Idempotency idempotency;

    SanctuaryController(Sanctuary sanctuary, Idempotency idempotency) {
        this.sanctuary = sanctuary;
        this.idempotency = idempotency;
    }

    @GetMapping("/sanctuary")
    Map<String, Object> snapshot(@AuthenticationPrincipal Jwt token) {
        return sanctuary.snapshot(account(token));
    }

    @PostMapping("/sanctuary/enter")
    Map<String, Object> enter(@AuthenticationPrincipal Jwt token) {
        return sanctuary.enter(account(token));
    }

    @PostMapping("/sanctuary/leave")
    Map<String, Object> leave(@AuthenticationPrincipal Jwt token) {
        return sanctuary.leave(account(token));
    }

    @PostMapping("/sanctuary/moves")
    Map<String, Object> move(@AuthenticationPrincipal Jwt token, @RequestBody String body) {
        Map<?, ?> request = body(body);
        if (!(request.get("seq") instanceof Number seq) || seq.longValue() < 1 || !(request.get("x") instanceof Number x)
                || !(request.get("y") instanceof Number y) || !Double.isFinite(x.doubleValue()) || !Double.isFinite(y.doubleValue())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "The body must be {seq >= 1, x, y}.");
        }
        int clampedX = (int) Math.clamp(Math.round(x.doubleValue()), -1, Sanctuary.WIDTH + 1);
        int clampedY = (int) Math.clamp(Math.round(y.doubleValue()), -1, Sanctuary.HEIGHT + 1);
        return sanctuary.move(account(token), seq.longValue(), clampedX, clampedY);
    }

    @PostMapping(path = "/sanctuary/invitations", produces = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<String> invite(@AuthenticationPrincipal Jwt token, @RequestBody String body,
                                  @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        Map<?, ?> request = body(body);
        long to;
        try {
            to = Long.parseLong(String.valueOf(request.get("to")));
        } catch (NumberFormatException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "The body must be {to: account ID}.");
        }
        return once(token, "sanctuary.invite", key, "invite " + to, 201, () -> sanctuary.invite(account(token), to));
    }

    @PostMapping(path = "/sanctuary/invitations/{id}/{action}", produces = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<String> respond(@AuthenticationPrincipal Jwt token, @PathVariable long id, @PathVariable String action,
                                   @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        if (!action.equals("accept") && !action.equals("decline") && !action.equals("cancel")) {
            throw new ApiException(HttpStatus.NOT_FOUND, "not_found", "Unknown invitation action.");
        }
        return once(token, "sanctuary.invitation", key, action + " " + id, 200, () -> sanctuary.respond(account(token), id, action));
    }

    @PostMapping(path = "/parties/current/embark", produces = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<String> embark(@AuthenticationPrincipal Jwt token,
                                  @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        return once(token, "party.embark", key, "embark", 200, () -> sanctuary.embark(account(token)));
    }

    @PostMapping(path = "/parties/current/leave", produces = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<String> leaveParty(@AuthenticationPrincipal Jwt token,
                                      @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        return once(token, "party.leave", key, "leave", 200, () -> sanctuary.leaveParty(account(token)));
    }

    private ResponseEntity<String> once(Jwt token, String scope, String key, String request, int status,
                                        Supplier<Map<String, Object>> effect) {
        StoredResponse response = idempotency.execute(account(token), scope, key, sha256(request),
                () -> new StoredResponse(status, ContentJson.write(effect.get())));
        return ResponseEntity.status(response.status()).contentType(MediaType.APPLICATION_JSON).body(response.body());
    }

    private static Map<?, ?> body(String body) {
        try {
            if (ContentJson.read(body) instanceof Map<?, ?> map) {
                return map;
            }
        } catch (RuntimeException ignored) {
            // fall through to the documented error
        }
        throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "Malformed request body.");
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static long account(Jwt token) {
        return Long.parseLong(token.getSubject());
    }
}
