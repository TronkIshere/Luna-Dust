package lunadust.runtime;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Map;
import lunadust.content.ContentJson;
import lunadust.rules.Exploration;
import lunadust.wire.WireContract;
import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import lunadust.rules.DungeonGenerator.Direction;

public final class CantoExpeditionGrammarTest {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        var legacy = CantoExpeditions.load(root);
        var grammar = CantoExpeditionGrammar.load(root.resolve("content/cantos/canto_01/expedition_grammar.json"));
        var review = new CantoExpeditions(legacy.ranked(), grammar);
        for (String boss : CantoExpeditions.ROUTES.subList(1, 5)) {
            boolean coastal = legacy.ranked().enemies().get(boss).region().equals("tidecaves");
            var layouts = new HashSet<>();
            for (int seed : List.of(Integer.MIN_VALUE, -1, 0, 1, 2, 3, 11, 23, Integer.MAX_VALUE)) {
                var old = legacy.route(boss, "easy", seed);
                var route = review.route(boss, "easy", seed);
                var layout = route.layout();
                layouts.add(layout);
                require(old.layout().rooms().size() == 5 && layout.rooms().size() == (coastal ? 10 : 9),
                        "review must expand only the opted-in routes");
                require(route.equals(review.route(boss, "easy", seed)), "same seed regenerates the route");
                require(old.formations().equals(route.formations()) && old.features().equals(route.features()),
                        "topology seed stream must preserve encounter and room IDs");
                require(layout.rooms().get("room-1").template().equals(old.layout().rooms().get("room-1").template())
                        && layout.rooms().get("room-1").exits().keySet().equals(Set.of(Direction.WEST, Direction.EAST)),
                        "four set pieces must retain the arena template and sockets");
                int edgeCount = layout.rooms().values().stream().mapToInt(room -> room.exits().size()).sum() / 2;
                require(edgeCount == layout.rooms().size() - (coastal ? 0 : 1), "Ruins tree, Tidecaves loop");
                layout.rooms().values().forEach(room -> room.exits().forEach((direction, target) -> {
                    var other = layout.rooms().get(target);
                    require(other.cell().equals(room.cell().step(direction))
                            && room.id().equals(other.exits().get(direction.opposite())),
                            "reciprocal cardinal sockets");
                }));
            }
            require(layouts.size() == 2, "seed set should cover both elevation-independent reflections");
        }
        var shifting = CantoExpeditions.load(root, 3);
        for (String boss : CantoExpeditions.ROUTES.subList(1, 5)) {
            var locations = new HashSet<>();
            var materials = new HashSet<String>();
            for (int seed = -32; seed < 32; seed++) {
                var route = shifting.route(boss, "easy", seed);
                require(route.equals(shifting.route(boss, "easy", seed)), "v3 repeats across same seed and version");
                locations.add(route.layout().rooms().get("room-8").cell());
                materials.add(route.layout().rooms().get("room-5").template());
                require(route.version() == 3 && route.features().get("room-5") instanceof Exploration.AuthoredEvent
                        && route.features().get("room-6") instanceof Exploration.Camp
                        && route.features().get("room-7") instanceof Exploration.Trap
                        && route.features().get("room-8") instanceof Exploration.Treasure,
                        "features belong to their authored roles");
            }
            require(locations.size() > 2 && materials.size() == 2, "v3 has independent spatial and material variants");
        }
        checkReplays(root);
        System.out.println("PASS Canto I grammar: v2 stable, v3 layout/material/roles across 256 cases, v1/v2/v3 replays");
    }

    private static void checkReplays(Path root) throws Exception {
        var wire = new WireContract(root.resolve("contracts/v2/schema.json"));
        var roster = RankedEncounterContent.load(root);
        var modifier = new WorldModifier("review_test", 1, 4);
        for (int version : List.of(1, 2, 3)) {
            var content = CantoExpeditions.load(root, version);
            var traces = new ArrayList<Map<String, Object>>();
            var authority = new ExpeditionSessions(ExpeditionContent.load(root, roster),
                    new RankedSessions(roster, wire, () -> 23, ignored -> {}), wire, () -> modifier,
                    () -> 23, traces::add, new LocalSettlement(null), content);
            var route = content.route("canto1:root_mother", "easy", 23);
            var nextId = version == 1 ? "room-1" : "room-5";
            var exit = route.layout().exitsByRoom().get("room-0").entrySet().stream()
                    .filter(link -> link.getValue().equals(nextId)).findFirst().orElseThrow().getKey();
            var commands = List.of(
                    Map.of("type", "start_run", "scenario_id", route.boss(), "party_roles",
                            List.of("knight", "rogue", "barber_surgeon", "dustreader")),
                    Map.of("type", "move", "exit_id", exit),
                    Map.of("type", "desperate_retreat"));
            for (int revision = 0; revision < commands.size(); revision++) {
                var result = authority.reply(Map.of("type", "command_request", "session_id", "layout-review",
                        "versions", RankedSessions.VERSIONS, "request_id", "r-" + revision,
                        "idempotency_key", "c-" + revision, "expected_revision", revision, "command", commands.get(revision)));
                require("command_result".equals(result.get("type")), "authoritative walk at v" + version + ": " + result);
            }
            require(traces.size() == 1, "exactly one settled trace");
            var path = Files.createTempFile("luna-layout-replay-", ".json");
            try {
                Files.writeString(path, ContentJson.write(traces.getFirst()));
                ExpeditionSessions.replay(root, path);
                if (version == 2) {
                    var old = new HashMap<>(traces.getFirst());
                    old.remove("layout_version");
                    Files.writeString(path, ContentJson.write(old));
                    ExpeditionSessions.replay(root, path);
                }
            } finally {
                Files.delete(path);
            }
        }
    }

    private static void require(boolean pass, String message) {
        if (!pass) throw new AssertionError(message);
    }
}
