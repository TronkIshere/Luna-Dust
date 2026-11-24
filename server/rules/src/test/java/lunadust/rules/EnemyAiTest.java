package lunadust.rules;

import lunadust.content.EnemyAiProfiles;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static lunadust.rules.EnemyAi.Archetype.*;
import static lunadust.rules.EnemyAi.Family;
import static lunadust.rules.RankedBattle.*;

public final class EnemyAiTest {
    private static final Set<Integer> ANY = Set.of(1, 2, 3, 4);
    private static final Skill DAMAGE = skill("damage", Kind.STRENGTH, Target.OPPONENT, ANY, ANY, Displacement.NONE);
    private static final Skill GUARD = new Skill("guard", Kind.EFFECT, Target.ALLY, ANY, ANY,
        100, 0, 0, 0, 0, 0, List.of(new Effect(Status.GUARD, 90, 2, 0)), Displacement.NONE);
    private static final Skill HEAL = skill("heal", Kind.HEAL, Target.ALLY, ANY, ANY, Displacement.NONE);
    private static final Skill PUSH = skill("push", Kind.EFFECT, Target.OPPONENT, ANY, ANY, Displacement.PUSH);
    private static final Skill FRONT = skill("front", Kind.STRENGTH, Target.OPPONENT, Set.of(1), ANY, Displacement.NONE);
    private static final Skill CONTROL = skill("control", Kind.EFFECT, Target.OPPONENT, ANY, ANY, Displacement.NONE);
    private static final Skill STRESS = skill("stress", Kind.EFFECT, Target.OPPONENT, ANY, ANY, Displacement.NONE);
    private static final Skill AIM_SECOND = skill("aim_second", Kind.STRENGTH, Target.OPPONENT, ANY,
        Set.of(2), Displacement.NONE);
    private static final Skill AIM_FIRST = skill("aim_first", Kind.STRENGTH, Target.OPPONENT, Set.of(1),
        Set.of(1), Displacement.NONE);
    private static final Skill FOCUS_FIRST = skill("focus_first", Kind.STRENGTH, Target.OPPONENT, ANY,
        Set.of(1), Displacement.NONE);
    private static final Skill DAMAGE_REAR = skill("rear_damage", Kind.STRENGTH, Target.OPPONENT,
        Set.of(2), Set.of(1), Displacement.NONE);
    private static final Skill CONTROL_REAR = skill("rear_control", Kind.EFFECT, Target.OPPONENT,
        Set.of(2), Set.of(1), Displacement.NONE);
    private static final List<Skill> SKILLS = List.of(DAMAGE, GUARD, HEAL, PUSH, FRONT, CONTROL, STRESS, AIM_SECOND,
        AIM_FIRST, FOCUS_FIRST, DAMAGE_REAR, CONTROL_REAR);
    private static final Map<String, Family> FAMILIES = Map.of("stress", Family.STRESS);

    private final Map<EnemyAi.Archetype, EnemyAi.Profile> profiles;

    private EnemyAiTest(Map<EnemyAi.Archetype, EnemyAi.Profile> profiles) { this.profiles = profiles; }

    public static void main(String[] args) throws Exception {
        var tests = new EnemyAiTest(EnemyAiProfiles.load(Path.of(args[0])));
        tests.testArchetypePreferences();
        tests.testWeightedTopThreeAndReplay();
        tests.testRoundCommitmentAndFallback();
        tests.testCruelty();
        tests.testInvalidConfiguration();
        System.out.println("PASS Enemy AI archetypes, seeded top-three, intent fallback, and Canto I cruelty");
    }

    private void testArchetypePreferences() {
        var party = List.of(unit("front", 12, 200, 1, 10, 40, "front"),
            unit("second", 7, 100, 1, 10, 0), unit("back", 25, 90, 1, 10, 0),
            unit("broken", 25, 80, 1, 10, 0));
        var enemies = List.of(unit("actor", 30, 30, 1, 10, 0, "damage", "guard", "heal", "push", "stress", "control"),
            unit("boss", 29, 20, 1, 10, 0), unit("support", 7, 10, 1, 10, 0));
        var minds = Map.of("front", new EnemyAi.Mind(12, false), "second", new EnemyAi.Mind(85, false),
            "back", new EnemyAi.Mind(15, false), "broken", new EnemyAi.Mind(98, true));
        for (EnemyAi.Archetype archetype : EnemyAi.Archetype.values()) {
            var brain = brain(Map.of("actor", archetype, "boss", BOSS_CONTROLLER, "support", SUPPORT), minds);
            State state = begin(battle(brain), 1, party, enemies);
            var score = brain.bind(SKILLS);
            Fighter actor = state.fighter("actor");
            switch (archetype) {
                case AGGRESSIVE -> prefer(score, state, actor, choice("damage", "second"), choice("damage", "front"));
                case DEFENSIVE -> {
                    prefer(score, state, actor, choice("guard", "boss"), choice("guard", "actor"));
                    prefer(score, state, actor, choice("guard", "support"), choice("damage", "back"));
                }
                case SUPPORT -> prefer(score, state, actor, choice("heal", "support"), choice("heal", "boss"));
                case AMBUSHER -> prefer(score, state, actor, choice("damage", "back"), choice("damage", "front"));
                case MANIPULATOR -> prefer(score, state, actor, choice("push", "front"), choice("push", "second"));
                case STRESS_ATTACKER -> {
                    prefer(score, state, actor, choice("stress", "second"), choice("stress", "back"));
                    prefer(score, state, actor, choice("stress", "second"), choice("stress", "broken"));
                }
                case BOSS_CONTROLLER -> prefer(score, state, actor, choice("control", "back"), choice("damage", "back"));
            }
            System.out.println("PASS intended prototype target preference: " + archetype);
        }
    }

    private void testWeightedTopThreeAndReplay() {
        var brain = brain(Map.of("actor", AGGRESSIVE));
        var battle = battle(brain);
        var party = List.of(healthy("d", 200), healthy("c", 150), healthy("b", 100), healthy("a", 90));
        var enemies = List.of(healthy("actor", 20, "damage"));
        var seen = new HashSet<String>();
        for (int seed = 1; seed <= 256; seed++) {
            State state = begin(battle, seed, party, enemies);
            seen.add(state.pendingIntents().getFirst().action().targetId());
        }
        require(seen.equals(Set.of("a", "b", "c")), "Only the stable top three tied options are sampled: " + seen);
        var state = begin(battle, 2, List.of(unit("a", 7, 100, 1, 10, 0), healthy("b", 90), healthy("c", 90)),
            enemies);
        var planner = brain.bind(SKILLS);
        var actor = state.fighter("actor");
        var candidates = List.of(choice("damage", "a"), choice("damage", "b"), choice("damage", "c"));
        int a = planner.score(state, actor, candidates.get(0));
        int b = planner.score(state, actor, candidates.get(1));
        int c = planner.score(state, actor, candidates.get(2));
        require(a > b && b == c, "Weighted sampling fixture must have one unequal score");
        for (int seed = -500; seed < -1; seed++) {
            int roll = new CommandRandom(seed, 2).below(a + b + c);
            var expected = candidates.get(roll < a ? 0 : roll < a + b ? 1 : 2);
            require(planner.choose(state, actor, candidates.reversed(), new CommandRandom(seed, 2)).equals(expected),
                "Weighted picks follow the seeded score intervals even when inputs are reversed");
        }
        require(replay(battle, 72, party, enemies).equals(replay(battle(brain), 72, party, enemies)),
            "Independent battle/AI bindings replay exact intent resolution and state hashes");
        require(!replay(battle, 72, party, enemies).equals(replay(battle, -13, party, enemies)),
            "Seed changes the replay");
        var changedMind = battle(brain(Map.of("actor", AGGRESSIVE), Map.of("a", new EnemyAi.Mind(99, false))));
        require(changedMind.command(state, new Pass()) instanceof Rejected mismatch
            && mismatch.code().equals("rules_mismatch") && mismatch.state() == state, "Mind snapshot is pinned");
        System.out.println("PASS top-three weighting and ties across 755 seeded draws, deterministic replay and controls");
    }

    private void testRoundCommitmentAndFallback() {
        var brain = brain(Map.of("actor", AGGRESSIVE));
        var battle = battle(brain);
        var lead = healthy("lead", 200);
        var doomed = with(unit("doomed", 0, 150, 1, 0, 0), new Condition(Status.BLEED, "actor", 1, 3, 1));
        var fallback = healthy("fallback", 100);
        var enemies = List.of(healthy("actor", 20, "aim_second"));
        State start = begin(battle, 1, List.of(lead, doomed, fallback), enemies);
        require(start.pendingIntents().getFirst().action().equals(choice("aim_second", "doomed")),
            "The committed action and target are visible before their turn");
        Accepted first = accept(battle, start, new Pass());
        require(first.state().fighter("doomed").dead(), "Committed target dies from DOT before action");
        Accepted second = accept(battle, first.state(), new Pass());
        require(actions(second.events()).getFirst().get("target_id").equals("fallback")
            && actions(second.events()).getFirst().get("skill_id").equals("aim_second")
            && changedBeforeAttack(second.events(), "aim_second", "fallback"),
            "Fallback chooses the remaining legal target of the exact skill");
        State shortParty = begin(battle, 1, List.of(lead, doomed), enemies);
        Accepted cannot = accept(battle, shortParty, new Pass());
        require(cannot.state().fighter("doomed").dead() && actions(cannot.events()).isEmpty()
            && event(cannot.events(), "turn_skipped", "actor_id", "actor"),
            "After losing the only valid target, pass instead of using an invalid skill");

        var posing = battle(brain(Map.of("actor", BOSS_CONTROLLER, "wing", AGGRESSIVE)));
        State opening = begin(posing, 1, List.of(healthy("lead", 200, "push"), healthy("partner", 100)),
            List.of(healthy("actor", 30, "aim_first", "rear_damage", "rear_control"), healthy("wing", 20)));
        require(opening.pendingIntents().getFirst().action().equals(choice("aim_first", "lead")),
            "Initial legal skill and target are committed");
        Accepted movedActor = accept(posing, opening, choice("push", "actor"));
        require(movedActor.state().fighter("actor").rank() == 2, "The enemy was pushed out of its skill's rank");
        Accepted movedTarget = accept(posing, movedActor.state(), new Move("lead"));
        require(actions(movedTarget.events()).getFirst().get("skill_id").equals("rear_damage")
            && actions(movedTarget.events()).getFirst().get("target_id").equals("partner")
            && changedBeforeAttack(movedTarget.events(), "rear_damage", "partner"),
            "A displaced attacker and swapped target recompute the same Family, excluding high-priority control");
        System.out.println("PASS persistent intent, live target death/movement, exact and same-family fallback, and no-target pass");
    }

    private void testCruelty() {
        var single = brain(Map.of("actor", AGGRESSIVE));
        var one = battle(single);
        State exact = begin(one, 1, List.of(healthy("lead", 200), unit("dying", 0, 150, 1, 30, 0)),
            List.of(healthy("actor", 20, "aim_second")));
        int score = single.bind(SKILLS).score(exact, exact.fighter("actor"), choice("aim_second", "dying"));
        int weight = profiles.get(AGGRESSIVE).weights().get(Family.DAMAGE);
        require(score == weight * (65 + 960 / 3) * 95 / 2, "Last Breath multiplies utility by exactly 0.5");

        var brain = brain(Map.of("a", AGGRESSIVE, "b", AGGRESSIVE, "c", AGGRESSIVE));
        var battle = battle(brain);
        var enemies = List.of(healthy("a", 30, "aim_second"), healthy("b", 20, "aim_second"),
            healthy("c", 10, "aim_second"));
        var dying = unit("dying", 0, 200, 1, 30, 0);
        var friend = healthy("friend", 100);
        State opening = begin(battle, 1, List.of(friend, dying), enemies);
        require(opening.pendingIntents().size() == 1
            && opening.pendingIntents().getFirst().crueltyTargets().equals(List.of("dying")),
            "Only one round-start intent reserves the Last Breath target");
        State moving = begin(battle, 1, List.of(dying, friend), enemies);
        require(moving.pendingIntents().size() == 3 && moving.pendingIntents().stream()
            .allMatch(intent -> intent.action().targetId().equals("friend")),
            "Multiple enemies may commit to a healthy target");
        State swapped = accept(battle, moving, new Move("friend")).state();
        Accepted reselected = accept(battle, swapped, new Pass());
        require(actions(reselected.events()).size() == 1
            && actions(reselected.events()).getFirst().get("target_id").equals("dying")
            && event(reselected.events(), "turn_skipped", "actor_id", "b")
            && event(reselected.events(), "turn_skipped", "actor_id", "c"),
            "Re-picks may reserve a newly legal Last Breath target only once");
        require(reselected.state().round() == 2 && reselected.state().pendingIntents().size() == 1,
            "The cap renews in the next round");
        var guarded = with(friend, new Condition(Status.GUARD, "dying", 2, 0, 1));
        State protectedTarget = begin(battle, 1, List.of(dying, guarded), enemies);
        require(protectedTarget.pendingIntents().size() == 1
            && protectedTarget.pendingIntents().getFirst().action().targetId().equals("friend")
            && protectedTarget.pendingIntents().getFirst().crueltyTargets().equals(List.of("dying")),
            "Cruelty also checks a Last Breath guard receiving redirected attacks");

        var firstRankEnemies = List.of(healthy("a", 30, "focus_first"), healthy("b", 20, "focus_first"),
            healthy("c", 10, "focus_first"));
        State initiallyHealthy = begin(battle, 1, List.of(unit("dying", 1, 200, 1, 30, 0), friend), firstRankEnemies);
        require(initiallyHealthy.pendingIntents().size() == 3, "All three originally target a healthy unit");
        State afterLead = accept(battle, initiallyHealthy, new Pass()).state();
        Accepted newLastBreath = accept(battle, afterLead, new Pass());
        require(actions(newLastBreath.events()).size() == 2
            && event(newLastBreath.events(), "last_breath", "unit_id", "dying")
            && event(newLastBreath.events(), "turn_skipped", "actor_id", "c"),
            "An earlier wound that creates Last Breath allows one later focus and suppresses the third attack");
        System.out.println("PASS cruelty half-weight and cap on round-start, late Last Breath, re-picks, and Guard redirects");
    }

    private void testInvalidConfiguration() {
        expectIllegal(() -> new EnemyAi.Profile(AGGRESSIVE, Map.of(Family.DAMAGE, -1)), "weights");
        expectIllegal(() -> new EnemyAi.Profile(AGGRESSIVE, Map.of(Family.DAMAGE, 0)), "weights");
        expectIllegal(() -> new EnemyAi.Mind(101, false), "stress");
        expectIllegal(() -> battle(new EnemyAi(Map.of(), Map.of("missing_skill", Family.DAMAGE))), "unknown skill");
        expectIllegal(() -> begin(battle(brain(Map.of())), 1, List.of(healthy("a", 100)),
            List.of(healthy("actor", 10))), "Missing AI profile for enemy");
        var healOnly = new EnemyAi(Map.of("actor", new EnemyAi.Profile(SUPPORT, Map.of(Family.HEAL, 1))), Map.of());
        var configured = battle(healOnly);
        var start = begin(configured, 1, List.of(healthy("lead", 200)), List.of(healthy("actor", 20, "damage")));
        require(start.pendingIntents().isEmpty() && actions(accept(configured, start, new Pass()).events()).isEmpty(),
            "Zero-weight action families are disabled without a divide-by-zero or implicit attack");
        System.out.println("PASS admission rejects invalid weights, missing profiles, unknown overrides and invalid stress");
    }

    private EnemyAi brain(Map<String, EnemyAi.Archetype> roles) { return brain(roles, Map.of()); }

    private EnemyAi brain(Map<String, EnemyAi.Archetype> roles, Map<String, EnemyAi.Mind> minds) {
        var assigned = new java.util.TreeMap<String, EnemyAi.Profile>();
        roles.forEach((id, archetype) -> assigned.put(id, profiles.get(archetype)));
        return new EnemyAi(assigned, FAMILIES, minds);
    }

    private static List<Object> replay(RankedBattle battle, int seed, List<Unit> party, List<Unit> enemies) {
        Accepted current = battle.begin(seed, 0, "fixture", party, enemies, 70, 0, false, Opening.ADVANTAGE, Map.of());
        var trace = new ArrayList<Object>();
        for (int i = 0; i < 10 && current.state().outcome() == Outcome.ACTIVE; i++) {
            trace.add(current.state().hash());
            trace.add(current.state().pendingIntents());
            trace.add(current.events());
            current = accept(battle, current.state(), new Pass());
        }
        trace.add(current.events());
        trace.add(current.state().hash());
        return trace;
    }

    private static void prefer(EnemyAi.Planner ai, State state, Fighter actor, UseSkill favored, UseSkill alternative) {
        require(ai.score(state, actor, favored) > ai.score(state, actor, alternative),
            "Expected " + favored + " ranked above " + alternative);
    }

    private static RankedBattle battle(EnemyAi ai) { return new RankedBattle(SKILLS, List.of(), 5, ai); }

    private static State begin(RankedBattle battle, int seed, List<Unit> party, List<Unit> enemies) {
        return battle.begin(seed, 0, "fixture", party, enemies, 70, 0, false, Opening.ADVANTAGE, Map.of()).state();
    }

    private static Accepted accept(RankedBattle rules, State state, Action action) {
        Result result = rules.command(state, action);
        require(result instanceof Accepted, "Expected an accepted move from " + state.actorId() + ": " + action);
        return (Accepted) result;
    }

    private static Unit healthy(String id, int speed, String... skills) { return unit(id, 30, speed, 1, 10, 0, skills); }

    private static Unit unit(String id, int hp, int speed, int size, int vitality, int protection, String... skills) {
        var stats = new Stats(20, 1, vitality, 10, 10, 10, 10, 10, speed, 0, 0, 0, protection, 0, Map.of());
        return new Unit(id, size, stats, 10, 10, List.of(skills), hp, List.of());
    }

    private static Unit with(Unit unit, Condition condition) {
        return new Unit(unit.id(), unit.size(), unit.stats(), unit.weaponMin(), unit.weaponMax(), unit.skills(),
            unit.hp(), List.of(condition));
    }

    private static Skill skill(String id, Kind kind, Target target, Set<Integer> actorRanks, Set<Integer> targetRanks,
                               Displacement displacement) {
        return new Skill(id, kind, target, actorRanks, targetRanks, 100, 0, 100, 4, 4, 0, List.of(), displacement);
    }

    private static UseSkill choice(String skill, String target) { return new UseSkill(skill, target); }

    private static List<Map<String, Object>> actions(List<Map<String, Object>> events) {
        return events.stream().filter(event -> event.get("type").equals("action_resolved")).toList();
    }

    private static boolean changedBeforeAttack(List<Map<String, Object>> events, String skill, String target) {
        var expected = Map.of("type", "intent_changed", "enemy_id", "actor", "skill_id", skill, "target_id", target);
        int change = events.indexOf(expected);
        return change >= 0 && change < events.indexOf(actions(events).getFirst());
    }

    private static boolean event(List<Map<String, Object>> events, String type, String field, String value) {
        return events.stream().anyMatch(event -> type.equals(event.get("type")) && value.equals(event.get(field)));
    }

    private static void expectIllegal(Runnable call, String message) {
        try {
            call.run();
        } catch (IllegalArgumentException expected) {
            require(expected.getMessage().contains(message), "Unexpected error: " + expected.getMessage());
            return;
        }
        throw new AssertionError("Expected validation error: " + message);
    }

    private static void require(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
    }
}
