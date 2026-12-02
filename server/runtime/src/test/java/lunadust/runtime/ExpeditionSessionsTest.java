package lunadust.runtime;

import lunadust.wire.WireContract;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

public final class ExpeditionSessionsTest {
    private static final Map<String, Object> START = Map.of("type", "start_run", "scenario_id", "expedition",
            "party_roles", List.of("knight", "rogue", "barber_surgeon", "dustreader"));

    public static void main(String[] args) throws Exception {
        var starter = ForgeWear.starter("canto1:knight_longsword");
        if (!starter.equals(ForgeWear.starter("knight_sword")) || starter.lose(30).broken()
                || starter.lose(4).recovered().durability() != 20
                || starter.lose(18).patch(lunadust.rules.ExpeditionConsequences.GearKind.WEAPON).durability() != 27
                || !ForgeWear.read(starter.snapshot()).equals(starter)) {
            throw new AssertionError("Starter condition, patch or recovery penalty");
        }
        var rare = new ForgeWear("V06", 42, 42, 5, 5, 3, "S05");
        for (int count = 0; count < 3; count++) rare = rare.lose(42).overhaul();
        if (!rare.lose(42).broken() || rare.broken()) throw new AssertionError("A Rare breaks after the last overhaul cycle");
        System.out.println("PASS forged gear condition, patch, recovery and Rare breakage");
        Path root = Path.of(args[0]);
        var wire = new WireContract(root.resolve("contracts/wire/schema.json"));
        var definitions = RankedEncounterContent.load(root);
        var ranked = new RankedSessions(definitions, wire, () -> 11, ignored -> {});
        var pinned = new AtomicReference<>(new WorldModifier("baseline", 1, 4));
        var traces = new ArrayList<Map<String, Object>>();
        var sessions = new ExpeditionSessions(ExpeditionContent.load(root, definitions), ranked,
                wire, pinned::get, () -> 11, traces::add);

        var opened = sessions.reply(command("one", 0, "start", START));
        require(wire.validResponse(opened) && opened.equals(sessions.reply(command("one", 0, "start", START))),
                "A repeated Embark returns the original snapshot");
        var initial = asMap(opened.get("view"));
        var detail = asMap(initial.get("expedition"));
        require("room-0".equals(initial.get("room_id")) && size(detail.get("pack")) == 16
                && "provided".equals(detail.get("chart_mode")) && size(detail.get("map")) > 3
                && !initial.containsKey("seed") && !detail.containsKey("rng_state"),
                "Easy supplies the public chart without a seed or random state");
        var equipment = asMap(asMap(sessions.presentation("one", 1, null, null).get("metadata")).get("equipment"));
        var knight = asMap(equipment.get("knight_1"));
        require(knight.containsKey("weapon") && knight.containsKey("armour") && !knight.containsKey("trinket_1")
                && asMap(knight.get("weapon")).containsKey("template_id"), "Actual occupied slots and their instance templates are projected");
        require(sessions.presentation("one", 0, null, null).isEmpty()
                && sessions.presentation("other", 1, null, null).isEmpty(), "Metadata requires the exact expedition and revision");
        require(opened.equals(sessions.reply(command("one", 0, "start", START))), "Metadata leaves the canonical reply unchanged");
        String member = String.valueOf(asMap(((List<?>) detail.get("party")).getFirst()).get("id"));
        var move = Map.<String, Object>of("type", "move", "exit_id", route(initial));
        pinned.set(new WorldModifier("other", 2, 11));
        var moved = sessions.reply(command("one", 1, "move", move));
        var room = asMap(moved.get("view"));
        require(wire.validResponse(moved) && "room-1".equals(room.get("room_id"))
                && ((Number) room.get("light")).intValue() == ((Number) initial.get("light")).intValue() - 4,
                "The next room uses the Embark-pinned light modifier");
        error(sessions.reply(command("one", 1, "stale", move)), "stale_revision", null);
        error(sessions.reply(command("one", 1, "move", Map.of("type", "use_oil"))), "idempotency_conflict", null);
        require(moved.equals(sessions.reply(command("one", 1, "move", move))), "Retried move is idempotent");
        var interact = Map.<String, Object>of("type", "interact", "member_id", member);
        var rejected = sessions.reply(command("one", 2, "interact", interact));
        error(rejected, "invalid_command", "pack_full");
        require(wire.validResponse(rejected) && asMap(rejected.get("error")).get("retryable").equals(true),
                "A full pack sends a public retryable error");
        var discarded = sessions.reply(command("one", 2, "interact", Map.of("type", "discard", "slot", 15)));
        require(((Number) discarded.get("revision")).intValue() == 3
                && size(asMap(asMap(discarded.get("view")).get("expedition")).get("pack")) == 15,
                "A rejected command consumed neither a revision nor the command key");

        pinned.set(new WorldModifier("baseline", 1, 4));
        for (String id : List.of("retreat-a", "retreat-b")) {
            sessions.reply(command(id, 0, "start", START));
            var retreat = sessions.reply(command(id, 1, "retreat", Map.of("type", "desperate_retreat")));
            var result = asMap(retreat.get("view"));
            require(wire.validResponse(retreat) && "desperate_retreat".equals(result.get("ending"))
                    && "none".equals(result.get("reward")), "Desperate Retreat projects the exact ending");
        }
        require(traces.size() == 2 && traces.getFirst().equals(traces.getLast()),
                "Same seed and commands reproduce the entire ordered trace");
        verifyFracturedCombat(sessions, wire);
        verifyLiveCollapse(sessions, wire);
        verifyOutOfCombatDeathCause(sessions, wire);
        var patrol = Map.<String, Object>of("type", "encounter_resolved", "encounter_id", "canto1:patrol", "outcome", "victory");
        var avoided = Map.<String, Object>of("type", "encounter_avoided", "encounter_id", "canto1:moonwatch_beast");
        var retreat = Map.<String, Object>of("type", "encounter_resolved", "encounter_id", "canto1:moonwatch_beast", "outcome", "retreat");
        var victory = Map.<String, Object>of("type", "encounter_resolved", "encounter_id", "canto1:moonwatch_beast", "outcome", "victory");
        require(!ExpeditionPresentation.defeatedMoonwatch(List.of(patrol, avoided, retreat))
                && ExpeditionPresentation.defeatedMoonwatch(List.of(patrol, victory)),
                "The lore flag requires a canonical Moonwatch victory rather than another fight or room resolution");
        System.out.println("PASS expedition authority projection, pinned light, pack boundary and deterministic retry");
    }

    private static void verifyLiveCollapse(ExpeditionSessions sessions, WireContract wire) {
        String id = "collapse";
        var start = Map.<String, Object>of("type", "start_run", "scenario_id", "expedition",
                "party_roles", List.of("knight"));
        var current = asMap(sessions.reply(command(id, 0, "start", start)).get("view"));
        boolean broke = false;
        for (int revision = 1; revision < 90; revision++) {
            String room = (String) current.get("room_id");
            String next = room.equals("room-0") ? "room-1" : "room-0";
            var response = sessions.reply(command(id, revision, "move-" + revision,
                    Map.of("type", "move", "exit_id", route(current, room, next))));
            require(wire.validResponse(response), "Each stress transition has a valid wire projection");
            var events = ((List<?>) response.get("events")).stream().map(ExpeditionSessionsTest::asMap).toList();
            broke |= events.stream().anyMatch(event -> "stress_break".equals(event.get("type")));
            current = asMap(response.get("view"));
            if (events.stream().noneMatch(event -> "stress_collapse".equals(event.get("type")))) continue;
            require(broke && events.stream().anyMatch(event -> "last_breath".equals(event.get("type")))
                    && "exploration".equals(current.get("type")), "A second threshold causes Last Breath, rather than an instant death");
            var member = asMap(((List<?>) asMap(current.get("expedition")).get("party")).getFirst());
            require(((Number) member.get("hp")).intValue() == 0, "Collapse updates authoritative exploration HP");
            System.out.println("PASS live first Break and second-threshold Collapse with authoritative Last Breath HP");
            return;
        }
        throw new AssertionError("Expected a live Collapse from darkness and hunger");
    }

    // #231: a death outside combat projects its authoritative source, so the G1 log can name the cause.
    private static void verifyOutOfCombatDeathCause(ExpeditionSessions sessions, WireContract wire) {
        String id = "lingering-death";
        var start = Map.<String, Object>of("type", "start_run", "scenario_id", "expedition",
                "party_roles", List.of("knight"));
        var current = asMap(sessions.reply(command(id, 0, "start", start)).get("view"));
        for (int revision = 1; revision < 400 && "exploration".equals(current.get("type")); revision++) {
            String room = (String) current.get("room_id");
            String next = room.equals("room-0") ? "room-1" : "room-0";
            var response = sessions.reply(command(id, revision, "linger-" + revision,
                    Map.of("type", "move", "exit_id", route(current, room, next))));
            require(wire.validResponse(response), "A death outside combat has a valid wire projection");
            for (var event : ((List<?>) response.get("events")).stream().map(ExpeditionSessionsTest::asMap).toList()) {
                if (!"unit_died".equals(event.get("type"))) continue;
                require(List.of("hunger", "trap").contains(event.get("source")),
                        "An exploration death names its authoritative source: " + event);
                System.out.println("PASS out-of-combat death projects source " + event.get("source"));
                return;
            }
            current = asMap(response.get("view"));
        }
        throw new AssertionError("Expected a death outside combat while lingering");
    }

    private static void verifyFracturedCombat(ExpeditionSessions sessions, WireContract wire) {
        String id = "fraying";
        var start = Map.<String, Object>of("type", "start_run", "scenario_id", "expedition",
                "party_roles", List.of("rogue"));
        var response = sessions.reply(command(id, 0, "start", start));
        long revision = 1;
        var current = asMap(response.get("view"));
        while (revision < 60) {
            String room = (String) current.get("room_id");
            var member = asMap(((List<?>) asMap(current.get("expedition")).get("party")).getFirst());
            int stress = ((Number) member.get("stress")).intValue();
            if (room.equals("room-1") && stress >= 75 && stress < 90) break;
            String next = room.equals("room-0") ? "room-1" : "room-0";
            response = sessions.reply(command(id, revision, "move-" + revision,
                    Map.of("type", "move", "exit_id", route(current, room, next))));
            require(wire.validResponse(response) && response.containsKey("view"), "Darkness route stays playable");
            current = asMap(response.get("view"));
            revision++;
        }
        require(revision < 60 && "room-1".equals(current.get("room_id")), "Reach Fraying through actual room costs");
        response = sessions.reply(command(id, revision++, "to-watch",
                Map.of("type", "move", "exit_id", route(current, "room-1", "room-2"))));
        require(wire.validResponse(response) && "room-2".equals(asMap(response.get("view")).get("room_id")), "Enter the Watch");
        // #257: a real-time approach may name who struck first. Anything else is rejected at the wire.
        require(wire.validRequest(command(id, revision, "strike-first",
                Map.of("type", "approach", "member_id", "rogue_1", "initiative", "party")))
                && !wire.validRequest(command(id, revision, "bad-initiative",
                Map.of("type", "approach", "member_id", "rogue_1", "initiative", "both"))), "Approach initiative is in the contract");
        response = sessions.reply(command(id, revision++, "approach",
                Map.of("type", "approach", "member_id", "rogue_1")));
        var battle = asMap(response.get("view"));
        for (int turn = 0; turn < 2 && "combat".equals(battle.get("type"))
                && !"fractured".equals(battle.get("frame")); turn++) {
            response = sessions.reply(command(id, revision++, "next-round-" + turn, Map.of("type", "pass_turn")));
            battle = asMap(response.get("view"));
        }
        require(wire.validResponse(response) && "fractured".equals(battle.get("frame")),
                "Fraying distorts the live combat view: " + response);
        var intent = asMap(((List<?>) battle.get("intents")).getFirst());
        require(!intent.containsKey("skill_id") && !intent.containsKey("target_id")
                && !battle.containsKey("temperament") && !battle.containsKey("true_intents"),
                "Serialized view contains projected intent and no private truth");
        require(((List<?>) response.get("events")).stream().map(ExpeditionSessionsTest::asMap)
                .noneMatch(event -> "intent_changed".equals(event.get("type"))), "The event stream cannot disclose hidden intent");
        var refreshed = sessions.reply(Map.of("type", "query_request", "request_id", "refresh", "session_id", id,
                "versions", RankedSessions.VERSIONS, "query", Map.of("type", "get_view")));
        require(wire.validResponse(refreshed) && refreshed.get("view").equals(battle),
                "Repeated projection cannot reroll a deception");
        var allowed = ((List<?>) battle.get("actions")).stream().map(ExpeditionSessionsTest::asMap)
                .filter(action -> !((List<?>) action.get("target_ids")).isEmpty()).findFirst().orElseThrow();
        var metadata = asMap(sessions.presentation(id, revision, (String) allowed.get("skill_id"),
                (String) ((List<?>) allowed.get("target_ids")).getFirst()).get("metadata"));
        require(!metadata.containsKey("preview") && !asMap(metadata.get("combatants")).isEmpty(),
                "A fractured view shows the real decision identity without disclosing its hit or crit");
        var ranks = asMap(metadata.get("ranks"));
        require(ranks.size() == ((List<?>) battle.get("actions")).size() && ranks.values().stream()
                .map(ExpeditionSessionsTest::asMap).allMatch(row -> row.containsKey("actor_ranks") && row.containsKey("target_ranks")),
                "Every deciding skill slot, including unavailable slots, carries both rank restrictions");
        System.out.println("PASS live Fraying reached from room costs, private intent omitted from view and events");
    }

    private static String route(Map<?, ?> view) {
        return route(view, "room-0", "room-1");
    }

    static String route(Map<?, ?> view, String from, String to) {
        var cells = (List<?>) asMap(view.get("expedition")).get("map");
        var entry = cells.stream().map(ExpeditionSessionsTest::asMap)
                .filter(cell -> from.equals(cell.get("room_id"))).findFirst().orElseThrow();
        var next = cells.stream().map(ExpeditionSessionsTest::asMap)
                .filter(cell -> to.equals(cell.get("room_id"))).findFirst().orElseThrow();
        int dx = ((Number) next.get("x")).intValue() - ((Number) entry.get("x")).intValue();
        int dy = ((Number) next.get("y")).intValue() - ((Number) entry.get("y")).intValue();
        if (dx != 0) return dx > 0 ? "east" : "west";
        return dy > 0 ? "south" : "north";
    }

    private static Map<String, Object> command(String session, long revision, String key, Map<String, Object> action) {
        return Map.of("type", "command_request", "request_id", key, "session_id", session, "versions", RankedSessions.VERSIONS,
                "expected_revision", revision, "idempotency_key", key, "command", action);
    }

    private static void error(Map<?, ?> response, String code, String reason) {
        var error = asMap(response.get("error"));
        require(code.equals(error.get("code")) && java.util.Objects.equals(reason, error.get("reason")),
                "Expected " + code + "/" + reason + ", got " + response);
    }

    private static int size(Object value) { return ((List<?>) value).size(); }
    private static Map<?, ?> asMap(Object value) { return (Map<?, ?>) value; }
    private static void require(boolean result, String message) {
        if (!result) throw new AssertionError(message);
    }
}
