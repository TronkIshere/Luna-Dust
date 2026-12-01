package lunadust.runtime;

import lunadust.content.ContentJson;
import lunadust.wire.WireContract;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

/** Headless client of the same expedition service that handles the game's loopback requests. */
public final class ExpeditionSimulator {
    /** Optional Canto I classes (#105) from {@code -Dlunadust.classes} and party from {@code -Dlunadust.party}. */
    private static final String CLASSES = System.getProperty("lunadust.classes");
    private static final List<String> ROLES = List.of(System.getProperty("lunadust.party",
            "knight,rogue,barber_surgeon,dustreader").split(","));
    private static final int COMMAND_LIMIT = 800;  // Hell fights with 4 enemies and high HP run long.
    private final ExpeditionContent content;
    private final RankedSessions ranked;
    private final WireContract wire;
    private final WorldModifier modifier;

    /** Optional fixed difficulty tier (#235), from {@code -Dlunadust.tier}. Unset keeps single runs on Easy. */
    private static final String TIER = System.getProperty("lunadust.tier");

    private ExpeditionSimulator(Path root) throws IOException {
        if (TIER != null && !ExpeditionContent.TIERS.contains(TIER)) throw new IllegalArgumentException("Unknown tier: " + TIER);
        wire = new WireContract(root.resolve("contracts/v2/schema.json"));
        var catalogue = RankedEncounterContent.load(root, CLASSES);
        ranked = new RankedSessions(catalogue, wire, () -> 0, ignored -> {});
        content = ExpeditionContent.load(root, catalogue);
        var packaged = root.resolve("content/modifier.json");
        modifier = WorldModifier.load(Files.isRegularFile(packaged) ? packaged : root.resolve("content/v1/modifier.json"));
    }

    public static void main(String[] args) throws IOException {
        Path root = Path.of(args[0]);
        int runs = Integer.parseInt(args[1]);
        int first = Integer.parseInt(args[2]);
        if (runs < 1 || runs > 100_000) throw new IllegalArgumentException("Run count must be in 1..100000");
        int last = Math.addExact(first, runs - 1);
        var sim = new ExpeditionSimulator(root);
        var reports = new ArrayList<Map<String, Object>>();
        for (var agent : Agent.values()) {
            var total = new Totals();
            var digest = traceDigest();
            for (int offset = 0; offset < runs; offset++) {
                int seed = first + offset;
                try {
                    var result = sim.play(agent, seed);
                    total.add(result);
                    String trace = ContentJson.write(result.trace()) + "\n";
                    digest.update(trace.getBytes(StandardCharsets.UTF_8));
                    if (args.length == 4 && agent == Agent.NOVICE && offset == 0) {
                        Files.writeString(Path.of(args[3]), trace);
                    }
                } catch (RuntimeException failed) {
                    throw new IllegalStateException("Simulation failed for " + agent + " seed " + seed, failed);
                }
            }
            reports.add(total.report(RankedSessions.token(agent), runs, HexFormat.of().formatHex(digest.digest())));
        }
        System.out.println(ContentJson.write(Map.of("first_seed", first, "last_seed", last, "tier", TIER == null ? "easy" : TIER,
                "party", ROLES, "classes", CLASSES == null ? "content/p3/characters.json" : CLASSES,
                "modifier", sim.modifier.snapshot(), "agents", reports)));
    }

    private static MessageDigest traceDigest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (java.security.NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("JVM lacks SHA-256", impossible);
        }
    }

    private Result play(Agent agent, int seed) {
        var traces = new ArrayList<Map<String, Object>>(1);
        var sessions = new ExpeditionSessions(content, ranked, wire, () -> modifier, () -> seed, traces::add);
        var start = new java.util.HashMap<String, Object>(Map.of("type", "start_run", "scenario_id", "expedition",
                "party_roles", ROLES));
        if (TIER != null) start.put("tier", TIER);
        return run(agent, sessions, "simulation", Map.copyOf(start), traces);
    }

    private Result run(Agent agent, ExpeditionSessions sessions, String session, Map<String, Object> start,
                       List<Map<String, Object>> traces) {
        long revision = 0;
        var response = sessions.reply(request(session, revision++, start));
        for (int command = 0; command < COMMAND_LIMIT; command++) {
            var view = acceptedView(response);
            if ("complete".equals(view.get("type"))) {
                var deaths = rows(map(view.get("settlement")).get("deaths")).stream()
                        .map(death -> (String) death.get("member_id")).toList();
                return new Result((String) view.get("ending"), deaths, traces.getLast());
            }
            String roomId = (String) view.get("room_id");
            var intent = "combat".equals(view.get("type")) ? fight(agent, view, sessions, session, revision) : explore(agent, view, () -> sessions.simulationExit(session, roomId));
            response = sessions.reply(request(session, revision, intent));
            if ("interact".equals(intent.get("type")) && "error".equals(response.get("type"))
                    && "pack_full".equals(map(response.get("error")).get("reason"))) {
                var pack = rows(map(view.get("expedition")).get("pack"));
                response = sessions.reply(request(session, revision, Map.of("type", "discard", "slot", pack.size() - 1)));
            }
            revision++;
        }
        throw new IllegalStateException("Expedition did not finish within " + COMMAND_LIMIT + " commands");
    }

    /**
     * Consecutive expeditions for persistent companies (#71). Each company keeps its roster, stress and breaks,
     * hires free Wayfarers to field four and embarks the first four ready members. The competent agent also rests
     * its most stressed ready member (stress at least 60) once per week when Dust allows (#74); the novice buys none.
     */
    private static final int REST_AT = 60;

    static void campaign(Path root, int companies, int expeditions, int first) throws IOException {
        if (companies < 1 || expeditions < 1 || (long) companies * expeditions > 100_000) {
            throw new IllegalArgumentException("Campaign size must be positive and at most 100000 expeditions");
        }
        var sim = new ExpeditionSimulator(root);
        var reports = new ArrayList<Map<String, Object>>();
        for (var agent : Agent.values()) {
            var total = new Totals();
            var digest = traceDigest();
            var firstDeath = new TreeMap<String, Integer>();
            var tiers = new TreeMap<String, Integer>();
            int deployed = 0;
            int breaks = 0;
            for (int company = 0; company < companies; company++) {
                int[] seed = {0};
                var traces = new ArrayList<Map<String, Object>>();
                var sessions = new ExpeditionSessions(sim.content, sim.ranked, sim.wire, () -> sim.modifier, () -> seed[0],
                        traces::add, new LocalSettlement(null));
                String died = "none";
                for (int index = 0; index < expeditions; index++) {
                    seed[0] = Math.addExact(first, company * expeditions + index);
                    var hub = sim.muster(agent, sessions);
                    var party = hub.ids();
                    var result = sim.run(agent, sessions, "company-" + company + "-" + index, Map.of("type", "start_run",
                            "scenario_id", "expedition", "party_ids", party, "tier", hub.tier()), traces);
                    tiers.merge(hub.tier(), 1, Integer::sum);
                    total.add(result);
                    deployed += party.size();
                    breaks += (int) rows(result.trace().get("events")).stream()
                            .filter(event -> "stress_break".equals(event.get("type"))).count();
                    if (!result.deaths().isEmpty() && died.equals("none")) died = Integer.toString(index + 1);
                    digest.update((ContentJson.write(result.trace()) + "\n").getBytes(StandardCharsets.UTF_8));
                }
                firstDeath.merge(died, 1, Integer::sum);
            }
            var report = new TreeMap<>(total.report(RankedSessions.token(agent), companies * expeditions,
                    HexFormat.of().formatHex(digest.digest())));
            report.put("deployed", deployed);
            report.put("breaks", breaks);
            report.put("first_death_expedition", firstDeath);
            report.put("tiers", tiers);
            reports.add(report);
        }
        System.out.println(ContentJson.write(Map.of("first_seed", first, "companies", companies, "tier", TIER == null ? "lowest_willing" : TIER,
                "expeditions_per_company", expeditions, "modifier", sim.modifier.snapshot(), "agents", reports)));
    }

    private record Muster(List<String> ids, String tier) {}

    /**
     * Optionally rests one stressed member, hires offered Wayfarers until four are ready, and returns the first four
     * with the fixed tier, or else the agent's choice among the tiers none of them refuses.
     */
    private Muster muster(Agent agent, ExpeditionSessions sessions) {
        boolean rested = agent != Agent.COMPETENT;
        while (true) {
            var response = sessions.reply(Map.of("type", "query_request", "request_id", "hub", "session_id", "sanctuary",
                    "versions", RankedSessions.VERSIONS, "query", Map.of("type", "get_sanctuary")));
            var hub = map(response.get("view"));
            var ready = rows(hub.get("roster")).stream().filter(member -> "ready".equals(member.get("status")))
                    .map(member -> (String) member.get("id")).toList();
            var offers = rows(hub.get("recruits"));
            long revision = ((Number) response.get("revision")).longValue();
            if (!rested) {
                rested = true;
                var stressed = rows(hub.get("roster")).stream().filter(member -> "ready".equals(member.get("status"))
                        && number(member, "stress") >= REST_AT).max(java.util.Comparator.comparingInt(member -> number(member, "stress")));
                // The settlement never benches the last ready character (no_ready_party).
                if (stressed.isPresent() && ready.size() > 1 && number(hub, "dust") >= number(hub, "rest_cost")) {
                    acceptedView(sessions.reply(request("sanctuary", revision, Map.of("type", "rest",
                            "member_id", stressed.get().get("id")))));
                    continue;
                }
            }
            if (ready.size() >= 4 || offers.isEmpty()) {
                if (ready.isEmpty()) throw new IllegalStateException("Company has no one to embark");
                var party = ready.subList(0, Math.min(4, ready.size()));
                var members = rows(hub.get("roster")).stream().filter(member -> party.contains(member.get("id"))).toList();
                // The novice takes the lowest tier nobody refuses; the competent agent one step harder, for experience.
                var accepted = ExpeditionContent.TIERS.stream().filter(candidate -> members.stream()
                        .noneMatch(member -> "refuses".equals(map(member.get("willingness")).get(candidate)))).toList();
                if (accepted.isEmpty()) throw new IllegalStateException("No tier suits the party");
                String tier = TIER != null ? TIER : accepted.get(agent == Agent.COMPETENT ? Math.min(1, accepted.size() - 1) : 0);
                return new Muster(List.copyOf(party), tier);
            }
            acceptedView(sessions.reply(request("sanctuary", revision, Map.of("type", "recruit",
                    "recruit_id", offers.getFirst().get("id")))));
        }
    }

    static Map<String, Object> explore(Agent agent, Map<?, ?> view) {
        return explore(agent, view, () -> nextExit(view, map(view.get("expedition"))));
    }

    private static Map<String, Object> explore(Agent agent, Map<?, ?> view, Supplier<String> exit) {
        var expedition = map(view.get("expedition"));
        var actions = (List<?>) expedition.get("actions");
        var party = rows(expedition.get("party"));
        Object first = party.getFirst().get("id");
        if (actions.contains("extract")) return Map.of("type", "extract");
        if (agent == Agent.COMPETENT && actions.contains("use_oil") && number(view, "light") < 50) {
            return Map.of("type", "use_oil");
        }
        if (actions.contains("approach")) {
            return Map.of("type", "approach", "member_id", agent == Agent.NOVICE ? first : role(party, "rogue"));
        }
        if (actions.contains("camp")) {
            var mostStressed = party.stream().max(java.util.Comparator.comparingInt(member -> number(member, "stress"))).orElseThrow();
            return agent == Agent.COMPETENT && number(mostStressed, "stress") >= 25
                    ? Map.of("type", "camp", "member_id", mostStressed.get("id"), "skill", "comfort")
                    : Map.of("type", "camp", "member_id", agent == Agent.NOVICE ? first : mostWounded(party).get("id"), "skill", "tend");
        }
        if (actions.contains("interact")) {
            String feature = (String) expedition.get("feature");
            if (agent == Agent.COMPETENT && "curio".equals(feature) && rows(expedition.get("pack")).stream()
                    .anyMatch(item -> "key".equals(item.get("id")))) {
                return Map.of("type", "interact", "member_id", first, "supply_id", "key");
            }
            return Map.of("type", "interact", "member_id", agent == Agent.COMPETENT && "trap".equals(feature)
                    ? role(party, "rogue") : first);
        }
        return Map.of("type", "move", "exit_id", exit.get());
    }

    static Map<String, Object> fight(Agent agent, Map<?, ?> view, ExpeditionSessions sessions, String session,
                                     long revision) {
        var combatants = rows(view.get("combatants"));
        var enemies = combatants.stream().filter(actor -> "enemy".equals(actor.get("side"))).toList();
        if (agent == Agent.COMPETENT) {
            var needed = mostWounded(combatants.stream().filter(actor -> "party".equals(actor.get("side"))).toList());
            if (2 * number(needed, "hp") <= number(needed, "max_hp")) {
                for (var item : rows(view.get("items"))) {
                    if ("bandage".equals(item.get("item_id")) && ((List<?>) item.get("target_ids")).contains(needed.get("id"))) {
                        return Map.of("type", "use_item", "item_id", "bandage", "target_id", needed.get("id"));
                    }
                }
            }
        }
        Map<String, Object> best = Map.of("type", "pass_turn");
        int bestChance = -1;
        for (var action : rows(view.get("actions"))) {
            for (var enemy : enemies) {
                Object target = enemy.get("id");
                if (!((List<?>) action.get("target_ids")).contains(target)) continue;
                Object skill = action.get("skill_id");
                var attack = Map.of("type", (Object) "use_skill", "skill_id", skill, "target_id", target);
                if (agent == Agent.NOVICE) return attack;
                var preview = sessions.reply(Map.of("type", "query_request", "request_id", "preview-" + revision,
                        "session_id", session, "versions", RankedSessions.VERSIONS,
                        "query", Map.of("type", "preview", "skill_id", skill, "target_id", target)));
                if (!"preview_result".equals(preview.get("type"))) throw new IllegalStateException("Preview rejected: " + preview);
                int chance = number(map(preview.get("preview")), "hit_percent");
                if (chance > bestChance) {
                    bestChance = chance;
                    best = attack;
                }
            }
        }
        return best;
    }

    private static Object role(List<? extends Map<?, ?>> party, String role) {
        for (var member : party) {
            if (String.valueOf(member.get("id")).startsWith(role + "_")) return member.get("id");
        }
        return party.getFirst().get("id");
    }

    private static Map<?, ?> mostWounded(List<? extends Map<?, ?>> party) {
        return party.stream().min(java.util.Comparator.comparingDouble(member -> (double) number(member, "hp")
                / number(member, "max_hp"))).orElseThrow();
    }

    private static String nextExit(Map<?, ?> view, Map<?, ?> expedition) {
        var map = rows(expedition.get("map"));
        String current = (String) view.get("room_id");
        String next = "room-" + (Integer.parseInt(current.substring("room-".length())) + 1);
        var from = map.stream().filter(room -> current.equals(room.get("room_id"))).findFirst().orElseThrow();
        var to = map.stream().filter(room -> next.equals(room.get("room_id"))).findFirst().orElseThrow();
        int dx = number(to, "x") - number(from, "x");
        int dy = number(to, "y") - number(from, "y");
        if (Math.abs(dx) + Math.abs(dy) != 1) throw new IllegalStateException("Expected adjacent main-route rooms");
        String exit = dx != 0 ? dx > 0 ? "east" : "west" : dy > 0 ? "south" : "north";
        if (!((List<?>) view.get("exits")).contains(exit)) throw new IllegalStateException("Main-route exit is unavailable");
        return exit;
    }

    private static Map<String, Object> request(String session, long revision, Map<String, Object> command) {
        String key = session + "-" + revision;
        return Map.of("type", "command_request", "request_id", "command-" + revision, "idempotency_key", key,
                "session_id", session, "versions", RankedSessions.VERSIONS, "expected_revision", revision, "command", command);
    }

    private static Map<?, ?> acceptedView(Map<String, Object> response) {
        if (!"command_result".equals(response.get("type"))) throw new IllegalStateException("Command rejected: " + response);
        return map(response.get("view"));
    }

    private static Map<?, ?> map(Object value) { return (Map<?, ?>) value; }
    private static List<? extends Map<?, ?>> rows(Object value) { return ((List<?>) value).stream().map(ExpeditionSimulator::map).toList(); }
    private static int number(Map<?, ?> value, String field) { return ((Number) value.get(field)).intValue(); }

    enum Agent { NOVICE, COMPETENT }
    private record Result(String ending, List<String> deaths, Map<String, Object> trace) {}

    private static final class Totals {
        final Map<String, Integer> endings = new TreeMap<>(Map.of("full_extraction", 0,
                "partial_extraction", 0, "desperate_retreat", 0, "party_wipe", 0));
        final Map<String, Integer> rounds = new TreeMap<>();
        int deaths;
        final Map<String, Integer> roleDeaths = new TreeMap<>();
        int expeditionsWithDeaths;
        int fights;

        void add(Result result) {
            if (endings.computeIfPresent(result.ending(), (unused, total) -> total + 1) == null) {
                throw new IllegalStateException("Unknown ending " + result.ending());
            }
            deaths += result.deaths().size();
            // Member IDs are <role>_<n>, so deaths count per class (#105).
            result.deaths().forEach(id -> roleDeaths.merge(id.substring(0, id.lastIndexOf('_')), 1, Integer::sum));
            if (!result.deaths().isEmpty()) expeditionsWithDeaths++;
            int round = 0;
            for (var event : rows(result.trace().get("events"))) {
                switch ((String) event.get("type")) {
                    case "battle_started" -> round = 0;
                    case "round_started" -> round = number(event, "round");
                    case "battle_ended" -> {
                        rounds.merge(Integer.toString(round), 1, Integer::sum);
                        fights++;
                    }
                    default -> { }
                }
            }
        }

        Map<String, Object> report(String role, int runs, String digest) {
            return Map.of("agent", role, "runs", runs, "deployed", runs * ROLES.size(), "character_deaths", deaths,
                    "deaths_by_role", roleDeaths, "expeditions_with_deaths", expeditionsWithDeaths, "endings", endings,
                    "fights", fights, "round_histogram", rounds, "trace_digest", digest);
        }
    }
}
