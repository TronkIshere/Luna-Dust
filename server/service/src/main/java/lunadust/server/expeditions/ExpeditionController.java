package lunadust.server.expeditions;

import java.util.Map;
import lunadust.content.ContentJson;
import lunadust.server.persistence.StoredResponse;
import lunadust.server.sanctuary.QuestDeparture;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Online expedition transport (ADR-03 change note on #90): the v2 command and query envelopes of the local contract,
 * unchanged. {@code POST /expeditions/{id}/commands {seq, command}}: a seq already applied returns its stored reply,
 * a gap returns 409 {@code seq_gap} with {@code last_seq}. {@code GET /expeditions/active} returns {@code last_seq}.
 */
@RestController
class ExpeditionController {

    private final Expeditions expeditions;

    ExpeditionController(Expeditions expeditions) {
        this.expeditions = expeditions;
    }

    @PostMapping(path = "/expeditions/{id}/commands", produces = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<String> command(@AuthenticationPrincipal Jwt token, @PathVariable String id, @RequestBody String body,
                                   @RequestHeader(value = "X-Content-Packs", required = false) String packs) {
        expeditions.requireClient(packs);  // 426 update_required for a client without the active pack version
        Object parsed;
        try {
            parsed = ContentJson.read(body);
        } catch (RuntimeException e) {
            parsed = null;
        }
        if (!(parsed instanceof Map<?, ?> request) || !(request.get("seq") instanceof Number seq)
                || !(request.get("command") instanceof Map<?, ?> command)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "The body must be {seq, command}.");
        }
        var paper = request.containsKey("quest_paper_id") ? QuestDeparture.paperId(request.get("quest_paper_id")) : null;
        StoredResponse response = expeditions.command(account(token), seq.longValue(), id, ContentJson.write(command), paper);
        return ResponseEntity.status(response.status()).contentType(MediaType.APPLICATION_JSON).body(response.body());
    }

    @PostMapping(path = "/expeditions/queries", produces = MediaType.APPLICATION_JSON_VALUE)
    String query(@AuthenticationPrincipal Jwt token, @RequestBody String body) {
        return expeditions.query(account(token), body);
    }

    @GetMapping("/expeditions/{id}/presentation/v1")
    Map<String, Object> presentation(@AuthenticationPrincipal Jwt token, @PathVariable String id,
                                     @RequestParam long revision, @RequestParam(required = false) String skill,
                                     @RequestParam(required = false) String target) {
        return expeditions.presentation(account(token), id, revision, skill, target);
    }

    @GetMapping("/packs/active")
    Map<String, Object> packs() {
        Map<String, Object> active = new java.util.TreeMap<>();
        expeditions.activePacks().forEach((pack, version) -> active.put(pack, Map.of("version", Integer.toString(version))));
        return active;
    }

    @PostMapping("/admin/packs/{pack}/deactivate")
    Map<String, Object> deactivate(@AuthenticationPrincipal Jwt token, @PathVariable String pack) {
        expeditions.deactivate(pack, account(token));
        return packs();
    }

    @PostMapping("/admin/packs/{pack}/activate")
    Map<String, Object> activate(@AuthenticationPrincipal Jwt token, @PathVariable String pack, @RequestBody String body) {
        Object parsed;
        try {
            parsed = ContentJson.read(body);
        } catch (RuntimeException e) {
            parsed = null;
        }
        if (!(parsed instanceof Map<?, ?> request) || !(request.get("version") instanceof Number version)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "The body must be {version}.");
        }
        expeditions.activate(pack, version.intValue(), account(token));
        return packs();
    }

    @GetMapping("/expeditions/active")
    Map<String, String> active(@AuthenticationPrincipal Jwt token) {
        return Map.of("last_seq", Long.toString(expeditions.lastSeq(account(token))));
    }

    private static long account(Jwt token) {
        return Long.parseLong(token.getSubject());
    }
}
