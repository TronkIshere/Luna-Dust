package lunadust.runtime;

import lunadust.content.ContentJson;
import lunadust.rules.CommandRandom;
import lunadust.rules.DungeonGenerator;
import lunadust.rules.Exploration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Authored encounters and interactions assigned to the generated graph at Embark. */
record ExpeditionContent(DungeonGenerator generator, int light, List<Exploration.PackItem> supplies,
                         Map<String, List<String>> encounters, Map<Integer, Exploration.Feature> route,
                         List<Exploration.Feature> sidePassages, Exploration.Feature hidden, Exploration.Feature sealed,
                         Map<String, Tier> tiers) {
    /** Expedition difficulty tiers in order (#235). An omitted tier is Easy, the unscaled base content. */
    static final List<String> TIERS = List.of("easy", "medium", "hard", "hell");

    /** How a character of a given level answers a tier offer. */
    enum Willingness { WILLING, AFRAID, REFUSES }

    /**
     * One difficulty tier: experience for each survivor, enemy level and damage bonus, enemy types added to each
     * encounter, and the level bands that refuse (below {@code refuseBelow} or from {@code refuseFrom}) or go afraid.
     */
    record Tier(String id, int xp, int enemyLevel, int damageBonus, Map<String, List<String>> added,
                int refuseBelow, int fearBelow, int refuseFrom) {
        Willingness willingness(int level) {
            if (level < refuseBelow || level >= refuseFrom) return Willingness.REFUSES;
            return level < fearBelow ? Willingness.AFRAID : Willingness.WILLING;
        }

        /** The refusal reason for an unwilling member: too inexperienced, or too proud for the tier. */
        String refusal(int level) { return level < refuseBelow ? "member_afraid" : "member_proud"; }
    }

    Tier tier(String id) { return tiers.get(id == null ? "easy" : id); }

    /** The base formation of an encounter plus the enemy types the tier adds. */
    List<String> enemies(String encounter, Tier tier) {
        var enemies = new ArrayList<>(encounters.get(encounter));
        enemies.addAll(tier.added().getOrDefault(encounter, List.of()));
        return List.copyOf(enemies);
    }

    private static final List<String> STARTER_SUPPLIES = List.of("ration", "bandage", "lantern_oil", "key", "tool");

    static ExpeditionContent load(Path root, RankedEncounterContent ranked) throws IOException {
        Path directory = root.resolve("content/p3");
        var generator = DungeonGenerator.load(directory.resolve("dungeon_chunks.json"));
        var data = object(ContentJson.read(Files.readString(directory.resolve("expedition.json"))));
        if (!"p3-expedition-v1".equals(data.get("format"))) throw new IllegalArgumentException("Unknown expedition format");

        var supplies = new ArrayList<Exploration.PackItem>();
        var counts = object(data.get("supplies"));
        if (!Set.copyOf(STARTER_SUPPLIES).equals(counts.keySet())) throw new IllegalArgumentException("Invalid expedition supplies");
        for (String id : STARTER_SUPPLIES) {
            int count = number(counts.get(id), 0, Exploration.MAX_PACK_SLOTS);
            for (int i = 0; i < count; i++) supplies.add(new Exploration.PackItem(id, Exploration.ItemKind.SUPPLY));
        }
        if (supplies.size() > Exploration.MAX_PACK_SLOTS) throw new IllegalArgumentException("Overfull expedition stock");

        var encounters = new TreeMap<String, List<String>>();
        object(data.get("encounters")).forEach((key, value) -> {
            var enemies = list(value).stream().map(ExpeditionContent::id).toList();
            formation(ranked, enemies, key);
            encounters.put(id(key), enemies);
        });
        var tiers = new TreeMap<String, Tier>();
        var tierRows = object(data.get("tiers"));
        if (!Set.copyOf(TIERS).equals(tierRows.keySet())) throw new IllegalArgumentException("Expedition tiers must be " + TIERS);
        for (String id : TIERS) {
            var row = object(tierRows.get(id));
            var added = new TreeMap<String, List<String>>();
            object(row.get("added")).forEach((key, value) -> {
                if (!encounters.containsKey(key)) throw new IllegalArgumentException("Tier adds to unknown encounter: " + key);
                var extra = list(value).stream().map(ExpeditionContent::id).toList();
                var formation = new ArrayList<>(encounters.get(key));
                formation.addAll(extra);
                formation(ranked, formation, id + "." + key);
                added.put((String) key, extra);
            });
            int refuseBelow = number(row.get("refuse_below"), 1, 11);
            int fearBelow = number(row.get("fear_below"), refuseBelow, 11);
            int refuseFrom = number(row.get("refuse_from"), fearBelow, 11);
            tiers.put(id, new Tier(id, number(row.get("xp"), 0, 10), number(row.get("enemy_level"), 1, 10),
                    number(row.get("damage_bonus"), 0, 20), Map.copyOf(added), refuseBelow, fearBelow, refuseFrom));
        }

        var route = new TreeMap<Integer, Exploration.Feature>();
        object(data.get("route")).forEach((key, value) -> {
            if (!(key instanceof String position) || !position.matches("[1-5]")) {
                throw new IllegalArgumentException("Invalid prototype route position: " + key);
            }
            route.put(Integer.parseInt(position), feature(value, encounters));
        });
        if (route.values().stream().filter(Exploration.Encounter.class::isInstance).count() < 2) {
            throw new IllegalArgumentException("Expedition route requires two encounters");
        }
        var sides = list(data.get("side_passages")).stream().map(value -> feature(value, encounters)).toList();
        if (sides.isEmpty()) throw new IllegalArgumentException("Missing expedition side content");
        return new ExpeditionContent(generator, number(data.get("start_light"), 0, 100), List.copyOf(supplies),
                Map.copyOf(encounters), Map.copyOf(route), sides, feature(data.get("hidden"), encounters),
                feature(data.get("sealed"), encounters), Map.copyOf(tiers));
    }

    private static void formation(RankedEncounterContent ranked, List<String> enemies, Object key) {
        if (enemies.isEmpty() || Set.copyOf(enemies).size() != enemies.size() || !ranked.enemies().keySet().containsAll(enemies)
                || enemies.stream().mapToInt(enemy -> ranked.enemies().get(enemy).unit().size()).sum() > 4) {
            throw new IllegalArgumentException("Invalid expedition enemy formation: " + key);
        }
    }

    Map<String, Exploration.Feature> features(DungeonGenerator.Layout layout, int seed) {
        var main = mainRoute(layout);
        var features = new TreeMap<String, Exploration.Feature>();
        var random = new CommandRandom(seed ^ 0xD08C0A57, 1);
        for (var room : new TreeMap<>(layout.rooms()).values()) {
            if (room.kind() == DungeonGenerator.Kind.HIDDEN) features.put(room.id(), hidden);
            else if (room.kind() == DungeonGenerator.Kind.SEALED) features.put(room.id(), sealed);
            else if (!main.contains(room.id())) features.put(room.id(), sidePassages.get(random.below(sidePassages.size())));
        }
        route.forEach((position, feature) -> features.put(main.get(position), feature));
        return features;
    }

    private static List<String> mainRoute(DungeonGenerator.Layout layout) {
        var pending = new ArrayDeque<String>();
        var previous = new HashMap<String, String>();
        pending.add(layout.entry());
        previous.put(layout.entry(), null);
        while (!pending.isEmpty()) {
            String room = pending.removeFirst();
            if (room.equals(layout.extraction())) {
                var path = new ArrayList<String>();
                for (String step = room; step != null; step = previous.get(step)) path.add(step);
                Collections.reverse(path);
                return path;
            }
            for (String next : layout.rooms().get(room).exits().values()) {
                if (!previous.containsKey(next)) {
                    previous.put(next, room);
                    pending.add(next);
                }
            }
        }
        throw new IllegalStateException("Generated extraction is unreachable");
    }

    private static Exploration.Feature feature(Object value, Map<String, List<String>> encounters) {
        var row = object(value);
        return switch (id(row.get("type"))) {
            case "curio" -> new Exploration.Curio(id(row.get("supply")), number(row.get("modifier"), -100, 100), id(row.get("loot")));
            case "trap" -> new Exploration.Trap(number(row.get("modifier"), -100, 100), number(row.get("damage"), 1, 100),
                    number(row.get("stress"), 0, 100));
            case "encounter" -> {
                String key = id(row.get("id"));
                if (!encounters.containsKey(key) || !(row.get("avoidable") instanceof Boolean avoidable)) {
                    throw new IllegalArgumentException("Invalid expedition encounter: " + key);
                }
                yield new Exploration.Encounter(key, avoidable, number(row.get("modifier"), -100, 100));
            }
            case "treasure" -> new Exploration.Treasure(id(row.get("loot")));
            case "camp" -> new Exploration.Camp();
            case "authored_event" -> new Exploration.AuthoredEvent(id(row.get("id")), number(row.get("stress"), -100, 100));
            default -> throw new IllegalArgumentException("Unknown expedition feature: " + row.get("type"));
        };
    }

    private static Map<?, ?> object(Object value) {
        if (value instanceof Map<?, ?> row) return row;
        throw new IllegalArgumentException("Expected an expedition object");
    }

    private static List<?> list(Object value) {
        if (value instanceof List<?> row) return row;
        throw new IllegalArgumentException("Expected expedition rows");
    }

    private static String id(Object value) {
        if (value instanceof String id && id.matches("[a-z][a-z0-9_]{0,63}")) return id;
        throw new IllegalArgumentException("Invalid expedition identifier: " + value);
    }

    private static int number(Object value, int minimum, int maximum) {
        if (value instanceof Long number && number >= minimum && number <= maximum) return number.intValue();
        throw new IllegalArgumentException("Invalid expedition number: " + value);
    }
}
