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
import lunadust.server.expeditions.Expeditions;
import lunadust.server.persistence.Idempotency;
import lunadust.server.persistence.StoredResponse;
import lunadust.server.web.ApiException;
import lunadust.server.sanctuary.QuestDeparture;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/coop/v1")
final class CoopController {
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_.:/-]{0,127}");
    private static final Map<String, Set<String>> EXPLORATION = Map.ofEntries(
            Map.entry("move", Set.of("exit_id")), Map.entry("approach", Set.of("member_id")),
            Map.entry("avoid", Set.of("member_id")), Map.entry("interact", Set.of("member_id")),
            Map.entry("recover_gear", Set.of("member_id", "item_id")), Map.entry("loot_corpse", Set.of("item_id")),
            Map.entry("camp", Set.of("member_id", "skill")),
            Map.entry("patch_in_camp", Set.of("gear_id")), Map.entry("use_field_item", Set.of("member_id", "item_id")), Map.entry("discard", Set.of("slot")), Map.entry("mine", Set.of("deposit_id")), Map.entry("use_oil", Set.of()), Map.entry("extract", Set.of()),
            Map.entry("desperate_retreat", Set.of()));

    private final CoopService service;
    private final Idempotency idempotency;
    private final Expeditions expeditions;

    CoopController(CoopService service, Idempotency idempotency, Expeditions expeditions) {
        this.service = service;
        this.idempotency = idempotency;
        this.expeditions = expeditions;
    }

    @GetMapping("/current")
    Map<String, Object> current(@AuthenticationPrincipal Jwt user) { return service.current(account(user)); }

    @GetMapping("/expeditions/{id}/presentation/v1")
    Map<String, Object> presentation(@AuthenticationPrincipal Jwt token, @PathVariable long id,
                                     @RequestParam long revision, @RequestParam(required = false) String skill,
                                     @RequestParam(required = false) String target) {
        return service.presentation(id, account(token), revision, skill, target);
    }

    @GetMapping("/expeditions/{id}")
    Map<String, Object> view(@PathVariable long id, @AuthenticationPrincipal Jwt user) { return service.view(id, account(user)); }

    @PostMapping("/parties/{id}/ready")
    ResponseEntity<String> ready(@PathVariable long id, @AuthenticationPrincipal Jwt user, @RequestBody String raw,
                                 @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        long account = account(user);
        return once(account, "ready", id, key, raw, () -> {
            if (!(ContentJson.read(raw) instanceof Map<?, ?> body) || !Set.of("roster", "supplies").containsAll(body.keySet())
                    || !(body.get("roster") instanceof List<?> choices) || choices.size() != 2) throw bad();
            List<?> supplies = null;
            if (body.containsKey("supplies")) {
                if (!(body.get("supplies") instanceof List<?> rows) || rows.size() > 16) throw bad();
                int slots = 0;
                for (Object value : rows) {
                    var row = fields(value, Set.of("id", "quantity"));
                    if (!lunadust.rules.ForgeSupplies.carryable(text(row.get("id")))) throw bad();
                    long quantity = number(row.get("quantity"), 1);
                    if (quantity > 16 || (slots += (int) quantity) > 16) throw bad();
                }
                supplies = rows;
            }
            return service.ready(account, id, choices.stream().map(CoopController::text).toList(), supplies);
        });
    }

    @PostMapping("/parties/{id}/embark")
    ResponseEntity<String> embark(@PathVariable long id, @AuthenticationPrincipal Jwt user, @RequestBody String raw,
                                  @RequestHeader(value = "X-Content-Packs", required = false) String packs,
                                  @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        long account = account(user);
        return once(account, "embark", id, key, raw, () -> {
            var parsed = ContentJson.read(raw);
            boolean board = parsed instanceof Map<?, ?> map && map.containsKey("quest_paper_id");
            var body = fields(parsed, board ? Set.of("scenario_id", "tier", "quest_paper_id", "party_revision") : Set.of("scenario_id", "tier"));
            String scenario = text(body.get("scenario_id"));
            if (scenario.startsWith("canto1:")) {
                expeditions.requireCantoClient(packs);
            }
            return service.embark(account, id, scenario, text(body.get("tier")),
                    board ? QuestDeparture.paperId(body.get("quest_paper_id")) : null,
                    board ? text(body.get("party_revision")) : null);
        });
    }

    @PostMapping("/expeditions/{id}/explore")
    ResponseEntity<String> explore(@PathVariable long id, @AuthenticationPrincipal Jwt user, @RequestBody String raw,
                                   @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        long account = account(user);
        return once(account, "explore", id, key, raw, () -> {
            var body = fields(ContentJson.read(raw), Set.of("revision", "action"));
            return service.explore(id, account, number(body.get("revision"), 0), exploration(body.get("action")));
        });
    }

    @PostMapping("/expeditions/{id}/decide")
    ResponseEntity<String> decide(@PathVariable long id, @AuthenticationPrincipal Jwt user, @RequestBody String raw,
                                  @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        long account = account(user);
        return once(account, "decide", id, key, raw, () -> {
            var body = fields(ContentJson.read(raw), Set.of("encounter_id", "decision_id", "action"));
            return service.decide(id, account, number(body.get("encounter_id"), 1), number(body.get("decision_id"), 1), body.get("action"));
        });
    }

    private ResponseEntity<String> once(long actor, String operation, long resource, String key, String raw,
                                        Supplier<Map<String, Object>> run) {
        try {
            var response = idempotency.execute(actor, "coop.v1." + operation, key, hash(resource + ":" + raw),
                    () -> new StoredResponse(200, ContentJson.write(run.get())));
            return ResponseEntity.status(response.status()).contentType(MediaType.APPLICATION_JSON).body(response.body());
        } catch (HostedCoopExpedition.Refused refused) {
            throw new ApiException(HttpStatus.CONFLICT, "coop_" + refused.getMessage(), "The co-op request could not advance.");
        } catch (IllegalArgumentException invalid) {
            throw bad();
        }
    }

    private static Map<?, ?> exploration(Object raw) {
        if (!(raw instanceof Map<?, ?> action) || !(action.get("type") instanceof String type) || !EXPLORATION.containsKey(type)) throw bad();
        var required = EXPLORATION.get(type);
        if (!action.keySet().containsAll(required)) throw bad();
        for (var field : action.entrySet()) {
            if (field.getKey().equals("slot") && type.equals("discard")) {
                if (number(field.getValue(), 0) > Integer.MAX_VALUE) throw bad();
            }
            else if (field.getKey().equals("ossuary_shift") && type.equals("move")) number(field.getValue(), 0);
            else if (!field.getKey().equals("type") && (required.contains(field.getKey())
                    || field.getKey().equals("initiative") && type.equals("approach")
                    || field.getKey().equals("supply_id") && type.equals("interact")
                    || field.getKey().equals("bounty_confirmation") && type.equals("extract"))) text(field.getValue());
            else if (!field.getKey().equals("type")) throw bad();
        }
        return action;
    }

    private static Map<?, ?> fields(Object raw, Set<String> keys) {
        if (raw instanceof Map<?, ?> map && map.keySet().equals(keys)) return map;
        throw bad();
    }

    private static long number(Object value, long minimum) {
        if (value instanceof Long number && number >= minimum) return number;
        throw bad();
    }

    private static String text(Object value) {
        if (value instanceof String text && ID.matcher(text).matches()) return text;
        throw bad();
    }

    private static String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private static long account(Jwt user) { return Long.parseLong(user.getSubject()); }
    private static ApiException bad() { return new ApiException(HttpStatus.BAD_REQUEST, "coop_invalid_request", "Invalid co-op request fields."); }
}
