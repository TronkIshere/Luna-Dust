package lunadust.runtime;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lunadust.rules.DungeonGenerator.Layout;
import lunadust.rules.Exploration;

public final class ProceduralDungeonTest {
    public static void main(String[] args) throws Exception {
        var root = Path.of(args[0]);
        var current = CantoExpeditions.load(root, ProceduralDungeon.VERSION);
        var travel = CantoExpeditions.load(root, CantoExpeditions.EXPLORE_AND_FIGHT);
        for (String route : CantoExpeditions.ROUTES.stream().filter(ProceduralDungeon::supports).toList()) {
            int version = DungeonRotation.authoredVersion(route);
            var authored = CantoExpeditions.load(root, version);
            var easy = current.route(route, "easy", 12, 0).layout();
            check(easy.equals(authored.route(route, "easy", 12, 0).layout()), "Easy changed: " + route);
            verifyDirectTravel(travel.route(route, "easy", 12, 0));
            verifyDirectTravel(travel.route(route, "medium", 12, 51));
            var floorPlans = new HashSet<>();
            var topology = new HashSet<>();
            int variants = DungeonRotation.count(route, ProceduralDungeon.VERSION);
            check(variants == 4096, variants);
            for (int variant = 0; variant < variants; variant++) {
                var layout = current.route(route, "medium", 11, variant).layout();
                var baseline = authored.route(route, "medium", 11, variant % DungeonRotation.count(route, version)).layout();
                verifyGates(layout, baseline);
                var entry = layout.rooms().get(layout.entry());
                check(floorPlans.add(ProceduralDungeon.plan(entry, variant, 0, Set.of("east")).get("rows")), "Repeated floor " + variant);
                var exits = Set.of("east");
                var medium = ProceduralDungeon.travelPlan(entry, variant, 0, exits, "medium");
                var hard = ProceduralDungeon.travelPlan(entry, variant, 0, exits, "hard");
                var shifting = ProceduralDungeon.travelPlan(entry, variant, 0, exits, "hell");
                var shifted = ProceduralDungeon.travelPlan(entry, variant, 1, exits, "hell");
                check(Set.of(medium.get("rows"), hard.get("rows"), shifting.get("rows"), shifted.get("rows")).size() == 4,
                        "Indistinguishable crossings " + variant);
                check(hard.equals(ProceduralDungeon.travelPlan(entry, variant, 1, exits, "hard")), "Hard moved mid-run");
                verifyPlan(hard);
                verifyPlan(shifting);
                verifyPlan(shifted);
                topology.add(layout.exitsByRoom());
                if (variant % 31 == 0) {
                    for (var room : layout.rooms().values()) {
                        if (!ProceduralDungeon.generated(room)) continue;
                        var doors = room.exits().keySet().stream().map(value -> value.name().toLowerCase(java.util.Locale.ROOT)).collect(Collectors.toSet());
                        verifyPlan(ProceduralDungeon.plan(room, variant, 0, doors));
                        verifyPlan(ProceduralDungeon.plan(room, variant, 37, doors));
                        for (String tier : List.of("medium", "hard", "hell")) {
                            var direct = ProceduralDungeon.travelPlan(room, variant, 37, doors, tier);
                            verifyPlan(direct);
                            check(((List<?>) direct.get("stations")).isEmpty(), "Unexpected puzzle in travel");
                        }
                    }
                }
            }
            var draws = new HashSet<Integer>();
            for (int ordinal = 0; ordinal < variants; ordinal++) {
                String tier = ordinal % 2 == 0 ? "medium" : "hard";
                check(draws.add(DungeonRotation.pick(route, tier, "qa", ordinal, 7, ProceduralDungeon.VERSION)), "Repeated draw " + ordinal);
            }
            check(topology.size() > 12, "No structural variation: " + route);
            var hell = current.route(route, "hell", 11, 0).layout();
            var fork = hell.exitsByRoom().get("gen_0_junction");
            check(ProceduralDungeon.shiftingPassage("gen_0_junction", fork, 0).get("north").equals("gen_0_north")
                    && ProceduralDungeon.shiftingPassage("gen_0_junction", fork, 1).get("east").equals("gen_0_east"), fork);
            System.out.println("PROCEDURAL PASS " + route + " / " + floorPlans.size() + " unique floors, " + topology.size() + " passage graphs, gated routes");
        }
    }

    private static void verifyDirectTravel(CantoExpeditions.Route route) {
        var layout = route.layout();
        check(route.features().values().stream().allMatch(feature -> feature instanceof Exploration.Encounter
                || feature instanceof Exploration.Treasure || feature instanceof Exploration.Camp), route.boss());
        var engine = new Exploration(layout, route.features(), Set.of(), true);
        var state = engine.start(12, 100, 1, List.of(new Exploration.Member("scout", 200, 200, 0, 10, 0)), List.of());
        var exits = layout.exitsByRoom();
        boolean beatBoss = false;
        while (!state.roomId().equals(layout.extraction())) {
            if (engine.availableActions(state).contains("approach")) {
                beatBoss |= route.boss().equals(engine.encounterId(state));
                state = accept(engine, state, new Exploration.Approach("scout", false));
                state = accept(engine, state, new Exploration.ResolveBattle(Exploration.BattleOutcome.VICTORY,
                        state.party(), state.light(), state.pack(), state.sequence() + 1));
            }
            var ahead = new ArrayDeque<>(List.of(state.objectiveDone() ? layout.extraction() : layout.objective()));
            var distances = new java.util.HashMap<String, Integer>();
            distances.put(ahead.getFirst(), 0);
            while (!ahead.isEmpty()) {
                var reached = ahead.removeFirst();
                exits.forEach((room, connections) -> {
                    if (connections.containsValue(reached) && !distances.containsKey(room)) {
                        distances.put(room, distances.get(reached) + 1);
                        ahead.addLast(room);
                    }
                });
            }
            int distance = distances.get(state.roomId());
            var exit = engine.visibleExits(state).entrySet().stream()
                    .filter(door -> distances.getOrDefault(door.getValue(), distance) < distance).findFirst().orElseThrow();
            state = accept(engine, state, new Exploration.Move(exit.getKey()));
        }
        check(beatBoss && state.objectiveDone() && accept(engine, state, new Exploration.Extract()).ending()
                == Exploration.Ending.FULL_EXTRACTION, "Cannot complete " + route.boss() + " through combat and exploration");
    }

    private static Exploration.State accept(Exploration engine, Exploration.State state, Exploration.Command command) {
        var outcome = engine.apply(state, command);
        check(outcome instanceof Exploration.Accepted, outcome);
        return ((Exploration.Accepted) outcome).state();
    }

    private static void verifyGates(Layout layout, Layout baseline) {
        check(layout.rooms().values().stream().map(room -> room.cell()).distinct().count() == layout.rooms().size(), "Overlapping chart cells");
        for (var room : baseline.rooms().values()) {
            var actual = layout.rooms().get(room.id());
            check(actual.exits().keySet().equals(room.exits().keySet()), room.id());
            for (var exit : room.exits().entrySet()) {
                var pending = new ArrayDeque<String>();
                var seen = new HashSet<String>();
                var landmarks = new HashSet<String>();
                pending.add(actual.exits().get(exit.getKey()));
                while (!pending.isEmpty()) {
                    String target = pending.removeFirst();
                    if (!target.startsWith("gen_")) landmarks.add(target);
                    else {
                        check(seen.add(target), "Loop inside a generated passage");
                        pending.addAll(layout.rooms().get(target).exits().values());
                    }
                }
                check(landmarks.equals(Set.of(exit.getValue())), "Generated passage bypassed " + exit.getValue());
            }
        }
    }

    private static void verifyPlan(Map<String, Object> plan) {
        var rows = ((List<?>) plan.get("rows")).stream().map(String.class::cast).toList();
        var doors = (Map<?, ?>) plan.get("doors");
        var spots = new ArrayList<Object>(doors.values());
        for (String key : List.of("stations", "relays", "resonators")) spots.addAll((List<?>) plan.get(key));
        spots.add(plan.get("foe"));

        var start = (List<?>) plan.get("spawn");
        var pending = new ArrayDeque<List<Integer>>();
        pending.add(List.of((int) start.get(0), (int) start.get(1)));
        var reached = new HashSet<List<Integer>>();
        while (!pending.isEmpty()) {
            var point = pending.removeFirst();
            int x = point.get(0), y = point.get(1);
            if (rows.get(y).charAt(x) != '.' || ((List<?>) plan.get("current")).contains(point) || !reached.add(point)) continue;
            pending.addAll(List.of(List.of(x + 1, y), List.of(x - 1, y), List.of(x, y + 1), List.of(x, y - 1)));
        }
        check(reached.containsAll(spots), "Spawn, exit or station is blocked when the current is active");
    }

    private static void check(boolean ok, Object detail) {
        if (!ok) throw new AssertionError(detail);
    }
}
