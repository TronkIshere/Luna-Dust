package lunadust.server.social;

import java.util.List;
import java.util.Map;
import java.util.Set;
import lunadust.server.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Friends ({@code /social/v1}) and the story-map presence ({@code /world/v1/presence}), #505. */
@RestController
final class SocialController {
    private static final Set<String> ACTIONS = Set.of("accept", "decline", "cancel", "remove");

    record FriendRequest(String account) {}
    record Here(String zone, Long seq, Integer x, Integer y) {}

    private final Social social;

    SocialController(Social social) {
        this.social = social;
    }

    @GetMapping("/social/v1/players")
    Map<String, Object> search(@AuthenticationPrincipal Jwt token, @RequestParam("q") String query) {
        List<Map<String, Object>> players = social.search(account(token), query);
        return Map.of("players", players);
    }

    @GetMapping("/social/v1/friends")
    Map<String, Object> friends(@AuthenticationPrincipal Jwt token) {
        return social.friends(account(token));
    }

    @PostMapping("/social/v1/friends")
    Map<String, Object> request(@AuthenticationPrincipal Jwt token, @RequestBody FriendRequest body) {
        return social.request(account(token), id(body.account()));
    }

    @PostMapping("/social/v1/friends/{other}/{action}")
    Map<String, Object> respond(@AuthenticationPrincipal Jwt token, @PathVariable String other, @PathVariable String action) {
        if (!ACTIONS.contains(action)) throw new ApiException(HttpStatus.NOT_FOUND, "not_found", "No such action.");
        return social.respond(account(token), id(other), action);
    }

    @PostMapping("/world/v1/presence")
    Map<String, Object> here(@AuthenticationPrincipal Jwt token, @RequestBody Here body) {
        if (body.seq() == null || body.x() == null || body.y() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "A zone, a seq and a position are required.");
        }
        return social.here(account(token), body.zone(), body.seq(), body.x(), body.y());
    }

    @DeleteMapping("/world/v1/presence")
    Map<String, Object> away(@AuthenticationPrincipal Jwt token) {
        social.away(account(token));
        return Map.of("status", "away");
    }

    private static long account(Jwt token) {
        return Long.parseLong(token.getSubject());
    }

    private static long id(String text) {
        try {
            return Long.parseLong(text == null ? "" : text);
        } catch (NumberFormatException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "An account id is required.");
        }
    }
}
