package lunadust.server.forge;

import java.util.Map;
import lunadust.content.ContentJson;
import lunadust.server.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ForgeController {
    private final Forge forge;

    ForgeController(Forge forge) {
        this.forge = forge;
    }

    @GetMapping("/sanctuary/forge")
    Map<String, Object> view(@AuthenticationPrincipal Jwt token) {
        return forge.view(Long.parseLong(token.getSubject()));
    }

    @PostMapping("/sanctuary/forge")
    ResponseEntity<String> craft(@AuthenticationPrincipal Jwt token, @RequestBody String body,
                                  @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        Object parsed;
        try {
            parsed = ContentJson.read(body);
        } catch (IllegalArgumentException invalid) {
            throw badRequest();
        }
        if (!(parsed instanceof Map<?, ?> request) || !(request.get("recipe") instanceof String code)
                || !code.matches("[LKSVTD][0-9]{2}") || !(request.get("batches") instanceof Long batch)
                || batch < 1 || batch > 10) throw badRequest();

        var reply = forge.submit(Long.parseLong(token.getSubject()), code, batch.intValue(), key);
        return ResponseEntity.status(reply.status()).contentType(MediaType.APPLICATION_JSON).body(reply.body());
    }

    private static ApiException badRequest() {
        return new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "Specify a recipe and 1 to 10 batches.");
    }
}
