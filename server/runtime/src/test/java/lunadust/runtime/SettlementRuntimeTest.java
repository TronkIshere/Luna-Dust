package lunadust.runtime;

import lunadust.wire.WireContract;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class SettlementRuntimeTest {
    public static void main(String[] args) throws Exception {
        var root = Path.of(args[0]);
        var directory = Files.createTempDirectory(root.resolve("build"), "settlement-test-");
        var file = directory.resolve("settlement.json");
        try {
            var wire = new WireContract(root.resolve("contracts/wire/schema.json"));
            var content = RankedEncounterContent.load(root);
            var ranked = new RankedSessions(content, wire, () -> 11, ignored -> {});
            var expeditions = ExpeditionContent.load(root, content);
            var store = new LocalSettlement(file);
            var session = new ExpeditionSessions(expeditions, ranked, wire, () -> new WorldModifier("test", 1, 6),
                    () -> 11, ignored -> {}, store);
            var start = Map.<String, Object>of("type", "start_run", "scenario_id", "expedition",
                    "party_roles", List.of("knight"));
            require("command_result".equals(session.reply(command("retreat", 0, start)).get("type")), "Embark");
            var retreat = command("retreat", 1, Map.of("type", "desperate_retreat"));
            var completed = session.reply(retreat);
            var returned = asMap(asMap(completed.get("view")).get("settlement"));
            require(wire.validResponse(completed) && returned.get("dust_awarded").equals(0)
                    && ((List<?>) returned.get("returned_pack")).size() == 16
                    && ((List<?>) returned.get("equipped_gear")).size() >= 2, "Retreat returns home supplies and survivor gear");
            require(completed.equals(session.reply(retreat)), "Same ending command returns the same receipt");

            var reopened = new LocalSettlement(file);
            var next = new ExpeditionSessions(expeditions, ranked, wire, () -> new WorldModifier("test", 1, 6),
                    () -> 11, ignored -> {}, reopened);
            require("expedition_already_settled".equals(asMap(
                    next.reply(command("retreat", 0, start)).get("error")).get("reason")), "Restart prevents duplicate embark ID");
            var initial = next.reply(sanctuary());
            require(wire.validResponse(initial) && viewCount(initial, "week") == 2 && viewCount(initial, "dust") == 0,
                    "Saved settlement can be read after restart");

            var funded = new HashMap<String, Object>();
            returned.forEach((key, value) -> funded.put((String) key, value));
            funded.put("ending", "full_extraction");
            funded.put("dust_awarded", 24);
            reopened.settle("funded", funded);
            new LocalSettlement(file).settle("funded", funded);
            var afterRetry = next.reply(sanctuary());
            require(wire.validResponse(afterRetry) && viewCount(afterRetry, "week") == 3 && viewCount(afterRetry, "dust") == 24,
                    "Persisted duplicate neither awards Dust nor advances a Week");
            funded.put("dust_awarded", 8);
            try {
                reopened.settle("funded", funded);
                throw new AssertionError("Conflicting retry should be rejected");
            } catch (IOException expected) {
                require(next.reply(sanctuary()).equals(afterRetry), "Conflicting retry must preserve disk state");
            }
            Files.writeString(file, "bad data");
            var unavailable = asMap(next.reply(sanctuary()).get("error"));
            require("temporarily_unavailable".equals(unavailable.get("code")) && unavailable.get("retryable").equals(true)
                    && Files.readString(file).equals("bad data"), "Unreadable history reports an error without resetting it");
            verifyBattleRecovery(expeditions, ranked, wire);
            System.out.println("PASS durable local settlement, restart, duplicate Week/Dust, conflicting retry and corrupt save");
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(file.resolveSibling(file.getFileName() + ".lock"));
            Files.delete(directory);
        }
    }

    private static void verifyBattleRecovery(ExpeditionContent expeditions, RankedSessions ranked, WireContract wire) {
        // Random formations (#239) make one seed's fight unpredictable, so try worlds until one ally falls and the rest win.
        ExpeditionSessions session = null;
        String id = "fallen";
        int revision = 0;
        Map<?, ?> view = Map.of();
        for (int seed = 11; seed < 71 && !"exploration".equals(view.get("type")); seed++) {
            int world = seed;
            session = new ExpeditionSessions(expeditions, ranked, wire, () -> new WorldModifier("test", 1, 6),
                    () -> world, ignored -> {});
            revision = 0;
            var opening = Map.<String, Object>of("type", "start_run", "scenario_id", "expedition",
                    "party_roles", List.of("knight", "rogue", "barber_surgeon"));
            view = asMap(session.reply(command(id, revision++, opening)).get("view"));
            for (int index = 0; index < 2; index++) {
                String from = "room-" + index;
                String to = "room-" + (index + 1);
                view = asMap(session.reply(command(id, revision++, Map.of("type", "move", "exit_id",
                        ExpeditionSessionsTest.route(view, from, to)))).get("view"));
            }
            var early = session.reply(command(id, revision, Map.of("type", "recover_gear", "member_id", "knight_1",
                    "item_id", "rogue_2.weapon")));
            require("gear_unavailable".equals(asMap(early.get("error")).get("reason")), "Recovery denied before a won fight");
            view = asMap(session.reply(command(id, revision++, Map.of("type", "approach", "member_id", "knight_1"))).get("view"));
            for (int turn = 0; turn < 120 && "combat".equals(view.get("type")); turn++) {
                var party = ((List<?>) view.get("combatants")).stream().map(SettlementRuntimeTest::asMap)
                        .filter(unit -> "party".equals(unit.get("side"))).toList();
                // Hold until one member falls, then the survivors fight to win and unlock the Fallen gear.
                Map<String, Object> action = party.size() == 3 ? Map.of("type", "pass_turn")
                        : ExpeditionSimulator.fight(ExpeditionSimulator.Agent.COMPETENT, view, session, id, revision);
                var response = session.reply(command(id, revision++, action));
                require(wire.validResponse(response) && response.containsKey("view"), "Battle command must resolve");
                view = asMap(response.get("view"));
            }
        }
        require("exploration".equals(view.get("type")), "Surviving party member wins the encounter");
        var detail = asMap(view.get("expedition"));
        var fallen = (List<?>) detail.get("fallen_gear");
        require(fallen.size() >= 2, "Victory unlocks the dead ally's gear");
        var survivor = asMap(((List<?>) detail.get("party")).getFirst());
        String item = (String) asMap(fallen.getFirst()).get("id");
        var recover = Map.<String, Object>of("type", "recover_gear", "member_id", survivor.get("id"), "item_id", item);
        // The survivors may have used bandages. Fill the pack check only when it is still full.
        if (((List<?>) detail.get("pack")).size() == 16) {
            require("pack_full".equals(asMap(session.reply(command(id, revision, recover)).get("error")).get("reason")),
                    "A full expedition pack blocks Fallen gear recovery");
            session.reply(command(id, revision++, Map.of("type", "discard", "slot", 15)));
        }
        var recovered = session.reply(command(id, revision++, recover));
        require(wire.validResponse(recovered) && ((List<?>) recovered.get("events")).stream()
                .map(SettlementRuntimeTest::asMap).anyMatch(event -> "gear_recovered".equals(event.get("type"))),
                "A real recovery must appear on the wire");
        var ending = session.reply(command(id, revision, Map.of("type", "desperate_retreat")));
        var receipt = asMap(asMap(ending.get("view")).get("settlement"));
        // Each fallen member leaves a weapon and armour; the fight may claim more than one.
        require(((List<?>) receipt.get("deaths")).size() == fallen.size() / 2 && ((List<?>) receipt.get("recovered_gear")).size() == 1
                && ((List<?>) receipt.get("burns")).size() == fallen.size() - 1,
                "Retreat memorializes the dead, saves recovered gear, and burns the rest");
        System.out.println("PASS real ranked death, victory, gear recovery and retreat tombstones (full-pack rule: ExpeditionConsequencesTest)");
    }

    private static Map<String, Object> command(String session, int revision, Map<String, Object> action) {
        return Map.of("type", "command_request", "session_id", session, "request_id", "request-" + revision,
                "expected_revision", revision, "idempotency_key", "command-" + revision, "versions",
                RankedSessions.VERSIONS, "command", action);
    }

    private static Map<String, Object> sanctuary() {
        return Map.of("type", "query_request", "session_id", "sanctuary", "request_id", "view-sanctuary",
                "versions", RankedSessions.VERSIONS, "query", Map.of("type", "get_sanctuary"));
    }

    private static long viewCount(Map<String, Object> response, String field) {
        return ((Number) asMap(response.get("view")).get(field)).longValue();
    }

    private static Map<?, ?> asMap(Object value) { return (Map<?, ?>) value; }
    private static void require(boolean result, String message) {
        if (!result) throw new AssertionError(message);
    }
}
