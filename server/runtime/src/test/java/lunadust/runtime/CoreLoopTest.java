package lunadust.runtime;

import lunadust.content.ContentJson;
import lunadust.wire.WireContract;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** IP-2: consecutive roster expeditions through the real authority, with every consequence read back from the hub. */
public final class CoreLoopTest {
    private static final int COMMAND_LIMIT = 900;

    public static void main(String[] args) throws Exception {
        var root = Path.of(args[0]);
        var directory = Files.createTempDirectory(root.resolve("build"), "core-loop-test-");
        var file = directory.resolve("settlement.json");
        try {
            var wire = new WireContract(root.resolve("contracts/wire/schema.json"));
            var content = RankedEncounterContent.load(root);
            var seed = new int[] {0};
            var ranked = new RankedSessions(content, wire, () -> seed[0], ignored -> {});
            var expeditions = ExpeditionContent.load(root, content);
            var traces = new ArrayList<Map<String, Object>>();
            var loop = new Loop(new ExpeditionSessions(expeditions, ranked, wire, () -> new WorldModifier("test", 1, 6),
                    () -> seed[0], traces::add, new LocalSettlement(file)), wire);

            var hub = loop.sanctuary();
            require(number(hub, "week") == 1 && number(hub, "dust") == 0 && rows(hub.get("roster")).size() == 4
                    && rows(hub.get("recruits")).size() == LocalSettlement.RECRUITS_PER_WEEK,
                    "A new company has four founders and four free Wayfarers");
            require("member_unavailable".equals(loop.reject(Map.of("type", "start_run", "scenario_id", "expedition",
                    "party_ids", List.of("nobody_9")))), "Embark rejects a name outside the roster");
            require("insufficient_dust".equals(loop.reject(Map.of("type", "rest", "member_id", "rogue_2"))),
                    "A broke company cannot buy recovery");

            var policies = List.of(Policy.NOVICE, Policy.SACRIFICE, Policy.ENDURE);
            var seeds = List.of(Integer.parseInt(args.length > 1 ? args[1] : "11"),
                    Integer.parseInt(args.length > 2 ? args[2] : "29"), Integer.parseInt(args.length > 3 ? args[3] : "47"));
            int deaths = 0;
            int breaks = 0;
            int extractions = 0;
            for (int index = 0; index < 3; index++) {
                var before = loop.sanctuary();
                List<String> ready = rows(before.get("roster")).stream().filter(member -> "ready".equals(member.get("status")))
                        .map(member -> (String) member.get("id")).toList();
                // The second expedition sends the newest Wayfarer alone: Isolation stress and a lone death.
                ready = policies.get(index) == Policy.SACRIFICE ? List.of(ready.getLast()) : ready.stream().limit(4).toList();
                seed[0] = seeds.get(index);
                var carried = new java.util.TreeMap<String, Long>();
                rows(before.get("roster")).forEach(member -> carried.put((String) member.get("id"), number(member, "stress")));
                var outcome = loop.expedition("loop-" + index, ready, policies.get(index), carried);
                var after = loop.sanctuary();
                var receipt = rows(after.get("settlements")).getLast();
                var dead = rows(receipt.get("deaths")).stream().map(row -> (String) row.get("member_id")).toList();
                var roster = rows(after.get("roster"));
                var names = roster.stream().map(member -> member.get("id")).toList();
                require(number(after, "week") == number(before, "week") + 1, "Each settlement advances one Week");
                require(number(after, "dust") == number(before, "dust") + number(receipt, "dust_awarded"),
                        "Dust balance includes the award");
                require(dead.stream().noneMatch(names::contains), "The dead leave the roster for good");
                require(dead.stream().allMatch(ready::contains), "Only embarked characters can die");
                for (var member : roster) {
                    if (ready.contains(member.get("id"))) {
                        require(number(member, "stress") == outcome.stress().get(member.get("id")),
                                "Survivor stress carries back to the Sanctuary");
                    }
                }
                for (String id : dead) {
                    require("start_run".equals(loop.rejectedType(Map.of("type", "start_run", "scenario_id", "expedition",
                            "party_ids", List.of(id)))), "A memorialized character cannot embark again");
                }
                deaths += dead.size();
                breaks += outcome.breaks();
                if (((String) receipt.get("ending")).endsWith("_extraction")) extractions++;
                System.out.println("CORE LOOP expedition " + (index + 1) + " seed=" + seeds.get(index) + " ending="
                        + receipt.get("ending") + " deaths=" + dead + " breaks=" + outcome.breaks() + " dust="
                        + number(after, "dust") + " week=" + number(after, "week") + " roster=" + roster.stream().map(m -> m.get("id") + ":" + m.get("stress") + ":" + m.get("mind")).toList());

                if (index == 0) {
                    var offer = rows(after.get("recruits")).getFirst();
                    var recruited = loop.accept(Map.of("type", "recruit", "recruit_id", offer.get("id")));
                    require(rows(recruited.get("roster")).size() == roster.size() + 1
                            && rows(recruited.get("recruits")).size() == rows(after.get("recruits")).size() - 1,
                            "A free Wayfarer joins the company once");
                    require("recruit_unavailable".equals(loop.reject(Map.of("type", "recruit", "recruit_id", offer.get("id")))),
                            "The same offer cannot be hired twice");
                }
                if (index == 1 && number(after, "dust") >= LocalSettlement.REST_COST) {
                    var stressed = rows(after.get("roster")).stream().max(java.util.Comparator.comparingLong(
                            member -> number(member, "stress"))).orElseThrow();
                    var rested = loop.accept(Map.of("type", "rest", "member_id", stressed.get("id")));
                    var row = rows(rested.get("roster")).stream().filter(member -> member.get("id").equals(stressed.get("id")))
                            .findFirst().orElseThrow();
                    require("resting".equals(row.get("status")) && number(row, "stress") == Math.max(0,
                            number(stressed, "stress") - LocalSettlement.REST_RELIEF) && "steady".equals(row.get("mind"))
                            && number(rested, "dust") == number(after, "dust") - LocalSettlement.REST_COST,
                            "Recovery spends Dust, relieves stress, treats the break and benches for a Week");
                    require("member_unavailable".equals(loop.reject(Map.of("type", "start_run", "scenario_id", "expedition",
                            "party_ids", List.of(stressed.get("id"))))), "A resting character cannot embark this Week");
                }
            }
            require(rows(loop.sanctuary().get("roster")).stream().anyMatch(member -> !"steady".equals(member.get("mind"))),
                    "A surviving break returns to the Sanctuary roster");
            require(deaths > 0 && breaks > 0 && extractions > 0,
                    "The loop must cover deaths, breaks and extraction: " + deaths + "/" + breaks + "/" + extractions);

            var restarted = new Loop(new ExpeditionSessions(expeditions, ranked, wire, () -> new WorldModifier("test", 1, 6),
                    () -> seed[0], ignored -> {}, new LocalSettlement(file)), wire);
            require(ContentJson.write(restarted.sanctuary()).equals(ContentJson.write(loop.sanctuary())),
                    "The company and its history survive a restart");

            var trace = directory.resolve("trace.json");
            Files.writeString(trace, ContentJson.write(traces.getLast()));
            ExpeditionSessions.replay(root, trace);
            System.out.println("PASS core loop: 3 roster expeditions, " + deaths + " deaths, " + breaks + " breaks, "
                    + extractions + " extractions, recruit, recovery, restart and replay");
        } finally {
            try (var files = Files.list(directory)) {
                for (var path : files.toList()) Files.deleteIfExists(path);
            }
            Files.delete(directory);
        }
    }

    enum Policy {
        /** Attack the first reachable enemy and take every extraction. */
        NOVICE,
        /** Hold back until an ally falls, then fight to win. */
        SACRIFICE,
        /** Linger in the dark entrance rooms until the dark and hunger break someone, then press on. */
        ENDURE
    }

    record Outcome(Map<String, Long> stress, int breaks) {}

    private static final class Loop {
        private final ExpeditionSessions sessions;
        private final WireContract wire;
        private int sequence;

        Loop(ExpeditionSessions sessions, WireContract wire) {
            this.sessions = sessions;
            this.wire = wire;
        }

        Map<?, ?> sanctuary() {
            var response = sessions.reply(Map.of("type", "query_request", "session_id", "sanctuary", "request_id",
                    "hub-" + sequence++, "versions", RankedSessions.VERSIONS, "query", Map.of("type", "get_sanctuary")));
            require(wire.validResponse(response) && "view_result".equals(response.get("type")), "Sanctuary view: " + response);
            return map(response.get("view"));
        }

        long hubRevision() {
            var response = sessions.reply(Map.of("type", "query_request", "session_id", "sanctuary", "request_id",
                    "hub-" + sequence++, "versions", RankedSessions.VERSIONS, "query", Map.of("type", "get_sanctuary")));
            return ((Number) response.get("revision")).longValue();
        }

        Map<?, ?> accept(Map<String, Object> command) {
            var response = sessions.reply(request("sanctuary", hubRevision(), command));
            require(wire.validResponse(response) && "command_result".equals(response.get("type")), "Hub command: " + response);
            return map(response.get("view"));
        }

        String reject(Map<String, Object> command) {
            long revision = "start_run".equals(command.get("type")) ? 0 : hubRevision();
            var response = sessions.reply(request("rejected-" + sequence++, revision, command));
            require(wire.validResponse(response) && "error".equals(response.get("type")), "Expected rejection: " + response);
            return (String) map(response.get("error")).get("reason");
        }

        String rejectedType(Map<String, Object> command) {
            reject(command);
            return (String) command.get("type");
        }

        Outcome expedition(String id, List<String> party, Policy policy, Map<String, Long> stress) {
            long revision = 0;
            var response = sessions.reply(request(id, revision++, Map.of("type", "start_run", "scenario_id", "expedition",
                    "party_ids", party)));
            int breaks = 0;
            int held = 0;
            int fights = 0;
            boolean fallen = false;
            for (int step = 0; step < COMMAND_LIMIT; step++) {
                require(wire.validResponse(response) && "command_result".equals(response.get("type")), "Expedition: " + response);
                for (var event : rows(response.get("events"))) {
                    if ("stress_break".equals(event.get("type"))) breaks++;
                    if ("unit_died".equals(event.get("type")) && party.contains(event.get("unit_id"))) fallen = true;
                    if ("battle_started".equals(event.get("type"))) fights++;
                    if ("stress_changed".equals(event.get("type"))) stress.put((String) event.get("member_id"), number(event, "stress"));
                }
                var view = map(response.get("view"));
                if ("complete".equals(view.get("type"))) {
                    return new Outcome(stress, breaks);
                }
                Map<String, Object> intent;
                if ("combat".equals(view.get("type"))) {
                    boolean hold = switch (policy) {
                        case NOVICE -> false;
                        case SACRIFICE -> !fallen && held < 400;
                        case ENDURE -> false;
                    };
                    held++;
                    intent = hold ? Map.of("type", "pass_turn")
                            : ExpeditionSimulator.fight(agent(policy), view, sessions, id, revision);
                } else {
                    held = 0;
                    var actions = (List<?>) map(view.get("expedition")).get("actions");
                    String room = (String) view.get("room_id");
                    if (policy == Policy.ENDURE && breaks == 0 && step < 160 && (room.equals("room-0") || room.equals("room-1"))) {
                        String next = room.equals("room-0") ? "room-1" : "room-0";
                        intent = Map.of("type", "move", "exit_id", ExpeditionSessionsTest.route(view, room, next));
                    } else {
                        intent = ExpeditionSimulator.explore(agent(policy), view);
                    }
                }
                response = sessions.reply(request(id, revision, intent));
                if ("error".equals(response.get("type")) && "pack_full".equals(map(response.get("error")).get("reason"))) {
                    var pack = rows(map(view.get("expedition")).get("pack"));
                    response = sessions.reply(request(id, revision, Map.of("type", "discard", "slot", pack.size() - 1)));
                }
                revision++;
            }
            throw new AssertionError("Expedition did not finish");
        }

        private static ExpeditionSimulator.Agent agent(Policy policy) {
            return policy == Policy.ENDURE ? ExpeditionSimulator.Agent.COMPETENT : ExpeditionSimulator.Agent.NOVICE;
        }

        private static Map<String, Object> request(String session, long revision, Map<String, Object> command) {
            String key = session + "-" + revision;
            return Map.of("type", "command_request", "session_id", session, "request_id", key, "idempotency_key", key,
                    "expected_revision", revision, "versions", RankedSessions.VERSIONS, "command", command);
        }
    }

    private static long number(Map<?, ?> value, String field) { return ((Number) value.get(field)).longValue(); }
    private static Map<?, ?> map(Object value) { return (Map<?, ?>) value; }
    private static List<? extends Map<?, ?>> rows(Object value) { return ((List<?>) value).stream().map(CoreLoopTest::map).toList(); }
    private static void require(boolean result, String message) {
        if (!result) throw new AssertionError(message);
    }
}
