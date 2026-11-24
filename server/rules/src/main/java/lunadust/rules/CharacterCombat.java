package lunadust.rules;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/** Character-specific combat modifiers and private handoff signals for expedition authority. */
public record CharacterCombat(Map<String, Perks> fighterPerks, Map<String, SkillRules> skillRules) {
    public enum Requirement { ANY, LAST_BREATH_ADJACENT }
    public enum Hook { ACTOR_STRESS, TARGET_STRESS, REVEAL_INTENT, AMPUTATE_SCAR, ACTOR_HP,
        OATH_BOUND, OATH_WARD_PROTECTED, OATH_WARD_DIED }

    public static final Perks NO_PERKS = new Perks(false, false, "");
    public static final SkillRules NO_RULES = new SkillRules(Requirement.ANY, List.of(), 0, List.of());
    static final CharacterCombat EMPTY = new CharacterCombat(Map.of(), Map.of());

    public CharacterCombat {
        fighterPerks = ordered(fighterPerks);
        skillRules = ordered(skillRules);
    }

    public record Perks(boolean opportunist, boolean fieldSurgery, String oathWardId) {
        public Perks { Objects.requireNonNull(oathWardId); }
    }

    public record SkillRules(Requirement requirement, List<RankedBattle.Status> clears, int healPercent,
                             List<Effect> effects) {
        public SkillRules {
            Objects.requireNonNull(requirement);
            clears = List.copyOf(clears);
            effects = List.copyOf(effects);
            if (healPercent < 0 || healPercent > 100) throw new IllegalArgumentException("Skill heal percent outside 0..100");
        }
    }

    public record Effect(Hook kind, int amount) {
        public Effect {
            Objects.requireNonNull(kind);
            if (kind == Hook.OATH_BOUND || kind == Hook.OATH_WARD_PROTECTED || kind == Hook.OATH_WARD_DIED
                    || amount < -100 || amount > 100 || kind == Hook.ACTOR_HP && amount > 0) {
                throw new IllegalArgumentException("Invalid character skill hook " + kind);
            }
        }
    }

    public record Signal(Hook kind, String actorId, String targetId, int amount) {}

    Perks perks(String id) { return fighterPerks.getOrDefault(id, NO_PERKS); }
    SkillRules rules(String id) { return skillRules.getOrDefault(id, NO_RULES); }
    boolean isEmpty() { return fighterPerks.isEmpty() && skillRules.isEmpty(); }

    private static <T> Map<String, T> ordered(Map<String, T> values) {
        var copy = new TreeMap<String, T>();
        values.forEach((key, value) -> copy.put(Objects.requireNonNull(key), Objects.requireNonNull(value)));
        return Collections.unmodifiableMap(copy);
    }
}
