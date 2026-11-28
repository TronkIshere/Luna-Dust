package lunadust.runtime;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lunadust.rules.CommandRandom;
import lunadust.rules.DungeonGenerator.Cell;
import lunadust.rules.DungeonGenerator.Direction;
import lunadust.rules.DungeonGenerator.Kind;
import lunadust.rules.DungeonGenerator.Layout;
import lunadust.rules.DungeonGenerator.Room;
import lunadust.rules.Exploration;

/** Local Sanctuary routes built from the Canto I authored boss fights and regional spawn tables. */
record CantoExpeditions(RankedEncounterContent ranked, CantoExpeditionGrammar grammar, int version) {
    CantoExpeditions(RankedEncounterContent ranked, CantoExpeditionGrammar grammar) {
        this(ranked, grammar, grammar == null ? 1 : grammar.version());
    }
    private static final String PACK = "content/cantos/canto_01";
    private static final String PATROL = "canto1:patrol";
    private static final Map<String, String> TEMPLATES = Map.of(
            "canto1:root_mother", "boss_ossuary_well",
            "canto1:moonwatch_beast", "boss_moonwatch",
            "canto1:tide_eye_matriarch", "boss_tide_matriarch",
            "canto1:tidewarden", "boss_tidewarden_grotto");
    static final List<String> ROUTES = List.of("expedition", "canto1:root_mother", "canto1:moonwatch_beast",
            "canto1:tide_eye_matriarch", "canto1:tidewarden");

    static CantoExpeditions load(Path root) throws IOException {
        return load(root, Integer.getInteger("lunadust.review.cantoLayout",
                Boolean.getBoolean("lunadust.review.cantoWorld") ? 3 : 1));
    }

    static CantoExpeditions load(Path root, int version) throws IOException {
        if (!Files.isRegularFile(root.resolve(PACK + "/manifest.json"))) return null;
        var ranked = RankedEncounterContent.withCanto1(root, PACK + "/classes.json");
        for (String boss : TEMPLATES.keySet()) {
            var row = ranked.encounters().get(boss);
            if (row == null || !row.enemies().getFirst().equals(boss)) {
                throw new IllegalArgumentException("Canto I route needs its boss as the lead foe: " + boss);
            }
        }
        // The review grammar is opt-in until its content and recovery migration are accepted.
        var grammar = switch (version) {
            case 1, 4 -> null;
            case 2 -> CantoExpeditionGrammar.load(root.resolve(PACK + "/expedition_grammar.json"));
            case 3 -> CantoExpeditionGrammar.load(root.resolve(PACK + "/expedition_grammar_v3.json"));
            default -> throw new IllegalArgumentException("Unknown Canto I layout version " + version);
        };
        if (grammar != null && grammar.version() != version) {
            throw new IllegalArgumentException("Canto I layout file has an unexpected version");
        }
        return new CantoExpeditions(ranked, grammar, version);
    }

    Route route(String id, String tier, int seed) {
        var encounter = ranked.encounters().get(id);
        String region = ranked.enemies().get(id).region();
        var pool = ranked.spawnTables().get(region).get(tier);
        String patrol = pool.get(new CommandRandom(seed ^ 0x5AD2C01, 1).below(pool.size()));
        var generated = version == 4 ? new CantoDungeon(region, id, seed) : null;
        var layout = generated != null ? generated.build(TEMPLATES.get(id))
                : grammar == null ? legacyLayout(id) : grammar.generate(region, TEMPLATES.get(id), seed);
        var features = new HashMap<String, Exploration.Feature>();
        if (grammar != null) features.putAll(grammar.features(region));
        if (generated != null) features.putAll(generated.features());
        features.put("room-1", new Exploration.Encounter(id, false, 0));
        features.put("room-4", new Exploration.Encounter(PATROL, true, 0));
        return new Route(id, layout, version == 4 ? Math.min(100, encounter.light() + 9) : encounter.light(), Map.copyOf(features),
                Map.of(id, encounter.enemies(), PATROL, List.of(patrol)), version);
    }

    private static Layout legacyLayout(String id) {
        return new Layout("room-0", "room-2", "room-3", Map.of(
                "room-0", new Room("room-0", new Cell(0, 0), Kind.ENTRY, "hall",
                        Map.of(Direction.NORTH, "room-4", Direction.EAST, "room-1")),
                "room-1", new Room("room-1", new Cell(1, 0), Kind.PASSAGE, TEMPLATES.get(id),
                        Map.of(Direction.WEST, "room-0", Direction.EAST, "room-2")),
                "room-2", new Room("room-2", new Cell(2, 0), Kind.OBJECTIVE, "marker_shrine",
                        Map.of(Direction.WEST, "room-1", Direction.EAST, "room-3")),
                "room-3", new Room("room-3", new Cell(3, 0), Kind.EXTRACTION, "hall",
                        Map.of(Direction.WEST, "room-2")),
                "room-4", new Room("room-4", new Cell(0, -1), Kind.PASSAGE, "crypt",
                        Map.of(Direction.SOUTH, "room-0"))));
    }

    record Route(String boss, Layout layout, int light, Map<String, Exploration.Feature> features,
                 Map<String, List<String>> formations, int version) {}
}
