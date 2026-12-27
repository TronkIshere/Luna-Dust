package lunadust.server.worldstate;

import java.util.Map;
import lunadust.content.ContentJson;
import lunadust.server.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** World Director admin API (#111): ROLE_ADMIN only (SecurityConfig), each request also audited by AdminAudit. */
@RestController
class WorldStateController {

    private final WorldState world;

    WorldStateController(WorldState world) {
        this.world = world;
    }

    @GetMapping("/admin/world")
    Map<String, Object> view() {
        return world.view();
    }

    /** {@code {"modifier": <world-modifier-v1> | null}}; null returns the region to the pack's modifier file. */
    @PostMapping("/admin/world/regions/{region}/modifier")
    Map<String, Object> activate(@AuthenticationPrincipal Jwt token, @PathVariable String region, @RequestBody String body) {
        Object parsed;
        try {
            parsed = ContentJson.read(body);
        } catch (RuntimeException e) {
            parsed = null;
        }
        if (!(parsed instanceof Map<?, ?> request) || !request.keySet().equals(java.util.Set.of("modifier"))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "The body must be {modifier}.");
        }
        world.activate(region, request.get("modifier"), Long.parseLong(token.getSubject()));
        return world.view();
    }

    /** {@code {"stopped": true | false}} for one dungeon route, such as canto1:root_mother. */
    @PostMapping("/admin/world/events/{route}")
    Map<String, Object> events(@AuthenticationPrincipal Jwt token, @PathVariable String route, @RequestBody String body) {
        Object parsed;
        try {
            parsed = ContentJson.read(body);
        } catch (RuntimeException e) {
            parsed = null;
        }
        if (!(parsed instanceof Map<?, ?> request) || request.size() != 1 || !(request.get("stopped") instanceof Boolean stopped)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "The body must be {stopped}.");
        }
        world.stopEvents(route, stopped, Long.parseLong(token.getSubject()));
        return world.view();
    }
}
