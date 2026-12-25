package lunadust.server.sanctuary;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import lunadust.content.ContentJson;
import lunadust.server.persistence.Idempotency;
import lunadust.server.persistence.StoredResponse;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/sanctuary/quest-board/v1")
final class QuestBoardController {
    private final QuestBoard board;
    private final Idempotency idempotency;
    private final QuestEnrollment enrollment;
    private final QuestDeparture departure;

    QuestBoardController(QuestBoard board, Idempotency idempotency, QuestEnrollment enrollment, QuestDeparture departure) {
        this.board = board;
        this.idempotency = idempotency;
        this.enrollment = enrollment;
        this.departure = departure;
    }

    @GetMapping
    Map<String, Object> page(@AuthenticationPrincipal Jwt token, @RequestParam(defaultValue = "all") String kind,
                             @RequestParam(defaultValue = "en") String locale, @RequestParam(required = false) String cursor) {
        return board.page(account(token), kind, locale, cursor);
    }

    @GetMapping("/contracts")
    Map<String,Object> history(@AuthenticationPrincipal Jwt token) {
        return board.contracts.history(account(token));
    }

    @PostMapping("/rescue")
    ResponseEntity<String> rescue(@AuthenticationPrincipal Jwt token,@RequestBody(required=false) String body,
            @RequestHeader(value="Idempotency-Key",required=false) String key) {
        if(body!=null && !payload(body).isEmpty())throw QuestBoard.bad("Only the guild specifies reward and objective.");
        long actor=account(token);
        return once(actor,key,"rescue",201,()->board.contracts.request(actor));
    }

    @GetMapping("/posts/{id}")
    Map<String, Object> post(@AuthenticationPrincipal Jwt token, @PathVariable UUID id,
                             @RequestParam(defaultValue = "en") String locale) {
        return board.detail(account(token), id, locale);
    }

    @GetMapping("/posts/{id}/preparation")
    Map<String, Object> preparation(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
        return departure.prepare(account(token), id);
    }

    @PostMapping("/posts")
    ResponseEntity<String> publish(@AuthenticationPrincipal Jwt token, @RequestBody String body,
                                   @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        long actor = account(token);
        return once(actor, key, "publish:" + body, 201, () -> board.publish(actor, payload(body)));
    }

    @PostMapping("/posts/{id}/{action}")
    ResponseEntity<String> manage(@AuthenticationPrincipal Jwt token, @PathVariable UUID id, @PathVariable String action,
                                  @RequestBody(required = false) String body,
                                  @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        long actor = account(token);
        return once(actor, key, action + ":" + id + ":" + body, 200,
                () -> board.manage(actor, id, action, body == null ? Map.of() : payload(body)));
    }

    @PostMapping("/parties")
    ResponseEntity<String> form(@AuthenticationPrincipal Jwt token,
                                @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        long actor = account(token);
        return once(actor, key, "form-party", 201, () -> enrollment.form(actor));
    }

    @GetMapping("/registrations")
    Map<String, Object> registrations(@AuthenticationPrincipal Jwt token) {
        return enrollment.myEvents(account(token));
    }

    @GetMapping("/posts/{id}/registration")
    Map<String, Object> registration(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
        return enrollment.event(account(token), id, null);
    }

    @PostMapping("/posts/{id}/registration/{action}")
    ResponseEntity<String> register(@AuthenticationPrincipal Jwt token, @PathVariable UUID id, @PathVariable String action,
                                    @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        long actor = account(token);
        return once(actor, key, "event:" + id + ":" + action, 200, () -> enrollment.event(actor, id, action));
    }

    @GetMapping("/posts/{id}/applications")
    Map<String, Object> applicants(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
        return enrollment.applicants(account(token), id);
    }

    @GetMapping("/applications")
    Map<String, Object> own(@AuthenticationPrincipal Jwt token) {
        return enrollment.own(account(token));
    }

    @PostMapping("/posts/{id}/applications")
    ResponseEntity<String> apply(@AuthenticationPrincipal Jwt token, @PathVariable UUID id,
                                 @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        long actor = account(token);
        return once(actor, key, "apply:" + id, 201, () -> enrollment.apply(actor, id));
    }

    @PostMapping("/applications/{id}/{action}")
    ResponseEntity<String> decide(@AuthenticationPrincipal Jwt token, @PathVariable long id, @PathVariable String action,
                                   @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        long actor = account(token);
        return once(actor, key, "application:" + id + ":" + action, 200, () -> enrollment.decide(actor, id, action));
    }

    private ResponseEntity<String> once(long actor, String key, String request, int status, Supplier<Map<String, Object>> work) {
        var response = idempotency.execute(actor, "quest-board.v1", key, hash(request),
                () -> new StoredResponse(status, ContentJson.write(work.get())));
        return ResponseEntity.status(response.status()).contentType(MediaType.APPLICATION_JSON).body(response.body());
    }

    static String hash(String data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    static Map<?, ?> payload(String body) {
        if (body.length() <= 8192) {
            try {
                if (ContentJson.read(body) instanceof Map<?, ?> fields) return fields;
            } catch (IllegalArgumentException ignored) {
                // Malformed content uses the board's normal error response.
            }
        }
        throw QuestBoard.bad("Invalid Quest Board request.");
    }

    private static long account(Jwt token) { return Long.parseLong(token.getSubject()); }
}
