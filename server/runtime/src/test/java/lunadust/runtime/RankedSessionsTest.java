package lunadust.runtime;

import lunadust.content.ContentJson;
import lunadust.wire.WireContract;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class RankedSessionsTest {
    private static final Map<String, String> VERSIONS = Map.of("contract", "v2", "rules", "p3", "content", "p3");

    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        var wire = new WireContract(root.resolve("contracts/wire/schema.json"));
        var traces = new ArrayList<String>();
        var module = new RankedSessions(RankedEncounterContent.load(root), wire, () -> 11,
                trace -> traces.add(ContentJson.write(trace)));
        var initial = start("sealed_watch", "knight_heavy", "rogue", "dustreader");
        var opening = module.reply(command("sealed", 0, "start", initial));
        var view = view(opening, wire);
        require(((Map<?, ?>) view.get("retreat")).equals(Map.of("available", false)), "sealed retreat");
        var fighters = (List<?>) view.get("combatants");
        require(hasWidth(fighters, "party", 4) && hasWidth(fighters, "enemy", 4), "four ranks per side");
        var retry = module.reply(command("sealed", 0, "start", initial));
        require(retry.equals(opening), "idempotent start");
        expectError(module.reply(command("sealed", 0, "start", start("watch_post", "dustreader"))),
                "idempotency_conflict");
        expectError(module.reply(command("sealed", 1, "retreat", Map.of("type", "retreat"))), "invalid_command");
        expectError(module.reply(command("sealed", 0, "stale", Map.of("type", "pass_turn"))), "stale_revision");
        expectError(module.reply(command("bad-width", 0, "start",
                start("watch_post", "knight_heavy", "knight_heavy", "rogue"))), "invalid_command");

        for (String session : List.of("repeat-a", "repeat-b")) {
            var response = module.reply(command(session, 0, "start", start("watch_post", "dustreader")));
            view(response, wire);
            var preview = module.reply(Map.of("type", "query_request", "request_id", "preview", "session_id", session,
                    "versions", VERSIONS, "query", Map.of("type", "preview", "skill_id", "dust_pale_bolt",
                            "target_id", "foe_watchman")));
            require(wire.validResponse(preview) && "preview_result".equals(preview.get("type"))
                    && ((Number) preview.get("revision")).longValue() == 1, "solo caster preview");
            for (int revision = 1; "combat".equals(view(response, wire).get("type")) && revision < 40; revision++) {
                response = module.reply(command(session, revision, "turn-" + revision, Map.of("type", "use_skill",
                        "skill_id", "dust_pale_bolt", "target_id", "foe_watchman")));
            }
            require("victory".equals(view(response, wire).get("outcome")), "solo caster victory");
        }
        require(traces.size() == 2 && traces.getFirst().equals(traces.getLast()), "deterministic production trace");
        System.out.println("PASS ranked authority formation, versioned DTOs, request retries, preview and deterministic combat");
    }

    private static Map<String, Object> start(String encounter, String... roles) {
        return Map.of("type", "start_run", "scenario_id", encounter, "party_roles", List.of(roles));
    }

    private static Map<String, Object> command(String session, long revision, String key, Map<String, Object> action) {
        return Map.of("type", "command_request", "request_id", key, "session_id", session, "versions", VERSIONS,
                "expected_revision", revision, "idempotency_key", key, "command", action);
    }

    private static Map<?, ?> view(Map<String, Object> response, WireContract wire) {
        require(wire.validResponse(response) && response.get("view") instanceof Map<?, ?>,
                "invalid ranked response: " + response);
        return (Map<?, ?>) response.get("view");
    }

    private static boolean hasWidth(List<?> fighters, String side, int expected) {
        return fighters.stream().map(value -> (Map<?, ?>) value).filter(unit -> side.equals(unit.get("side")))
                .mapToInt(unit -> ((Number) unit.get("rank_size")).intValue()).sum() == expected;
    }

    private static void expectError(Map<String, Object> response, String code) {
        require(response.get("error") instanceof Map<?, ?> problem && code.equals(problem.get("code")),
                "expected " + code + ", got " + response);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
