package lunadust.rules;

import lunadust.wire.WireContract;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static lunadust.rules.RankedBattle.*;

public final class RankedBattleTest {
    private static final Set<Integer> ANY = Set.of(1, 2, 3, 4);
    private static final Stats NORMAL = stats(10, 10, 10, 10, 10, 0);
    private static final Stats FAST = stats(10, 10, 10, 10, 200, 0);
    private static final Stats FRAIL = stats(0, 10, 10, 10, 10, 90);
    private static final Stats LOW_RESIST = stats(0, 10, 10, 10, 10, 0);
    private static final Map<String, Integer> DEFAULT_STOCK = Map.of("bandage", 1);
    private static final Skill STRIKE = skill("strike", Kind.STRENGTH, Target.OPPONENT);
    private static final Skill CLAW = skill("claw", Kind.STRENGTH, Target.OPPONENT);
    private static final Skill HEX = skill("hex", Kind.MAGIC, Target.OPPONENT);
    private static final Skill MEND = skill("mend", Kind.HEAL, Target.SELF);
    private static final Skill FRONT = new Skill("front", Kind.STRENGTH, Target.OPPONENT,
            Set.of(1), Set.of(1), 80, 0, 100, 4, 4, 0, List.of(), Displacement.NONE);
    private static final Skill CUT = new Skill("cut", Kind.DEXTERITY, Target.OPPONENT,
            ANY, ANY, 100, 0, 100, 4, 4, 50, List.of(), Displacement.NONE);
    private static final Skill CONTROL = new Skill("control", Kind.EFFECT, Target.OPPONENT,
            ANY, ANY, 100, 0, 0, 0, 0, 0,
            List.of(new Effect(Status.STUN, 95, 1, 0), new Effect(Status.BLEED, 95, 1, 3)),
            Displacement.NONE);
    private static final Skill PUSH = displaced("push", Displacement.PUSH);
    private static final Skill PULL = displaced("pull", Displacement.PULL);
    private static final Skill SHUFFLE = displaced("shuffle", Displacement.SHUFFLE);
    private static final Skill RALLY = new Skill("rally", Kind.EFFECT, Target.SELF,
            ANY, ANY, 100, 0, 0, 0, 0, 0, List.of(new Effect(Status.TAUNT, 95, 1, 0)), Displacement.NONE);
    private static final List<Skill> SKILLS = List.of(STRIKE, CLAW, HEX, MEND, FRONT, CUT, CONTROL, PUSH, PULL,
            SHUFFLE, RALLY);
    private static final List<Item> ITEMS = List.of(new Item("bandage", Target.ALLY, 5,
            List.of(Status.BLEED, Status.BLIND)));
    private static final int RETREAT_STRESS = 5; // Prototype fixture value; the expedition supplies its tuning.
    private static final RankedBattle BATTLE = new RankedBattle(SKILLS, ITEMS, RETREAT_STRESS);

    public static void main(String[] args) throws Exception {
        testMoondewAndTonics();
        testMathAndFailures();
        testIntentCommitmentAndRefresh();
        testRoundPlanAndLastBreathStress();
        var contract = new WireContract(Path.of(args[1]));
        var expected = new TreeMap<String, String>();
        for (String row : Files.readAllLines(Path.of(args[0]))) {
            if (!row.startsWith("#") && !row.isBlank()) {
                String name = row.split("\t", 2)[0];
                require(expected.put(name, row) == null, "Duplicate golden " + name);
            }
        }
        var scenarios = scenarios();
        require(scenarios.size() >= 10 && expected.size() == scenarios.size(), "Missing fixed golden scenarios");
        for (Scenario scenario : scenarios) {
            Trace first = replay(scenario, contract);
            require(first.equals(replay(scenario, contract)), "Different replay for " + scenario.name());
            require(first.row(scenario).equals(expected.get(scenario.name())),
                    "Golden differs for " + scenario.name() + ": " + first.row(scenario));
            System.out.printf("PASS %s seed=%d commands=%d ordered_events=%d hash=%s%n", scenario.name(),
                    scenario.seed(), scenario.actions().size(), first.eventCount(), first.finalHash());
        }
        System.out.printf("PASS %d fixed ranked combat goldens with v2 requests and real emitted events%n", scenarios.size());
    }

    private static void testMoondewAndTonics() {
        var party = List.of(unit("scout", 1, FAST, 1, "strike"));
        var enemy = List.of(unit("watcher", NORMAL));
        var stock = Map.of(ForgeSupplies.RAW, 2, ForgeSupplies.MOON_TONIC, 1);
        var opened = BATTLE.begin(17, 0, "forge_test", party, enemy, 60, 0, false, Opening.ADVANTAGE, stock).state();
        var inhale = new UseItem(ForgeSupplies.RAW, "scout");
        var healed = accept(opened, inhale).state();
        require(healed.fighter("scout").hp() == 4 && healed.actorId().equals(opened.actorId())
                && healed.turnIndex() == opened.turnIndex() && healed.round() == opened.round()
                && healed.items().get(ForgeSupplies.RAW) == 1, "Raw Moondew restores three HP without advancing the turn");
        require(BATTLE.command(healed, inhale) instanceof Rejected, "Only one raw dose per turn");
        var tonic = accept(healed, new UseItem(ForgeSupplies.MOON_TONIC, "scout")).state();
        require(tonic.round() == 2 && tonic.fighter("scout").hp() == 11
                && tonic.items().get(ForgeSupplies.MOON_TONIC) == 0, "Tonic uses a turn, giving four plus three HP");
        var tick = accept(tonic, new Pass()).state();
        require(tick.fighter("scout").hp() == 14, "Tonic's second tick gives three HP");
        var next = accept(tick, new Pass()).state();
        require(next.fighter("scout").hp() == 14 && next.fighter("scout").condition(Status.REGEN) == null,
                "Recovery has exactly two ticks");
        require(BATTLE.options(next).itemTargets().containsKey(ForgeSupplies.RAW), "Raw Moondew becomes usable again next turn");
        System.out.println("PASS free Moondew, per-turn limit and delayed tonic recovery");
    }

    private static List<Scenario> scenarios() {
        var scripted = new ArrayList<>(List.of(
            new Scenario("formation", 1, Opening.ADVANTAGE, false, 0,
                List.of(unit("giant", 2, FAST, 24, "front"), unit("deputy", NORMAL)),
                List.of(unit("large", 2, NORMAL, 24), unit("rear", NORMAL)),
                List.of(new Move("deputy")), (start, end, trace) -> {
                    require(start.fighter("giant").rank() == 1 && start.fighter("deputy").rank() == 3
                        && start.fighter("rear").rank() == 3, "Two-slot formations on each side");
                    require(BATTLE.preview(start, "front", "rear") == null, "Rear target is rank-gated");
                    require(end.fighter("deputy").rank() == 1 && end.fighter("giant").rank() == 2,
                        "Adjacent swap exchanges both complete footprints");
                    require(end.actorId().equals("deputy"), "Adjacency does not reorder initiative");
                }),
            new Scenario("advantage", 2, Opening.ADVANTAGE, false, 0,
                List.of(unit("scout", NORMAL)), List.of(unit("watcher", FAST, "claw")),
                List.of(new Pass()), (start, end, trace) -> {
                    require(start.order().equals(List.of("scout", "watcher")), "Advantage prioritizes party");
                    require(end.round() == 2 && end.order().equals(List.of("watcher", "scout")),
                        "Later rounds use initiative rather than opening priority");
                }),
            new Scenario("surprised", 3, Opening.SURPRISED, false, 0,
                List.of(unit("scout", FAST)), List.of(unit("watcher", NORMAL, "claw")),
                List.of(new Pass()), (start, end, trace) -> {
                    require(start.order().equals(List.of("watcher", "scout")), "Surprise prioritizes enemies");
                    require(end.round() == 2 && end.order().equals(List.of("scout", "watcher")),
                        "Surprise expires after round one");
                    require(events(trace, "action_resolved").getFirst().get("actor_id").equals("watcher"),
                        "Automatic enemy resolves its committed skill before the first player command");
                }),
            new Scenario("death_compaction", 1, Opening.ADVANTAGE, false, 0,
                List.of(unit("scout", FAST, "strike")),
                List.of(unit("fallen", 1, FRAIL, 0, "claw"), unit("large", 2, NORMAL, 20), unit("rear", NORMAL)),
                List.of(new UseSkill("strike", "fallen")), (start, end, trace) -> {
                    require(end.fighter("fallen").dead() && end.fighter("large").rank() == 1
                        && end.fighter("rear").rank() == 3, "Death compacts ranks without splitting a large unit");
                    require(events(trace, "action_resolved").size() == 1 && count(trace, "rank_changed") == 2,
                        "A killed unit never executes its committed turn");
                }),
            new Scenario("magic_and_heal", 7, Opening.ADVANTAGE, false, 0,
                List.of(unit("seer", 1, FAST, 0, "mend", "hex")), List.of(unit("watcher", NORMAL)),
                List.of(new UseSkill("mend", "seer"), new UseSkill("hex", "watcher")), (start, end, trace) -> {
                    require(start.fighter("seer").lastBreath() && end.fighter("seer").hp() == 4
                        && count(trace, "last_breath_ended") == 1, "Healing exits Last Breath");
                    require(end.fighter("watcher").hp() < start.fighter("watcher").hp(), "Magic inflicts damage");
                }),
            new Scenario("mark_weaken_blind", 1, Opening.ADVANTAGE, false, 0,
                List.of(with(unit("scout", stats(10, 10, 14, 10, 200, 0), "cut"),
                    condition(Status.WEAKEN, "watcher", 1, 25), condition(Status.BLIND, "watcher", 2, 25))),
                List.of(with(unit("watcher", stats(10, 10, 10, 10, 10, 25)),
                    condition(Status.MARK, "scout", 2, 0))),
                List.of(new UseSkill("cut", "watcher")), (start, end, trace) -> {
                    require(BATTLE.preview(start, "cut", "watcher").hitPercent() == 79, "Blind affects preview");
                    require(end.fighter("watcher").maxHp() - end.fighter("watcher").hp() == 9,
                        "DEX roll, Mark synergy, Weaken and rounded Protection combine in order");
                    require(end.fighter("scout").condition(Status.WEAKEN) == null, "Weaken expires after use turn");
                }),
            new Scenario("dot_death", 1, Opening.ADVANTAGE, false, 0,
                List.of(unit("scout", FAST)),
                List.of(with(unit("watcher", 1, LOW_RESIST, 0, "claw"), condition(Status.BLIGHT, "scout", 1, 2)),
                    unit("backup", NORMAL)),
                List.of(new Pass()), (start, end, trace) -> {
                    require(end.fighter("watcher").dead() && end.fighter("backup").rank() == 1,
                        "Blight at zero HP checks deathblow and compacts the remainder");
                    require(count(trace, "action_resolved") == 0 && count(trace, "last_breath") == 0,
                        "Already dying unit neither acts nor re-enters Last Breath");
                }),
            new Scenario("stun_and_bleed", 2, Opening.ADVANTAGE, false, 0,
                List.of(unit("scout", FAST, "control")), List.of(unit("watcher", NORMAL, "claw")),
                List.of(new UseSkill("control", "watcher")), (start, end, trace) -> {
                    require(count(trace, "status_applied") == 2 && count(trace, "status_tick") == 2
                        && count(trace, "status_expired") == 2, "One-turn effects apply, trigger, and expire");
                    require(end.fighter("watcher").hp() == 27 && count(trace, "action_resolved") == 1,
                        "Bleed deals 3 damage and Stun skips the committed attack");
                }),
            new Scenario("guard_and_taunt", 1, Opening.ADVANTAGE, false, 0,
                List.of(unit("scout", FAST, "strike")),
                List.of(unit("shield", NORMAL), with(unit("lure", NORMAL),
                    condition(Status.GUARD, "shield", 2, 0), condition(Status.TAUNT, "lure", 2, 0))),
                List.of(new UseSkill("strike", "lure")), (start, end, trace) -> {
                    require(BATTLE.options(start).skillTargets().get("strike").equals(List.of("lure")),
                        "Taunt restricts legal opponent targets");
                    require(events(trace, "action_resolved").getFirst().get("target_id").equals("shield")
                        && end.fighter("lure").hp() == start.fighter("lure").hp(),
                        "Guard redirects the hit to the living ally");
                }),
            new Scenario("displacement", 1, Opening.ADVANTAGE, false, 0,
                List.of(unit("scout", FAST, "push", "pull", "shuffle")),
                List.of(unit("large", 2, NORMAL, 25), unit("second", NORMAL), unit("rear", NORMAL)),
                List.of(new UseSkill("push", "large"), new UseSkill("pull", "large"), new UseSkill("shuffle", "large")),
                (start, end, trace) -> {
                    var movement = events(trace, "rank_changed");
                    require(movement.size() >= 4 && movement.getFirst().get("unit_id").equals("second")
                        && movement.get(2).get("unit_id").equals("large"), "Push and pull preserve whole footprints");
                    coveredRanks(end.living(Side.ENEMY), 4);
                }),
            new Scenario("retreat_success", 6, Opening.ADVANTAGE, false, 0,
                List.of(unit("scout", FAST)), List.of(unit("watcher", NORMAL)),
                List.of(new Retreat()), (start, end, trace) -> {
                    require(BATTLE.options(start).retreatPercent() == 90 && end.outcome() == Outcome.RETREAT
                        && end.retreatStress() == RETREAT_STRESS, "Successful retreat applies pinned stress handoff");
                    require(events(trace, "retreat_resolved").getFirst().get("result").equals("escaped"),
                        "Retreat success emits a visible result");
                }),
            new Scenario("retreat_failure", 5, Opening.ADVANTAGE, false, -10,
                List.of(unit("scout", NORMAL)), List.of(unit("watcher", FAST, "claw")),
                List.of(new Retreat()), (start, end, trace) -> {
                    require(BATTLE.options(start).retreatPercent() == 10 && end.outcome() == Outcome.ACTIVE
                        && end.retreatStress() == 0, "Failed retreat ends the turn and remains in combat");
                    require(events(trace, "retreat_resolved").getFirst().get("result").equals("failed"),
                        "Retreat failure emits a visible result");
                }),
            new Scenario("item", 1, Opening.ADVANTAGE, true, 0,
                List.of(with(unit("scout", 1, FAST, 0), condition(Status.BLIND, "watcher", 2, 10))),
                List.of(unit("watcher", NORMAL)),
                List.of(new UseItem("bandage", "scout")), (start, end, trace) -> {
                    require(BATTLE.options(start).retreatPercent() == null, "Sealed room hides retreat");
                    require(end.fighter("scout").hp() == 5 && end.fighter("scout").condition(Status.BLIND) == null
                        && !BATTLE.options(end).itemTargets().containsKey("bandage"), "Item heals, cleanses, and depletes");
                })));
        for (int seed : List.of(2, 3, 4, 5, 6)) {
            scripted.add(new Scenario("victory_" + seed, seed, Opening.ADVANTAGE, false, 0,
                List.of(unit("scout", FAST, "strike")),
                List.of(unit("watcher", 1, LOW_RESIST, 1)),
                List.of(new UseSkill("strike", "watcher"), new UseSkill("strike", "watcher")),
                (start, end, trace) -> require(end.outcome() == Outcome.VICTORY
                    && count(trace, "last_breath") == 1 && count(trace, "unit_died") == 1
                    && count(trace, "battle_ended") == 1, "Complete victory with Last Breath before death")));
        }
        for (int seed : List.of(1, 2, 3, 4, 5)) {
            scripted.add(new Scenario("defeat_" + seed, seed, Opening.ADVANTAGE, false, 0,
                List.of(unit("scout", 1, LOW_RESIST, 0)),
                List.of(unit("watcher", FAST, "claw")),
                List.of(new Pass()),
                (start, end, trace) -> require(end.outcome() == Outcome.DEFEAT
                    && count(trace, "last_breath") == 0 && count(trace, "unit_died") == 1
                    && count(trace, "battle_ended") == 1, "Complete defeat when an enemy hits Last Breath")));
        }
        return scripted;
    }

    private static void testMathAndFailures() {
        require(CombatMath.physical(10, 80, 23) == 11
            && CombatMath.physical(1, 0, 0) == 1, "Physical integer scaling and damage floor");
        require(CombatMath.magic(5, 19) == 6 && CombatMath.healing(5, 19) == 6,
            "Magic and healing use their own integer coefficients");
        require(CombatMath.critical(5, true) == 7 && CombatMath.critical(5, false) == 5, "Critical Ãƒâ€”1.5 rounds down");
        require(CombatMath.protect(7, 80) == 3 && CombatMath.protect(7, -10) == 7, "Protection clamps and rounds up");
        require(CombatMath.effectChance(20, 100) == 5 && CombatMath.effectChance(100, -12) == 95
            && CombatMath.effectChance(50, 7) == 43, "Status application chance clamps 5Ã¢â‚¬â€œ95");
        require(STATS_EDGE.maxHp() == 38 && STATS_EDGE.deathblowResistance() == 60
            && LOW_RESIST.deathblowResistance() == 10 && NORMAL.stressPercent(0) == 100
            && STATS_EDGE.stressPercent(-70) == 60 && STATS_EDGE.stressPercent(200) == 150,
            "Max HP, stress multiplier and deathblow formulas");
        var party = List.of(unit("scout", FAST, "front"), unit("middle", NORMAL), unit("rear", NORMAL));
        var enemy = List.of(unit("watcher", NORMAL));
        var state = BATTLE.begin(1, 0, "fixture", party,
            List.of(unit("watcher", new Stats(20, 1, 10, 10, 10, 10, 10, 10, 10, 0, 0, 200, 0, 0, Map.of()))),
            25, 0, true, Opening.ADVANTAGE, DEFAULT_STOCK).state();
        require(BATTLE.preview(state, "front", "watcher").hitPercent() == 5
            && BATTLE.preview(state, null, "watcher") == null, "Hit floor and invalid preview");
        var light = BATTLE.begin(1, 0, "fixture", List.of(unit("scout", FAST, "strike")), enemy,
            100, 0, false, Opening.ADVANTAGE, DEFAULT_STOCK).state();
        require(BATTLE.preview(light, "strike", "watcher").hitPercent() == 95, "Hit ceiling");
        for (int value : new int[]{0, 25, 26, 50, 51, 75, 76, 100}) {
            var environment = BATTLE.begin(1, 0, "fixture", party, enemy, value, 0, false,
                Opening.ADVANTAGE, Map.of()).state();
            int accuracy = value <= 25 ? 70 : value <= 50 ? 75 : 80;
            int crit = value <= 25 ? 6 : value <= 50 ? 3 : 0;
            var scout = environment.fighter("scout");
            var watcher = environment.fighter("watcher");
            require(BATTLE.preview(environment, "front", "watcher").hitPercent() == accuracy
                    && RankedBattle.crit(environment, scout, FRONT) == crit
                    && RankedBattle.hit(environment, watcher, scout, FRONT) == 80
                    && RankedBattle.crit(environment, watcher, FRONT) == 0,
                "Party-only Dark and Pitch penalties/bonuses at light " + value);
        }
        requireReject(state, new Retreat());
        requireReject(state, new Move("rear"));
        requireReject(state, new Move(null));
        requireReject(state, new UseItem("bandage", "watcher"));
        requireReject(state, new UseItem("absent", "scout"));
        requireReject(state, new UseSkill("front", "scout"));
        requireReject(state, new UseSkill("unknown", "watcher"));
        requireReject(state, null);
        var foreign = new RankedBattle(SKILLS, ITEMS, 6);
        require(foreign.command(state, new Pass()) instanceof Rejected rejected
            && rejected.code().equals("rules_mismatch") && rejected.state() == state, "Pinned rule-set mismatch");
        expectIllegal(() -> BATTLE.begin(1, 0, "fixture", List.of(), enemy, 75, 0, false, Opening.NORMAL, Map.of()));
        expectIllegal(() -> BATTLE.begin(1, 0, "fixture", party, party, 75, 0, false, Opening.NORMAL, Map.of()));
        expectIllegal(() -> BATTLE.begin(1, 0, "fixture", List.of(unit("a", 2, FAST, 20), unit("b", 2, FAST, 20),
            unit("c", 1, FAST, 20)), enemy, 75, 0, false, Opening.NORMAL, Map.of()));
        expectIllegal(() -> BATTLE.begin(1, 0, "fixture", party, enemy, 75, 0, false, Opening.NORMAL, Map.of("absent", 1)));
        var critical = BATTLE.begin(12, 0, "fixture", List.of(unit("scout", FAST, "strike")),
            enemy, 25, 0, false, Opening.ADVANTAGE, Map.of()).state();
        var hit = accept(critical, new UseSkill("strike", "watcher"));
        require(events(hit.events(), "action_resolved").getFirst().get("result").equals("critical")
            && hit.state().fighter("watcher").hp() == 15, "Critical damage and upper chance at a known roll");
        var miss = state;
        require(events(accept(miss, new UseSkill("front", "watcher")).events(), "action_resolved")
            .getFirst().get("result").equals("miss"), "Resolution uses the same clamped hit percent as preview");
        var lastBreath = BATTLE.begin(2, 0, "fixture", List.of(unit("scout", FAST, "strike")),
            List.of(unit("target", 1, LOW_RESIST, 1)), 75, 0, false, Opening.ADVANTAGE, Map.of()).state();
        var entered = accept(lastBreath, new UseSkill("strike", "target"));
        require(entered.state().fighter("target").lastBreath() && count(entered.events(), "last_breath") == 1
            && count(entered.events(), "unit_died") == 0, "First drop to zero cannot kill");
        var finish = accept(entered.state(), new UseSkill("strike", "target"));
        require(finish.state().outcome() == Outcome.VICTORY, "Further damage can kill");
        require(BATTLE.command(finish.state(), new Pass()) instanceof Rejected inactive
            && inactive.code().equals("battle_inactive"), "Completed battle rejects input");
    }

    private static final Stats STATS_EDGE = new Stats(20, 5, 10, 10, 10, 10, 40, 10, 10,
        0, 0, 0, 0, 90, Map.of());

    private static void testIntentCommitmentAndRefresh() {
        var plan = new RankedBattle(SKILLS, ITEMS, 5, "rear_priority", (state, enemy, choices, random) -> {
            return choices.stream().filter(choice -> choice.targetId().equals("rear")).findFirst()
                .orElse(choices.getFirst());
        });
        var start = plan.begin(1, 0, "fixture", List.of(unit("scout", FAST, "rally"), unit("rear", FAST)),
            List.of(unit("watcher", NORMAL, "claw")), 75, 0, false, Opening.ADVANTAGE, Map.of()).state();
        require(start.pendingIntents().equals(List.of(new Intent("watcher", new UseSkill("claw", "rear")))),
            "Planned intent is visible before enemy executes it");
        if (start.actorId().equals("rear")) start = ((Accepted) plan.command(start, new Pass())).state();
        var rally = (Accepted) plan.command(start, new UseSkill("rally", "scout"));
        require(rally.state().fighter("scout").condition(Status.TAUNT) != null,
            "Self-granted Taunt lasts through later turns");
        require(rally.state().fighter("rear").hp() == 30, "Committed target is not silently changed after Taunt");
        var survivor = BATTLE.begin(1, 0, "fixture", List.of(unit("scout", FAST)),
            List.of(with(unit("watcher", 1, STATS_EDGE, 0), condition(Status.BLEED, "scout", 1, 3))),
            75, 0, false, Opening.ADVANTAGE, Map.of()).state();
        var tick = accept(survivor, new Pass());
        require(tick.state().fighter("watcher").lastBreath() && count(tick.events(), "unit_died") == 0,
            "A resisted DoT deathblow leaves the fighter at zero HP");
    }

    private static void testRoundPlanAndLastBreathStress() {
        // #240: a round-opening enemy action is shown at the last party decision of the previous round, then executed.
        var opening = BATTLE.begin(4, 0, "fixture", List.of(unit("scout", NORMAL, "strike")),
            List.of(unit("watcher", FAST, "claw")), 75, 0, false, Opening.NORMAL, Map.of()).state();
        require("scout".equals(opening.actorId()) && opening.round() == 1, "The fast enemy opens round 1");
        var shown = opening.pendingIntents();
        require(shown.size() == 1 && shown.equals(opening.nextIntents()) && opening.nextOrder().getFirst().equals("watcher"),
            "The next round's opening intent is visible before the last party member acts");
        var next = accept(opening, new Pass());
        var acted = next.events().stream().filter(event -> "action_resolved".equals(event.get("type"))).findFirst().orElseThrow();
        require(shown.getFirst().action().equals(new UseSkill((String) acted.get("skill_id"), (String) acted.get("target_id")))
            && count(next.events(), "intent_changed") == 0, "The shown intent is the action the enemy takes");

        // #240: an enemy still to act this round also shows its next-round intent. Both are the actions it takes, in order.
        boolean doubled = false;
        for (int seed = 1; seed <= 60 && !doubled; seed++) {
            var state = BATTLE.begin(seed, 0, "fixture", List.of(unit("scout", NORMAL, "strike")),
                List.of(unit("watcher", NORMAL, "claw")), 75, 0, false, Opening.NORMAL, Map.of()).state();
            List<UseSkill> twice = List.of();
            var taken = new ArrayList<UseSkill>();
            for (int turn = 0; turn < 8 && state.outcome() == RankedBattle.Outcome.ACTIVE && taken.size() < 2; turn++) {
                if (twice.isEmpty()) {
                    twice = state.pendingIntents().stream().filter(intent -> intent.enemyId().equals("watcher"))
                        .map(Intent::action).toList();
                    if (twice.size() < 2) twice = List.of();
                }
                var step = accept(state, new Pass());
                if (!twice.isEmpty()) step.events().stream().filter(event -> "action_resolved".equals(event.get("type"))
                    && "watcher".equals(event.get("actor_id"))).forEach(event -> taken.add(
                    new UseSkill((String) event.get("skill_id"), (String) event.get("target_id"))));
                state = step.state();
            }
            if (taken.size() >= 2) {
                doubled = true;
                require(taken.subList(0, 2).equals(twice), "Both shown intents are the actions the enemy takes, in order");
            }
        }
        require(doubled, "A fixture seed shows an enemy's current and next-round intents together");

        // #239: only a party member's Last Breath stresses the party.
        var sources = new ArrayList<ExpeditionStress.Source>();
        ExpeditionStress mind = (frame, source) -> {
            sources.add(source);
            return new ExpeditionStress.Effect(List.of(), List.of());
        };
        var enemyFalls = BATTLE.begin(1, 0, "fixture", List.of(unit("scout", FAST, "strike")),
            List.of(unit("watcher", 1, NORMAL, 1, "claw")), 75, 0, false, Opening.ADVANTAGE, Map.of(), mind).state();
        var struck = (Accepted) BATTLE.command(enemyFalls, new UseSkill("strike", "watcher"), mind);
        require(count(struck.events(), "last_breath") == 1 && sources.stream().noneMatch(source ->
            source.cause() == ExpeditionStress.Cause.LAST_BREATH), "An enemy's Last Breath adds no party stress");
        sources.clear();
        var allyFalls = BATTLE.begin(1, 0, "fixture", List.of(unit("scout", 1, NORMAL, 1, "strike")),
            List.of(unit("watcher", FAST, "claw")), 75, 0, false, Opening.SURPRISED, Map.of(), mind);
        require(count(allyFalls.events(), "last_breath") == 1 && sources.stream().anyMatch(source ->
            source.cause() == ExpeditionStress.Cause.LAST_BREATH && source.target().equals("scout")),
            "A party member's Last Breath still stresses the party");
    }

    private static Trace replay(Scenario scenario, WireContract contract) {
        Accepted start = BATTLE.begin(scenario.seed(), 0, scenario.name(), scenario.party(), scenario.enemy(),
            75, scenario.retreatLightAdjustment(), scenario.sealed(), scenario.opening(), DEFAULT_STOCK);
        State state = start.state();
        verifyResponse(contract, start);
        var trace = new ArrayList<Map<String, Object>>(start.events());
        var ordered = new StringBuilder(canonical(start.events())).append('\n');
        for (Action action : scenario.actions()) {
            var command = commandView(action);
            require(contract.validRequest(Map.of("type", "command_request", "request_id", "fixture",
                "session_id", "scripted", "versions", Map.of("contract", "v2", "rules", "fixture_rules", "content", "fixture_content"), "idempotency_key", "replay_check",
                "expected_revision", state.sequence(), "command", command)), "v2 request " + command);
            Accepted accepted = accept(state, action);
            verifyResponse(contract, accepted);
            trace.addAll(accepted.events());
            ordered.append(canonical(command)).append('\n').append(canonical(accepted.events())).append('\n');
            state = accepted.state();
        }
        scenario.check().verify(start.state(), state, trace);
        return new Trace(state.hash(), digest(ordered.toString()), trace.size());
    }

    private static void verifyResponse(WireContract contract, Accepted accepted) {
        State state = accepted.state();
        var wire = Map.of("type", "command_result", "request_id", "fixture", "session_id", "scripted",
            "versions", Map.of("contract", "v2", "rules", "fixture_rules", "content", "fixture_content"), "revision", state.sequence(), "events", accepted.events(),
            "view", projection(state));
        require(contract.validResponse(wire), "v2 command result for " + state.encounterId() + ": " + wire);
    }

    private static Map<String, Object> projection(State state) {
        if (state.outcome() == Outcome.RETREAT) {
            return Map.of("type", "exploration", "room_id", "previous_room",
                "exits", List.of(), "encounters", List.of(), "light", 50);
        }
        if (state.outcome() != Outcome.ACTIVE) {
            return Map.of("type", "complete", "outcome", state.outcome().name().toLowerCase(Locale.ROOT));
        }
        var options = BATTLE.options(state);
        var view = new TreeMap<String, Object>();
        view.put("type", "combat");
        view.put("round", state.round());
        view.put("frame", "normal");
        view.put("active_actor_id", state.actorId());
        view.put("turn_order", state.order().stream().filter(id -> !state.fighter(id).dead()).toList());
        view.put("combatants", state.fighters().stream().filter(unit -> !unit.dead()).map(unit -> Map.of(
            "id", unit.id(), "side", unit.side().name().toLowerCase(Locale.ROOT), "hp", unit.hp(),
            "max_hp", unit.maxHp(), "stress", 0, "last_breath", unit.lastBreath(),
            "dead", false, "rank", unit.rank(), "rank_size", unit.size(), "statuses",
            unit.conditions().stream().map(status -> Map.of(
                "status_id", status.status().name().toLowerCase(Locale.ROOT), "remaining", status.remaining(),
                "stacks", status.stacks())).toList())).toList());
        view.put("intents", state.pendingIntents().stream().map(intent -> Map.of(
            "enemy_id", intent.enemyId(), "target_id", intent.action().targetId(),
            "skill_id", intent.action().skillId(), "intent_type", "attack")).toList());
        view.put("actions", options.skillTargets().entrySet().stream().map(action -> Map.of(
            "skill_id", action.getKey(), "target_ids", action.getValue())).toList());
        view.put("light", state.light());
        view.put("move_target_ids", options.moveTargets());
        view.put("items", options.itemTargets().entrySet().stream().map(item -> Map.of(
            "item_id", item.getKey(), "target_ids", item.getValue(), "remaining", state.items().get(item.getKey()))).toList());
        view.put("retreat", options.retreatPercent() == null ? Map.of("available", false)
            : Map.of("available", true, "chance_percent", options.retreatPercent()));
        return view;
    }

    private static Map<String, Object> commandView(Action action) {
        return switch (action) {
            case UseSkill skill -> Map.of("type", "use_skill", "skill_id", skill.skillId(), "target_id", skill.targetId());
            case Pass ignored -> Map.of("type", "pass_turn");
            case Move move -> Map.of("type", "move_rank", "target_id", move.targetId());
            case UseItem item -> Map.of("type", "use_item", "item_id", item.itemId(), "target_id", item.targetId());
            case Retreat ignored -> Map.of("type", "retreat");
        };
    }

    private static String canonical(Object value) {
        if (value instanceof Map<?, ?> fields) {
            var sorted = new TreeMap<String, String>();
            fields.forEach((key, item) -> sorted.put(key.toString(), canonical(item)));
            return sorted.toString();
        }
        if (value instanceof List<?> values) return values.stream().map(RankedBattleTest::canonical).toList().toString();
        return value.toString();
    }

    private static List<Map<String, Object>> events(List<Map<String, Object>> trace, String type) {
        return trace.stream().filter(event -> event.get("type").equals(type)).toList();
    }
    private static int count(List<Map<String, Object>> trace, String type) { return events(trace, type).size(); }

    private static void coveredRanks(List<Fighter> fighters, int expectedWidth) {
        int nextRank = 1;
        for (Fighter unit : fighters) {
            require(unit.rank() == nextRank, "Ranks overlap or have gaps");
            nextRank += unit.size();
        }
        require(nextRank == expectedWidth + 1, "Lost a rank while rearranging the formation");
    }

    private static Stats stats(int vitality, int strength, int dexterity, int intelligence, int speed, int protection) {
        return new Stats(20, 1, vitality, strength, dexterity, intelligence, 10, 10, speed, 0, 0, 0,
            protection, 0, Map.of());
    }

    private static Skill skill(String id, Kind kind, Target target) {
        return new Skill(id, kind, target, ANY, ANY, 100, 0, 100, 4, 4, 0, List.of(), Displacement.NONE);
    }

    private static Skill displaced(String id, Displacement mode) {
        return new Skill(id, Kind.EFFECT, Target.OPPONENT, ANY, ANY, 100, 0, 0, 0, 0, 0, List.of(), mode);
    }

    private static Unit unit(String id, Stats stats, String... skills) {
        return unit(id, 1, stats, stats.maxHp(), skills);
    }

    private static Unit unit(String id, int size, Stats stats, int hp, String... skills) {
        return new Unit(id, size, stats, 10, 10, List.of(skills), hp, List.of());
    }

    private static Unit with(Unit unit, Condition... statuses) {
        return new Unit(unit.id(), unit.size(), unit.stats(), unit.weaponMin(), unit.weaponMax(), unit.skills(),
            unit.hp(), List.of(statuses));
    }

    private static Condition condition(Status status, String source, int duration, int power) {
        return new Condition(status, source, duration, power, 1);
    }

    private static Accepted accept(State state, Action action) {
        Result next = BATTLE.command(state, action);
        require(next instanceof Accepted, "Expected valid " + action + " on " + state.actorId() + ", got " + next);
        return (Accepted) next;
    }

    private static void requireReject(State state, Action action) {
        Result next = BATTLE.command(state, action);
        require(next instanceof Rejected rejected && rejected.code().equals("invalid_command")
            && rejected.state() == state && !rejected.retryable(), "Reject " + action + " atomically");
    }

    private static void expectIllegal(Runnable action) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError("Invalid battle configuration was accepted");
    }

    private static void require(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
    }

    private interface ScenarioCheck { void verify(State start, State end, List<Map<String, Object>> events); }
    private record Scenario(String name, int seed, Opening opening, boolean sealed, int retreatLightAdjustment, List<Unit> party,
                            List<Unit> enemy, List<Action> actions, ScenarioCheck check) {}
    private record Trace(String finalHash, String traceHash, int eventCount) {
        String row(Scenario scenario) {
            return String.join("\t", scenario.name(), Integer.toString(scenario.seed()),
                Integer.toString(scenario.actions().size()), Integer.toString(eventCount), finalHash, traceHash);
        }
    }
}
