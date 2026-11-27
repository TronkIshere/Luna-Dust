package lunadust.runtime;

import lunadust.content.ContentJson;
import lunadust.content.EnemyAiProfiles;
import lunadust.rules.CharacterCombat;
import lunadust.rules.CharacterRules;
import lunadust.rules.EnemyAi;
import lunadust.rules.EnemyCombat;
import lunadust.rules.RankedBattle;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Local combat scenarios used before the expedition route is connected, optionally with the Canto I enemy roster
 * (#288). {@code enemyRules} holds the Canto I mechanics by skill ID and by enemy type; the p3 content has none.
 */
record RankedEncounterContent(CharacterRules recruits, List<RankedBattle.Skill> skills, RankedBattle.Item bandage,
                              int bandages, int retreatStress, Map<String, Encounter> encounters,
                              Map<String, Enemy> enemies, EnemyCombat enemyRules, Map<String, EnemyAi.Family> families,
                              Map<String, CharacterCombat.SkillRules> skillHooks,
                              Map<String, Map<String, List<String>>> spawnTables) {
    private static final Set<Integer> RANKS = Set.of(1, 2, 3, 4);
    private static final List<String> HEARTS = List.of("calm", "uneasy", "distressed", "fraying");
    private static final Set<String> ENEMY_SKILL_FIELDS = Set.of("repeat", "guarded_stun", "heal_per_blighted", "summon",
            "every", "to_front", "lowest_hp", "heart", "ai_family");
    record Enemy(RankedBattle.Unit unit, EnemyAi.Profile profile, String region, boolean boss) {}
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
        object(data.get("enemies")).forEach((id, raw) -> enemies.put(text(id),
                enemy(text(id), object(raw), skillRows.keySet(), profiles, ids(object(raw).get("skills")))));
        var encounters = new TreeMap<String, Encounter>();
        object(data.get("encounters")).forEach((id, raw) -> encounters.put(text(id), encounter(id, object(raw), enemies)));
        int bandages = number(data.get("bandages"));
        int stress = number(data.get("retreat_stress"));
        if (encounters.isEmpty() || bandages < 0 || bandages > 16 || stress < 0 || stress > 100) {
            throw new IllegalArgumentException("Invalid ranked encounter settings");
        }
        var bandage = new RankedBattle.Item("bandage", RankedBattle.Target.ALLY,
                number(data.get("bandage_hp")), List.of(RankedBattle.Status.BLEED));
        return new RankedEncounterContent(recruits, List.copyOf(skills), bandage, bandages, stress,
                Map.copyOf(encounters), Map.copyOf(enemies), EnemyCombat.EMPTY, Map.of(), Map.of(), Map.of());
    }

    /**
     * The p3 content plus the Canto I enemy pack file (#288): enemy skills in the characters.json skill format,
     * enemies in the p3 format with kind, region and boss phases, region and tier spawn tables and boss fights
     * (added to {@link #encounters()} under the boss ID).
     */
    static RankedEncounterContent withCanto1(Path root) throws IOException { return withCanto1(root, null); }

    static RankedEncounterContent withCanto1(Path root, String classes) throws IOException {
        var base = load(root, classes);
        var profiles = EnemyAiProfiles.load(root.resolve("content/p3/enemy_ai.json"));
        var data = object(ContentJson.read(Files.readString(root.resolve("content/cantos/canto_01/enemies.json"))));
        if (!"canto1-enemies-v1".equals(data.get("format"))
                || !data.keySet().equals(Set.of("format", "skills", "enemies", "spawn_tables", "boss_encounters"))) {
            throw new IllegalArgumentException("Expected canto1-enemies-v1 with skills, enemies, spawn tables and boss fights");
        }
        var skills = new ArrayList<>(base.skills());
        var hooks = new TreeMap<String, CharacterCombat.SkillRules>();
        var skillRules = new TreeMap<String, EnemyCombat.SkillRules>();
        var families = new TreeMap<String, EnemyAi.Family>();
        var known = new HashSet<String>();
        base.skills().forEach(skill -> known.add(skill.id()));
        for (Object raw : list(data.get("skills"))) {
            var row = object(raw);
            var core = new LinkedHashMap<Object, Object>(row);
            ENEMY_SKILL_FIELDS.forEach(core::remove);
            var skill = CharacterRules.readSkill(core, hooks);
            String id = canto(skill.id());
            if (!known.add(id)) throw new IllegalArgumentException("Duplicate enemy skill " + id);
            skills.add(skill);
            int heart = row.containsKey("heart") ? HEARTS.indexOf(row.get("heart")) : -1;
            if (row.containsKey("heart") && heart < 0) throw new IllegalArgumentException("Unknown heart state for " + id);
            var rules = new EnemyCombat.SkillRules(flag(row, "repeat"), optional(row, "guarded_stun"),
                    optional(row, "heal_per_blighted"), row.containsKey("summon") ? canto(row.get("summon")) : "",
                    optional(row, "every"), flag(row, "to_front"), flag(row, "lowest_hp"), heart);
            if (!rules.equals(EnemyCombat.NO_RULES)) skillRules.put(id, rules);
            if (row.containsKey("ai_family")) families.put(id, token(EnemyAi.Family.class, row.get("ai_family")));
        }
        var enemies = new TreeMap<>(base.enemies());
        var unitRules = new TreeMap<String, EnemyCombat.UnitRules>();
        for (Object raw : list(data.get("enemies"))) {
            var row = object(raw);
            String type = canto(row.get("id"));
            boolean boss = "boss".equals(row.get("kind"));
            if (!("canto1:enemy." + type.substring("canto1:".length()) + ".name").equals(row.get("name"))) {
                throw new IllegalArgumentException("An enemy names its string ID canto1:enemy.<type>.name: " + type);
            }
            if (!boss && !"enemy".equals(row.get("kind")) || enemies.containsKey(type)) {
                throw new IllegalArgumentException("Invalid or duplicate enemy: " + type);
            }
            List<String> start;
            if (boss) {
                var phases = new ArrayList<EnemyCombat.Phase>();
                for (Object entry : list(row.get("phases"))) {
                    var phase = object(entry);
                    boolean first = phases.isEmpty();
                    if (first == (phase.containsKey("tell") || phase.containsKey("at_hp_percent"))) {
                        throw new IllegalArgumentException("Only later boss phases have a tell and an HP threshold: " + type);
                    }
                    phases.add(new EnemyCombat.Phase(first ? 100 : number(phase.get("at_hp_percent")),
                            first ? "" : canto(phase.get("tell")), ids(phase.get("skills")),
                            phase.containsKey("protection") ? number(phase.get("protection")) : null,
                            phase.containsKey("flee") ? ids(phase.get("flee")) : List.of(),
                            phase.containsKey("heart") ? token(EnemyCombat.Heart.class, phase.get("heart")) : null));
                }
                if (phases.size() < 2) throw new IllegalArgumentException("A boss needs at least two phases: " + type);
                var rules = new EnemyCombat.UnitRules(phases, flag(row, "light_hunter"));
                unitRules.put(type, rules);
                start = rules.skillsAt(0);
            } else {
                if (row.containsKey("phases") || row.containsKey("light_hunter")) {
                    throw new IllegalArgumentException("Only bosses have phases: " + type);
                }
                start = ids(row.get("skills"));
            }
            var enemy = enemy(type, row, known, profiles, start);
            if (boss != (enemy.unit().size() == 2)) throw new IllegalArgumentException("Bosses, and only bosses, take two ranks");
            enemies.put(type, new Enemy(enemy.unit(), enemy.profile(), text(row.get("region")), boss));
        }
        for (var rules : unitRules.values()) {
            for (var phase : rules.phases()) {
                if (!known.containsAll(phase.skills()) || !phase.tell().isEmpty() && !known.contains(phase.tell())
                        || !enemies.keySet().containsAll(phase.flee())) {
                    throw new IllegalArgumentException("A boss phase references an unknown skill or enemy");
                }
            }
        }
        skillRules.forEach((id, rules) -> {
            if (!rules.summon().isEmpty() && (!enemies.containsKey(rules.summon()) || enemies.get(rules.summon()).boss())) {
                throw new IllegalArgumentException("A summon must call a known non-boss enemy: " + id);
            }
        });
        var tables = new TreeMap<String, Map<String, List<String>>>();
        object(data.get("spawn_tables")).forEach((region, raw) -> {
            var rows = object(raw);
            var tiers = ExpeditionContent.TIERS;
            if (!rows.keySet().equals(Set.copyOf(tiers))) throw new IllegalArgumentException("Spawn tiers must be " + tiers);
            var pools = new TreeMap<String, List<String>>();
            for (String tier : tiers) {
                var pool = ids(rows.get(tier));
                if (pool.isEmpty() || Set.copyOf(pool).size() != pool.size() || pool.stream().anyMatch(type ->
                        !enemies.containsKey(type) || enemies.get(type).boss() || !region.equals(enemies.get(type).region()))) {
                    throw new IllegalArgumentException("Invalid spawn table " + region + "." + tier);
                }
                pools.put(tier, pool);
            }
            tables.put(text(region), Map.copyOf(pools));
        });
        var encounters = new HashMap<>(base.encounters());
        object(data.get("boss_encounters")).forEach((id, raw) -> {
            String boss = canto(id);
            var encounter = encounter(boss, object(raw), enemies);
            if (!enemies.containsKey(boss) || !enemies.get(boss).boss() || !encounter.enemies().contains(boss)
                    || encounters.put(boss, encounter) != null) {
                throw new IllegalArgumentException("Invalid boss fight " + boss);
            }
        });
        Path triggers = root.resolve("content/cantos/canto_01/triggers.json");
        if (base.recruits().prologueFights() > 0 && Files.isRegularFile(triggers)) {
            var tutorial = object(ContentJson.read(Files.readString(triggers)));
            int number = 1;
            for (Object raw : (List<?>) tutorial.get("encounters")) {
                var row = object(raw);
                String id = canto(row.get("id"));
                var party = base.recruits().prologueParty(number).stream().map(RankedBattle.Unit::id).toList();
                var formation = ((List<?>) row.get("enemies")).stream().map(foe -> canto(object(foe).get("enemy"))).toList();
                if (!id.equals("canto1:prologue_battle_" + number) || !Set.copyOf(party).equals(Set.copyOf(ids(row.get("party"))))
                        || formation.isEmpty() || formation.stream().anyMatch(type -> !enemies.containsKey(type) || enemies.get(type).boss())
                        || !Boolean.TRUE.equals(row.get("no_loss")) || !Boolean.FALSE.equals(row.get("retreat"))
                        || encounters.put(id, new Encounter(65, true, formation)) != null) {
                    throw new IllegalArgumentException("Invalid tutorial encounter " + id);
                }
                number++;
            }
            if (number != base.recruits().prologueFights() + 1) throw new IllegalArgumentException("Incomplete tutorial encounters");
        }
        // D-37: 4-5 enemy types and 2 two-rank bosses per region; every type spawns, every boss has its fight.
        for (var region : tables.keySet()) {
            var types = enemies.entrySet().stream().filter(entry -> region.equals(entry.getValue().region())).toList();
            long pooled = tables.get(region).values().stream().flatMap(List::stream).distinct().count();
            var bosses = types.stream().filter(entry -> entry.getValue().boss()).map(Map.Entry::getKey).toList();
            if (bosses.size() != 2 || pooled != types.size() - 2 || pooled < 4 || pooled > 5
                    || !encounters.keySet().containsAll(bosses)) {
                throw new IllegalArgumentException("Region " + region + " needs 4-5 spawnable types and 2 boss fights");
            }
        }
        if (enemies.values().stream().anyMatch(enemy -> !enemy.region().isEmpty() && !tables.containsKey(enemy.region()))) {
            throw new IllegalArgumentException("An enemy region has no spawn table");
        }
        return new RankedEncounterContent(base.recruits(), List.copyOf(skills), base.bandage(), base.bandages(),
                base.retreatStress(), Map.copyOf(encounters), Map.copyOf(enemies),
                new EnemyCombat(skillRules, unitRules, Map.of()), Map.copyOf(families), Map.copyOf(hooks), Map.copyOf(tables));
    }

    /** One enemy row in the p3 format; {@code skills} is its starting list (a boss: its first phase and next tell). */
    private static Enemy enemy(String type, Map<?, ?> row, Set<?> knownSkills,
                               Map<EnemyAi.Archetype, EnemyAi.Profile> profiles, List<String> skills) {
        var stats = new RankedBattle.Stats(number(row.get("class_hp")), 1, 10, 10, 10, 10, 10, 10,
                number(row.get("speed")), 0, 3, 0, number(row.get("protection")), 0, Map.of());
        var damage = numbers(row.get("damage"));
        if (!knownSkills.containsAll(skills)) throw new IllegalArgumentException("Unknown enemy skill: " + type);
        var unit = new RankedBattle.Unit("foe_" + type, number(row.get("size")), stats,
                damage.getFirst(), damage.getLast(), skills, stats.maxHp(), List.of());
        var profile = profiles.get(token(EnemyAi.Archetype.class, row.get("archetype")));
        return new Enemy(unit, profile, "", false);
    }

    private static Encounter encounter(Object id, Map<?, ?> row, Map<String, Enemy> enemies) {
        var ids = ids(row.get("enemies"));
        int light = number(row.get("light"));
        // p3 formations name each type once; a Canto I boss fight may bring two of an escort (the Tidewarden's merfolk).
        boolean repeats = Set.copyOf(ids).size() != ids.size() && !String.valueOf(id).startsWith("canto1:");
        if (ids.isEmpty() || repeats || !enemies.keySet().containsAll(ids)
                || ids.stream().mapToInt(key -> enemies.get(key).unit().size()).sum() > 4
                || light < 0 || light > 100 || !(row.get("sealed") instanceof Boolean sealed)) {
            throw new IllegalArgumentException("Invalid enemy formation: " + id);
        }
        return new Encounter(light, sealed, ids);
    }

    private static Map<?, ?> object(Object value) {
        if (value instanceof Map<?, ?> row) return row;
        throw new IllegalArgumentException("Expected a ranked encounter object");
    }
    private static List<?> list(Object value) {
        if (value instanceof List<?> rows) return rows;
        throw new IllegalArgumentException("Expected a ranked encounter list");
    }
    /** A bare p3 ID or a namespaced pack ID such as {@code canto1:dust_root}. */
    private static String text(Object value) {
        if (value instanceof String id && id.matches("([a-z][a-z0-9_]{0,31}:)?[a-z][a-z0-9_]{0,63}")) return id;
        throw new IllegalArgumentException("Invalid ranked encounter identifier: " + value);
    }
    private static String canto(Object value) {
        String id = text(value);
        if (!id.startsWith("canto1:")) throw new IllegalArgumentException("Expected a canto1: ID: " + id);
        return id;
    }
    private static boolean flag(Map<?, ?> row, String key) {
        if (!row.containsKey(key)) return false;
        if (row.get(key) instanceof Boolean flag) return flag;
        throw new IllegalArgumentException("Expected true or false for " + key);
    }
    private static int optional(Map<?, ?> row, String key) {
        return row.containsKey(key) ? number(row.get(key)) : 0;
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
