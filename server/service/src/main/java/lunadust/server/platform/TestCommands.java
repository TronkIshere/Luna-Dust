package lunadust.server.platform;

import java.util.Map;
import lunadust.server.persistence.SequencedCommands;
import lunadust.server.persistence.StoredResponse;
import lunadust.server.web.ApiException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * Generic sequenced commands for client transport tests (#92) until the expedition endpoints exist (#90).
 * Off unless {@code luna.test-endpoints=true}; only local staging and tests turn it on. No gameplay.
 * {@code X-Test-Drop-Response} commits, then holds the reply for 3 s so a client times out (E-11 "response lost").
 */
@RestController
@ConditionalOnProperty(name = "luna.test-endpoints", havingValue = "true")
class TestCommands {

    record Command(Long seq, Map<String, Object> command) {}

    private final SequencedCommands commands;
    private final JdbcClient jdbc;

    TestCommands(SequencedCommands commands, JdbcClient jdbc) {
        this.commands = commands;
        this.jdbc = jdbc;
    }

    @PostMapping("/test/commands")
    ResponseEntity<String> apply(@AuthenticationPrincipal Jwt token, @RequestBody Command body,
                                 @RequestHeader(value = "X-Test-Drop-Response", required = false) String drop) throws InterruptedException {
        if (body.seq() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "seq is required.");
        }
        long seq = body.seq();
        boolean[] applied = {false};
        StoredResponse response = commands.apply("test", token.getSubject(), seq, "{}", () -> {
            applied[0] = true;
            return new StoredResponse(200, "{\"seq\":\"" + seq + "\"}");
        });
        if (drop != null && applied[0]) {  // only the first delivery is lost; the retry gets the stored reply
            Thread.sleep(3_000);
        }
        return ResponseEntity.status(response.status()).contentType(MediaType.APPLICATION_JSON).body(response.body());
    }

    @GetMapping("/test/commands/state")
    Map<String, String> state(@AuthenticationPrincipal Jwt token) {
        long last = jdbc.sql("SELECT coalesce(max(last_seq), 0) FROM sequenced_resources WHERE resource_type = 'test' AND resource_id = ?")
                .param(token.getSubject()).query(Long.class).single();
        return Map.of("last_seq", Long.toString(last));
    }
}
