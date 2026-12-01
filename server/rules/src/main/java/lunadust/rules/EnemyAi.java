package lunadust.rules;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

import static lunadust.rules.RankedBattle.*;

/** Data-driven Canto I intent planner. Scores and reservations stay in the rules process. */
public final class EnemyAi {
    public enum Archetype { AGGRESSIVE, DEFENSIVE, SUPPORT, AMBUSHER, MANIPULATOR, STRESS_ATTACKER, BOSS_CONTROLLER }
    public enum Family { DAMAGE, GUARD, TAUNT, HEAL, BUFF, CLEANSE, DISPLACE, STRESS, CONTROL }

    public record Profile(Archetype archetype, Map<Family, Integer> weights) {
        public Profile {
            Objects.requireNonNull(archetype);
            var ordered = new EnumMap<Family, Integer>(Family.class);
            ordered.putAll(weights);
            if (ordered.values().stream().anyMatch(weight -> weight == null || weight < 0 || weight > 1000)
                    || ordered.values().stream().noneMatch(weight -> weight > 0)) {
                throw new IllegalArgumentException("Enemy profile needs weights 0..1000 and one enabled action family");
            }
            weights = Collections.unmodifiableMap(ordered);
        }
    }

    /** An authority-owned, immutable reading at encounter start until the live stress subsystem is wired. */
    public record Mind(int stress, boolean broken) {
        public Mind {
            if (stress < 0 || stress > 100) throw new IllegalArgumentException("Enemy AI stress outside 0..100");
        }
    }

    private static final Mind CALM = new Mind(0, false);
    private static final Comparator<Scored> BEST_FIRST = Comparator.comparingInt(Scored::score).reversed()
            .thenComparing(value -> value.choice().skillId()).thenComparing(value -> value.choice().targetId());

    private final Map<String, Profile> profiles;
    private final Map<String, Family> overrides;
    private final Map<String, Mind> minds;
    private final String revision;

    public EnemyAi(Map<String, Profile> profiles, Map<String, Family> overrides) {
        this(profiles, overrides, Map.of());
    }

    public EnemyAi(Map<String, Profile> profiles, Map<String, Family> overrides, Map<String, Mind> minds) {
        this.profiles = ordered(profiles);
        this.overrides = ordered(overrides);
        this.minds = ordered(minds);
        revision = digest("enemy_ai_canto_i_v1\n" + this.profiles + "\n" + this.overrides + "\n" + this.minds);
    }

    String revision() { return revision; }

    Planner bind(List<Skill> skills) {
        var byId = new TreeMap<String, Skill>();
        for (Skill skill : skills) {
            if (byId.putIfAbsent(skill.id(), skill) != null) {
                throw new IllegalArgumentException("Duplicate enemy AI skill: " + skill.id());
            }
        }
        if (!byId.keySet().containsAll(overrides.keySet())) {
            throw new IllegalArgumentException("Enemy AI family override references an unknown skill");
        }
        return new Planner(Collections.unmodifiableMap(byId));
    }

    final class Planner implements IntentPlanner {
        private final Map<String, Skill> skills;

        Planner(Map<String, Skill> skills) { this.skills = skills; }

        @Override
        public void validateEnemy(Unit enemy) { profile(enemy.id()); }

        @Override
        public UseSkill choose(State state, Fighter enemy, List<UseSkill> choices, CommandRandom random) {
            var top = choices.stream().map(choice -> new Scored(choice, score(state, enemy, choice)))
                    .filter(value -> value.score() > 0).sorted(BEST_FIRST).limit(3).toList();
            if (top.isEmpty()) return null;
            int roll = random.below(top.stream().mapToInt(Scored::score).sum());
            for (Scored choice : top) {
                if (roll < choice.score()) return choice.choice();
                roll -= choice.score();
            }
            throw new IllegalStateException("Weighted enemy selection exceeded the available scores");
        }

        @Override
        public UseSkill retarget(State state, Fighter enemy, List<UseSkill> choices, CommandRandom random) {
            return choose(state, enemy, choices, random);
        }

        @Override
        public boolean sameActionFamily(String committedSkillId, String alternativeSkillId) {
            return familyOf(skills.get(committedSkillId)) == familyOf(skills.get(alternativeSkillId));
        }

        @Override
        public List<String> crueltyTargets(State state, Fighter enemy, UseSkill choice) {
            Skill skill = skills.get(choice.skillId());
            if (skill.target() != Target.OPPONENT) return List.of();
            Fighter declared = state.fighter(choice.targetId());
            Fighter effective = defended(state, enemy, skill, declared);
            var dying = new ArrayList<String>(2);
            if (declared.lastBreath()) dying.add(declared.id());
            if (!effective.id().equals(declared.id()) && effective.lastBreath()) dying.add(effective.id());
            return dying;
        }

        int score(State state, Fighter enemy, UseSkill choice) {
            Skill skill = skills.get(choice.skillId());
            Family family = familyOf(skill);
            Profile profile = profile(enemy.id());
            int weight = profile.weights().getOrDefault(family, 0);
            if (weight == 0) return 0;
            Fighter declared = state.fighter(choice.targetId());
            Fighter effective = defended(state, enemy, skill, declared);
            int value = targetValue(state, enemy, effective, skill, family, profile.archetype());
            int score = weight * value * feasibility(state, enemy, effective, skill);
            return crueltyTargets(state, enemy, choice).isEmpty() ? score : Math.max(1, score / 2);
        }

        private Family familyOf(Skill skill) {
            return overrides.getOrDefault(skill.id(), family(skill));
        }

        private int targetValue(State state, Fighter enemy, Fighter target, Skill skill,
                                Family family, Archetype archetype) {
            boolean opponent = target.side() != enemy.side();
            int missingPercent = (target.maxHp() - target.hp()) * 100 / target.maxHp();
            return switch (archetype) {
                case AGGRESSIVE -> opponent ? damageValue(target) : 80;
                case DEFENSIVE -> opponent ? 90 : defensiveValue(enemy, target, family, missingPercent);
                case SUPPORT -> opponent ? 80 : supportValue(target, family, missingPercent);
                case AMBUSHER -> opponent ? backRankValue(target) * (state.round() == 1 ? 3 : 2) / 2 : 80;
                case MANIPULATOR -> opponent && family == Family.DISPLACE
                        ? displacementValue(state, target, skill.displacement()) : 85;
                case STRESS_ATTACKER -> opponent ? stressValue(target) : 80;
                case BOSS_CONTROLLER -> opponent ? backRankValue(target) / 2 + stressValue(target) / 2
                        : 100 + missingPercent;
            };
        }

        private int defensiveValue(Fighter enemy, Fighter target, Family family, int missingPercent) {
            if (family == Family.GUARD && target.id().equals(enemy.id())) return 30;
            int priority = switch (profile(target.id()).archetype()) {
                case BOSS_CONTROLLER -> 225;
                case SUPPORT -> 200;
                default -> 50;
            };
            int value = 100 + priority + missingPercent;
            if (family == Family.GUARD && target.condition(Status.GUARD) != null) return value / 4;
            return value;
        }

        private int displacementValue(State state, Fighter target, Displacement displacement) {
            if (displacement == Displacement.SHUFFLE) {
                int loss = 0;
                for (int rank = 1; rank + target.size() <= 5; rank++) {
                    loss = Math.max(loss, lostSkills(target, rank));
                }
                return 75 + 95 * Math.min(4, loss);
            }
            var team = state.living(target.side());
            int index = team.indexOf(target);
            int neighbor = index + (displacement == Displacement.PULL ? -1 : 1);
            if (displacement == Displacement.NONE || neighbor < 0 || neighbor >= team.size()) return 25;
            int nextRank = target.rank() + Integer.signum(neighbor - index) * team.get(neighbor).size();
            return 75 + 95 * Math.min(4, lostSkills(target, nextRank));
        }

        private int lostSkills(Fighter unit, int proposedRank) {
            int total = 0;
            for (String skillId : unit.unit().skills()) {
                Skill skill = skills.get(skillId);
                if (occupiesAllowedRank(unit, unit.rank(), skill) && !occupiesAllowedRank(unit, proposedRank, skill)) {
                    total++;
                }
            }
            return total;
        }
    }

    private Profile profile(String id) {
        Profile profile = profiles.get(id);
        if (profile == null) throw new IllegalArgumentException("Missing AI profile for enemy " + id);
        return profile;
    }

    private static int damageValue(Fighter target) {
        int exposed = 100 - Math.clamp(target.stats().protection(), 0, 60);
        int effectiveHp = (target.hp() * 100 + exposed - 1) / exposed;
        return 65 + 960 / (effectiveHp + 3);
    }

    private static int supportValue(Fighter target, Family family, int missingPercent) {
        return switch (family) {
            case HEAL -> missingPercent > 50 ? 225 + missingPercent * 2 : 12 + missingPercent;
            case CLEANSE -> target.conditions().stream().anyMatch(condition -> isHarmful(condition.status())) ? 250 : 18;
            default -> 90 + missingPercent;
        };
    }

    static boolean isHarmful(Status status) {
        return switch (status) {
            case BLEED, BLIGHT, STUN, MARK, WEAKEN, BLIND -> true;
            case GUARD, TAUNT, EMPOWER, WARD, REGEN, DULL, SHIM, HONED, FORGED_WEAPON, FORGED_ARMOR, FORGED_TRINKET, ANCHORED -> false;
        };
    }

    private static int backRankValue(Fighter target) {
        return 60 + 46 * (target.rank() + target.size() - 1);
    }

    private int stressValue(Fighter target) {
        Mind mind = minds.getOrDefault(target.id(), CALM);
        return mind.broken() ? 35 : 80 + mind.stress() * 4;
    }

    private static boolean occupiesAllowedRank(Fighter unit, int start, Skill skill) {
        return skill.actorRanks().contains(start) || unit.size() == 2 && skill.actorRanks().contains(start + 1);
    }

    private static int feasibility(State state, Fighter actor, Fighter target, Skill skill) {
        int hit = hit(state, actor, target, skill);
        if (skill.kind() != Kind.EFFECT) return hit;
        int bestEffectChance = skill.effects().stream().mapToInt(effect ->
                CombatMath.effectChance(effect.chance(), target.stats().resistance().getOrDefault(effect.status(), 0)))
                .max().orElse(100);
        return Math.max(1, hit * bestEffectChance / 100);
    }

    private static Family family(Skill skill) {
        if (skill.kind() == Kind.HEAL) return Family.HEAL;
        if (skill.displacement() != Displacement.NONE) return Family.DISPLACE;
        if (skill.effects().stream().anyMatch(effect -> effect.status() == Status.GUARD)) return Family.GUARD;
        if (skill.effects().stream().anyMatch(effect -> effect.status() == Status.TAUNT)) return Family.TAUNT;
        if (skill.kind() != Kind.EFFECT) return Family.DAMAGE;
        return skill.target() == Target.OPPONENT ? Family.CONTROL : Family.BUFF;
    }

    private static <T> Map<String, T> ordered(Map<String, T> entries) {
        var stable = new TreeMap<String, T>();
        entries.forEach((key, value) -> stable.put(Objects.requireNonNull(key), Objects.requireNonNull(value)));
        return Collections.unmodifiableMap(stable);
    }

    private record Scored(UseSkill choice, int score) {}
}
