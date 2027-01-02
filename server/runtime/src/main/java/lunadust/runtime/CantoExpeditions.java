package lunadust.runtime;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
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
    static final int EXPLORE_AND_FIGHT = 13;
    /** #521: the boss and the patrols grow with the difficulty tier. Older runs keep the foes they met. */
    static final int BOSS_TIERS = 14;
    /** #519: a Calm party can still the Tidewarden instead of killing it. */
    static final int STILLED = 15;
    private static final String PACK = "content/cantos/canto_01";
    private static final String PATROL = "canto1:patrol";
    private static final String RUINS_SCOUT = "canto1:quest_ruins";
    private static final String RUINS_WELL = "canto1:quest_ruins_well";
    private static final Map<String, String> TEMPLATES = Map.of(
            "canto1:root_mother", "boss_ossuary_well",
            "canto1:moonwatch_beast", "boss_moonwatch",
            "canto1:tide_eye_matriarch", "boss_tide_matriarch",
            "canto1:tidewarden", "boss_tidewarden_grotto");
    static final List<String> ROUTES = List.of("expedition", "canto1:root_mother", "canto1:moonwatch_beast",
            "canto1:tide_eye_matriarch", "canto1:tidewarden");

    static CantoExpeditions load(Path root) throws IOException {
        return load(root, Integer.getInteger("lunadust.review.cantoLayout",
                Boolean.getBoolean("lunadust.review.cantoWorld") ? 3 : STILLED));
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
            case 1, 4, 5, 6, 7, OssuaryDungeon.VERSION, DungeonRotation.VERSION, RiptideDungeon.VERSION, TidewardenDungeon.VERSION, ProceduralDungeon.VERSION, EXPLORE_AND_FIGHT, BOSS_TIERS, STILLED -> null;
            case 2 -> CantoExpeditionGrammar.load(root.resolve(PACK + "/expedition_grammar.json"));
            case 3 -> CantoExpeditionGrammar.load(root.resolve(PACK + "/expedition_grammar_v3.json"));
            default -> throw new IllegalArgumentException("Unknown Canto I layout version " + version);
        };
        if (grammar != null && grammar.version() != version) {
            throw new IllegalArgumentException("Canto I layout file has an unexpected version");
        }
        return new CantoExpeditions(ranked, grammar, version);
    }

    List<String> soloRoutes() {
        return version >= 4 ? Stream.concat(ROUTES.stream(), Stream.of(RUINS_SCOUT, RUINS_WELL)).toList() : ROUTES;
    }

    Route route(String id, String tier, int seed) {
        return route(id, tier, seed, null);
    }

    Route route(String id, String tier, int seed, Integer variant) {
        if (version >= DungeonRotation.VERSION && variant == null) {
            variant = "easy".equals(tier) ? 0 : Integer.remainderUnsigned(seed, DungeonRotation.count(id, version));
        }
        if (version >= EXPLORE_AND_FIGHT && (ProceduralDungeon.supports(id) || RUINS_SCOUT.equals(id))) {
            var base = new CantoExpeditions(ranked, null, ProceduralDungeon.VERSION).route(id, tier, seed, variant);
            var features = new HashMap<String, Exploration.Feature>();
            base.features().forEach((room, feature) -> {
                if (feature instanceof Exploration.Curio curio) features.put(room, new Exploration.Treasure(curio.loot()));
                else if (!(feature instanceof Exploration.Trap) && !(feature instanceof Exploration.AuthoredEvent)) features.put(room, feature);
            });
            return new Route(base.boss(), base.layout(), base.light(), Map.copyOf(features), version < BOSS_TIERS || RUINS_WELL.equals(id) ? base.formations()
                    : largerPatrols(base, tier, seed), version);
        }
        if (version >= ProceduralDungeon.VERSION && ProceduralDungeon.supports(id)) {
            int authored = DungeonRotation.authoredVersion(id);
            var base = new CantoExpeditions(ranked, null, authored)
                    .route(id, tier, seed, variant % DungeonRotation.count(id, authored));
            return "easy".equals(tier) ? base : ProceduralDungeon.extend(base, variant, "hell".equals(tier));
        }
        boolean scout = RUINS_SCOUT.equals(id);
        boolean well = RUINS_WELL.equals(id);
        String boss = scout || well ? "canto1:root_mother" : id;
        var encounter = ranked.encounters().get(boss);
        String region = ranked.enemies().get(boss).region();
        var pool = ranked.spawnTables().get(region).get(tier);
        String patrol = pool.get(new CommandRandom(seed ^ 0x5AD2C01, 1).below(pool.size()));
        if (version >= 5 && boss.equals(OssuaryDungeon.BOSS) && !scout) {
            return OssuaryDungeon.route(Math.min(100, encounter.light() + 9), encounter.enemies(),
                    well ? "canto1:lamp_keeper" : patrol, Math.min(version, DungeonRotation.VERSION), tier, variant == null ? seed : variant);
        }
        if (version >= DungeonRotation.VERSION && boss.equals(MoonwatchDungeon.BOSS)) {
            return MoonwatchDungeon.route(Math.min(100, encounter.light() + 9), encounter.enemies(), patrol, tier,
                    variant);
        }
        if (version >= RiptideDungeon.VERSION && boss.equals(RiptideDungeon.BOSS)) {
            return RiptideDungeon.route(Math.min(100, encounter.light() + 9), encounter.enemies(), patrol, tier, variant);
        }
        if (version >= TidewardenDungeon.VERSION && boss.equals(TidewardenDungeon.BOSS)) {
            return TidewardenDungeon.route(Math.min(100, encounter.light() + 9), encounter.enemies(), patrol, tier, variant);
        }
        int routeVersion = version >= DungeonRotation.VERSION ? DungeonRotation.VERSION : Math.min(version, 4);
        var generated = routeVersion >= 4 ? new CantoDungeon(region, boss, variant == null ? seed : variant) : null;
        var layout = generated != null ? generated.build(scout ? "canto1:ruin_gallery" : TEMPLATES.get(boss))
                : grammar == null ? legacyLayout(boss) : grammar.generate(region, TEMPLATES.get(boss), seed);
        var features = new HashMap<String, Exploration.Feature>();
        if (grammar != null) features.putAll(grammar.features(region));
        if (generated != null) features.putAll(generated.features());
        int light = routeVersion >= 4 ? Math.min(100, encounter.light() + 9) : encounter.light();
        if (scout) {
            // The first Ruins survey uses the existing V4 rooms but predates the Ossuary confrontation.
            features.remove("room-5");
            return new Route(id, layout, light, Map.copyOf(features), Map.of(), routeVersion);
        }
        features.put("room-1", new Exploration.Encounter(boss, false, 0));
        features.put(well ? "room-11" : "room-4", new Exploration.Encounter(PATROL, !well, 0));
        return new Route(boss, layout, light, Map.copyOf(features),
                Map.of(boss, encounter.enemies(), PATROL, List.of(well ? "canto1:lamp_keeper" : patrol)), routeVersion);
    }

    /** #521: a patrol grows with the tier. Its first foe is the one this seed always drew. */
    private Map<String, List<String>> largerPatrols(Route base, String tier, int seed) {
        var formations = new HashMap<>(base.formations());
        formations.computeIfPresent(PATROL, (key, drawn) -> {
            var pool = ranked.spawnTables().get(ranked.enemies().get(base.boss()).region()).get(tier);
            var random = new CommandRandom(seed ^ 0x3C7A521, 1);
            int size = DungeonTier.patrol(base.boss(), tier, random.below(100));
            var foes = new ArrayList<>(drawn);
            while (foes.size() < size) foes.add(pool.get(random.below(pool.size())));
            return List.copyOf(foes);
        });
        return Map.copyOf(formations);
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
