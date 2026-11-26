package lunadust.runtime;

import lunadust.content.ContentJson;
import lunadust.content.EnemyAiProfiles;
import lunadust.rules.CharacterRules;
import lunadust.rules.EnemyAi;
import lunadust.rules.RankedBattle;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Local combat scenarios used before the expedition route is connected. */
record RankedEncounterContent(CharacterRules recruits, List<RankedBattle.Skill> skills, RankedBattle.Item bandage,
                              int bandages, int retreatStress, Map<String, Encounter> encounters,
                              Map<String, Enemy> enemies) {
    private static final Set<Integer> RANKS = Set.of(1, 2, 3, 4);
    record Enemy(RankedBattle.Unit unit, EnemyAi.Profile profile) {}
    record Encounter(int light, boolean sealed, List<String> enemies) {}

    static RankedEncounterContent load(Path root) throws IOException { return load(root, null); }

    /** {@code classes}, relative to {@code root}, swaps in the Canto I classes for the simulator (#105). */
    static RankedEncounterContent load(Path root, String classes) throws IOException {
        Path content = root.resolve("content/p3");
        var recruits = classes == null ? CharacterRules.load(content.resolve("characters.json"))
                : CharacterRules.load(content.resolve("characters.json"), root.resolve(classes));
        var profiles = EnemyAiProfiles.load(content.resolve("enemy_ai.json"));
        var data = object(ContentJson.read(Files.readString(content.resolve("ranked_encounters.json"))));
        if (!"p3-ranked-demo-v1".equals(data.get("format"))) {
            throw new IllegalArgumentException("Unknown ranked encounter format");
        }
        var skills = new ArrayList<>(recruits.combatSkills());
        var skillRows = object(data.get("skills"));
        skillRows.forEach((id, raw) -> {
            var row = object(raw);
            var roll = row.containsKey("roll") ? numbers(row.get("roll")) : List.of(0, 0);
            var effects = row.containsKey("guard") ? List.of(new RankedBattle.Effect(RankedBattle.Status.GUARD,
                    100, number(row.get("guard")), 0)) : List.<RankedBattle.Effect>of();
            skills.add(new RankedBattle.Skill(text(id), token(RankedBattle.Kind.class, row.get("kind")),
                    token(RankedBattle.Target.class, row.get("target")), RANKS, RANKS,
                    number(row.get("accuracy")), 0, number(row.get("percent")),
                    roll.getFirst(), roll.getLast(), 0, effects,
                    Boolean.TRUE.equals(row.get("push")) ? RankedBattle.Displacement.PUSH : RankedBattle.Displacement.NONE));
        });
        var enemies = new TreeMap<String, Enemy>();
        object(data.get("enemies")).forEach((id, raw) -> {
            var row = object(raw);
            String type = text(id);
            var stats = new RankedBattle.Stats(number(row.get("class_hp")), 1, 10, 10, 10, 10, 10, 10,
                    number(row.get("speed")), 0, 3, 0, number(row.get("protection")), 0, Map.of());
            var damage = numbers(row.get("damage"));
            var ids = ids(row.get("skills"));
            if (!skillRows.keySet().containsAll(ids)) throw new IllegalArgumentException("Unknown enemy skill: " + type);
            var unit = new RankedBattle.Unit("foe_" + type, number(row.get("size")), stats,
                    damage.getFirst(), damage.getLast(), ids, stats.maxHp(), List.of());
            var profile = profiles.get(token(EnemyAi.Archetype.class, row.get("archetype")));
            enemies.put(type, new Enemy(unit, profile));
        });
        var encounters = new TreeMap<String, Encounter>();
        object(data.get("encounters")).forEach((id, raw) -> {
            var row = object(raw);
            var ids = ids(row.get("enemies"));
            int light = number(row.get("light"));
            if (ids.isEmpty() || Set.copyOf(ids).size() != ids.size() || !enemies.keySet().containsAll(ids)
                    || ids.stream().mapToInt(key -> enemies.get(key).unit().size()).sum() > 4
                    || light < 0 || light > 100 || !(row.get("sealed") instanceof Boolean sealed)) {
                throw new IllegalArgumentException("Invalid enemy formation: " + id);
            }
            encounters.put(text(id), new Encounter(light, sealed, ids));
        });
        int bandages = number(data.get("bandages"));
        int stress = number(data.get("retreat_stress"));
        if (encounters.isEmpty() || bandages < 0 || bandages > 16 || stress < 0 || stress > 100) {
            throw new IllegalArgumentException("Invalid ranked encounter settings");
        }
        var bandage = new RankedBattle.Item("bandage", RankedBattle.Target.ALLY,
                number(data.get("bandage_hp")), List.of(RankedBattle.Status.BLEED));
        return new RankedEncounterContent(recruits, List.copyOf(skills), bandage, bandages, stress,
                Map.copyOf(encounters), Map.copyOf(enemies));
    }

    private static Map<?, ?> object(Object value) {
        if (value instanceof Map<?, ?> row) return row;
        throw new IllegalArgumentException("Expected a ranked encounter object");
    }
    private static String text(Object value) {
        if (value instanceof String id && id.matches("[a-z][a-z0-9_]{0,63}")) return id;
        throw new IllegalArgumentException("Invalid ranked encounter identifier: " + value);
    }
    private static int number(Object value) {
        if (!(value instanceof Long number) || number < 0 || number > 1000) {
            throw new IllegalArgumentException("Expected a ranked encounter number between 0 and 1000");
        }
        return number.intValue();
    }
    private static List<Integer> numbers(Object value) {
        if (!(value instanceof List<?> pair) || pair.size() != 2) {
            throw new IllegalArgumentException("Expected two ranked encounter numbers");
        }
        return pair.stream().map(RankedEncounterContent::number).toList();
    }
    private static List<String> ids(Object value) {
        if (!(value instanceof List<?> list)) throw new IllegalArgumentException("Expected ranked encounter identifiers");
        return list.stream().map(RankedEncounterContent::text).toList();
    }
    private static <T extends Enum<T>> T token(Class<T> type, Object value) {
        return Enum.valueOf(type, text(value).toUpperCase(Locale.ROOT));
    }
}
