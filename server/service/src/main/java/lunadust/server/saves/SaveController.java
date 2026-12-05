package lunadust.server.saves;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import lunadust.content.ContentJson;
import lunadust.server.identity.PlayerProfiles;
import lunadust.server.persistence.Idempotency;
import lunadust.server.persistence.StoredResponse;
import lunadust.server.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * The browser's single-player save, kept per account (#503, D-71). The service stores the two slots as the client
 * wrote them (the rules run in the browser); a write names the revision it was based on, so a save changed on another
 * device is refused with 409 {@code save_conflict} instead of being overwritten.
 */
@RestController
final class SaveController {
    private static final String PATH = "/saves/v1";
    /** shortcut: one slot holds at most 4 MiB of text, ample for a save plus one run journal; raise if runs grow. */
    static final int MAX_SLOT_CHARS = 4 * 1024 * 1024;

    record Write(Long revision, String current, String previous) {}

    private final JdbcClient jdbc;
    private final PlayerProfiles profiles;
    private final Idempotency idempotency;

    SaveController(JdbcClient jdbc, PlayerProfiles profiles, Idempotency idempotency) {
        this.jdbc = jdbc;
        this.profiles = profiles;
        this.idempotency = idempotency;
    }

    @GetMapping(PATH)
    Map<String, Object> read(@AuthenticationPrincipal Jwt token) {
        long account = account(token);
        profiles.require(account);
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("revision", 0L);
        view.put("current", null);
        view.put("previous", null);
        jdbc.sql("SELECT revision, current_save, previous_save FROM player_saves WHERE account_id = ?").param(account)
                .query(rs -> {
                    view.put("revision", rs.getLong(1));
                    view.put("current", rs.getString(2));
                    view.put("previous", rs.getString(3));
                });
        return view;
    }

    @PutMapping(path = PATH, produces = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<String> write(@AuthenticationPrincipal Jwt token, @RequestBody Write body,
                                 @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        long account = account(token);
        profiles.require(account);
        if (body.revision() == null || body.revision() < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "A save write names the revision it replaces.");
        }
        if (length(body.current()) > MAX_SLOT_CHARS || length(body.previous()) > MAX_SLOT_CHARS) {
            throw new ApiException(HttpStatus.CONTENT_TOO_LARGE, "save_too_large", "The save is too large to store.");
        }
        String hash = sha256(body.revision() + "\n" + body.current() + "\n" + body.previous());
        StoredResponse response = idempotency.execute(account, "saves.write", key, hash, () -> {
            long next = body.revision() + 1;
            int written = body.revision() == 0
                    ? jdbc.sql("""
                            INSERT INTO player_saves (account_id, revision, current_save, previous_save) VALUES (?, 1, ?, ?)
                            ON CONFLICT (account_id) DO NOTHING""")
                            .params(account, body.current(), body.previous()).update()
                    : jdbc.sql("""
                            UPDATE player_saves SET revision = ?, current_save = ?, previous_save = ?, updated_at = now()
                            WHERE account_id = ? AND revision = ?""")
                            .params(next, body.current(), body.previous(), account, body.revision()).update();
            if (written != 1) {
                throw new ApiException(HttpStatus.CONFLICT, "save_conflict",
                        "The save changed since it was read (another tab or device).");
            }
            return new StoredResponse(200, ContentJson.write(Map.of("revision", next)));
        });
        return ResponseEntity.status(response.status()).contentType(MediaType.APPLICATION_JSON).body(response.body());
    }

    private static int length(String text) {
        return text == null ? 0 : text.length();
    }

    private static long account(Jwt token) {
        return Long.parseLong(token.getSubject());
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
