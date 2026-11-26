package lunadust.rules;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/**
 * Canto I enemy and boss mechanics (#288) on top of the shared skill model. Every action they add is planned as an
 * intent, so it is telegraphed: scheduled skills, phase tells and repeated strikes are committed at round planning.
 */
public record EnemyCombat(Map<String, SkillRules> skillRules, Map<String, UnitRules> unitRules,
                          Map<String, List<RankedBattle.Unit>> spawns) {
    public static final SkillRules NO_RULES = new SkillRules(false, 0, 0, "", 0, false, false, -1);
    public static final EnemyCombat EMPTY = new EnemyCombat(Map.of(), Map.of(), Map.of());
    public enum Heart { MIRROR, CYCLE }

    public EnemyCombat {
        skillRules = ordered(skillRules);
        unitRules = ordered(unitRules);
        var copies = new TreeMap<String, List<RankedBattle.Unit>>();
        spawns.forEach((skill, units) -> copies.put(Objects.requireNonNull(skill), List.copyOf(units)));
        spawns = Collections.unmodifiableMap(copies);
    }

    /**
     * {@code repeat}: commit the last action again while it is legal (the Repeater). {@code guardedStun}: the actor is
     * stunned for that many turns when its chosen target is Guarded. {@code healPerBlighted}: extra self-healing per
     * Blighted opponent. {@code summon}: the enemy type it calls into a free rank. {@code every}: the skill is only and
     * always planned on rounds divisible by it. {@code toFront}: the target is dragged to rank 1. {@code lowestHp}:
     * only the lowest-HP legal targets. {@code heart}: the Tidewarden heart tier (0 Calm .. 3 Fraying) it needs, or -1.
     */
    public record SkillRules(boolean repeat, int guardedStun, int healPerBlighted, String summon, int every,
                             boolean toFront, boolean lowestHp, int heart) {
        public SkillRules {
            Objects.requireNonNull(summon);
            if (guardedStun < 0 || guardedStun > 3 || healPerBlighted < 0 || healPerBlighted > 100
                    || every < 0 || every > 10 || heart < -1 || heart > 3) {
                throw new IllegalArgumentException("Enemy skill rule out of range");
            }
        }
    }

    /** A boss phase starts when HP falls to {@code hpPercent} after its {@code tell} skill resolved (telegraphed). */
    public record Phase(int hpPercent, String tell, List<String> skills, Integer protection, List<String> flee,
                        Heart heart) {
        public Phase {
            skills = List.copyOf(skills);
            flee = List.copyOf(flee);
            Objects.requireNonNull(tell);
            if (hpPercent < 0 || hpPercent > 100 || skills.isEmpty()) throw new IllegalArgumentException("Invalid boss phase");
        }
    }

    /** Phases in order (the first has no tell) and whether bright light sharpens it (the Moonwatch Beast). */
    public record UnitRules(List<Phase> phases, boolean lightHunter) {
        public UnitRules {
            phases = List.copyOf(phases);
            for (int i = 1; i < phases.size(); i++) {
                if (phases.get(i).tell().isEmpty() || phases.get(i).hpPercent() >= phases.get(i - 1).hpPercent()) {
                    throw new IllegalArgumentException("Later boss phases need a tell and a lower HP threshold");
                }
            }
        }

        /** The unit's skill list in phase {@code index}: its skills plus the tell of the next phase. */
        public List<String> skillsAt(int index) {
            var skills = new java.util.ArrayList<>(phases.get(index).skills());
            if (index + 1 < phases.size()) skills.add(phases.get(index + 1).tell());
            return List.copyOf(skills);
        }

        int phaseOf(RankedBattle.Unit unit) {
            for (int i = phases.size() - 1; i >= 0; i--) if (skillsAt(i).equals(unit.skills())) return i;
            return 0;
        }
    }

    SkillRules rules(String skillId) { return skillRules.getOrDefault(skillId, NO_RULES); }
    UnitRules unit(String unitId) { return unitRules.get(unitId); }
    boolean isEmpty() { return skillRules.isEmpty() && unitRules.isEmpty() && spawns.isEmpty(); }

    /** Every skill this file refers to, for the battle's unknown-skill check. */
    Set<String> referencedSkills() {
        var ids = new java.util.TreeSet<>(skillRules.keySet());
        ids.addAll(spawns.keySet());
        unitRules.values().forEach(rules -> rules.phases().forEach(phase -> {
            ids.addAll(phase.skills());
            if (!phase.tell().isEmpty()) ids.add(phase.tell());
        }));
        spawns.values().forEach(units -> units.forEach(unit -> ids.addAll(unit.skills())));
        return ids;
    }

    boolean isTell(String skillId) {
        return unitRules.values().stream().anyMatch(rules -> rules.phases().stream().anyMatch(p -> p.tell().equals(skillId)));
    }

    private static <T> Map<String, T> ordered(Map<String, T> values) {
        var copy = new TreeMap<String, T>();
        values.forEach((key, value) -> copy.put(Objects.requireNonNull(key), Objects.requireNonNull(value)));
        return Collections.unmodifiableMap(copy);
    }
}
