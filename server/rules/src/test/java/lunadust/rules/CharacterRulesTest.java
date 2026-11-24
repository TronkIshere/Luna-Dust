package lunadust.rules;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static lunadust.rules.CharacterRules.*;
import static lunadust.rules.RankedBattle.*;

public final class CharacterRulesTest {
    private static final Set<Integer> ANY = Set.of(1, 2, 3, 4);
    private final CharacterRules rules;
    private final Map<String, Skill> skills;

    private CharacterRulesTest(CharacterRules rules) {
        this.rules = rules;
        skills = rules.combatSkills().stream().collect(java.util.stream.Collectors.toMap(Skill::id, skill -> skill));
    }

    public static void main(String[] args) throws Exception {
        var path = Path.of(args[0]);
        var test = new CharacterRulesTest(CharacterRules.load(path));
        test.generationProgressionAndGear();
        test.skillsAndPrivateHooks();
        test.testOpportunist();
        expectIllegal(() -> new CharacterRules("{\"format\":\"p3-characters-v1\"}"), "fields");
        String good = Files.readString(path);
        expectIllegal(() -> new CharacterRules(good.replace("knight_sword", "knight_mail")), "Duplicate");
        expectIllegal(() -> new CharacterRules(good.replace("knight_interpose", "knight_strike")), "Duplicate");
        System.out.printf("PASS %d class skills, generation, equipment, progression, private signature hooks and catalog validation%n",
                test.skills.size());
    }

    private void generationProgressionAndGear() {
        Recruit knight = rules.recruit(ClassId.KNIGHT, "knight", 128);
        require(knight.equals(rules.recruit(ClassId.KNIGHT, "knight", 128)), "Identical recruit seed repeats all details");
        require(!knight.equals(rules.recruit(ClassId.KNIGHT, "knight", 129)), "A different seed changes recruit");
        for (ClassId type : ClassId.values()) {
            var histories = new java.util.HashSet<String>();
            var temperaments = new java.util.HashSet<Temperament>();
            for (int seed = 0; seed < 100; seed++) {
                Recruit recruit = rules.recruit(type, "candidate", seed);
                var view = rules.visible(recruit);
                require(view.traits().size() == 2 && view.revealedTemperament() == null
                    && recruit.history().equals(view.history()) && recruit.chronicle().size() == 1,
                    "Private temperament and optional trait are absent from the public view");
                histories.add(recruit.history());
                temperaments.add(recruit.temperament());
            }
            require(histories.size() > 1 && temperaments.size() == 4, "Seed exercises backgrounds and temperament");
        }
        Recruit hidden = java.util.stream.IntStream.range(0, 500)
            .mapToObj(seed -> rules.recruit(ClassId.KNIGHT, "hidden", seed))
            .filter(recruit -> recruit.traits().stream().anyMatch(trait -> trait.id().equals("night_echo")))
            .findFirst().orElseThrow();
        require(rules.visible(rules.reveal(hidden, Reveal.DARK_ROOM)).traits().size() == 2, "Wrong trigger hides trait");
        var revealed = rules.visible(rules.reveal(hidden, Reveal.FIRST_BREAK));
        require(revealed.traits().contains("night_echo") && revealed.revealedTemperament() == hidden.temperament()
            && rules.barkKey(hidden, 3).endsWith("/3"), "First break reveals the trait and temperament; bark path is available");
        var chronicle = rules.record(hidden, new ChronicleEntry(Milestone.BREAK, 3, "ruined_ward"));
        require(chronicle.chronicle().size() == 2 && hidden.chronicle().size() == 1,
            "Chronicle records immutable history");
        require(rules.record(chronicle, new ChronicleEntry(Milestone.DEATH_WITNESSED, 3, "ally"))
            .chronicle().getLast().event() == Milestone.DEATH_WITNESSED, "Chronicle records a witnessed death");

        var starter = rules.starterLoadout(ClassId.KNIGHT);
        var unit = rules.prepare(knight, starter, "companion").unit();
        var altered = rules.prepare(knight,
            new Loadout(starter.skills(), "measured_edge", "reinforced_mail", List.of("etched_charm")), "companion");
        var stats = altered.unit().stats();
        require(altered.unit().weaponMin() == 6 && altered.unit().weaponMax() == 9
            && stats.weaponAccuracy() == unit.stats().weaponAccuracy() + 4
            && stats.weaponCrit() == unit.stats().weaponCrit() - 1
            && stats.protection() == unit.stats().protection() + 8 && stats.dodge() == Math.max(0, unit.stats().dodge() - 2)
            && stats.speed() == Math.max(0, unit.stats().speed() - 2)
            && stats.deathblowBonus() == unit.stats().deathblowBonus() + 5
            && altered.stressPercent() == rules.prepare(knight, starter, "").stressPercent() - 3,
            "Weapon range/acc/crit/speed, armor prot/dodge, and trinket deathblow and stress are derived");
        var withTwo = rules.prepare(knight, new Loadout(starter.skills(), "measured_edge", "reinforced_mail",
            List.of("etched_charm", "river_glass")), "companion");
        require(withTwo.unit().stats().deathblowBonus() == stats.deathblowBonus()
            && withTwo.unit().stats().dodge() == unit.stats().dodge() - 2 + 3
            && withTwo.unit().stats().speed() == Math.max(0, unit.stats().speed() - 2 + 1),
            "Both trinket slots contribute their independent stats");
        expectIllegal(() -> new Loadout(starter.skills().subList(0, 3), starter.weapon(), starter.armor(), List.of()),
            "four distinct skills");
        expectIllegal(() -> new Loadout(starter.skills(), starter.weapon(), starter.armor(),
            List.of("etched_charm", "etched_charm")), "two distinct trinkets");
        expectIllegal(() -> rules.prepare(knight, new Loadout(starter.skills(), starter.armor(), starter.weapon(), List.of()), ""),
            "Invalid WEAPON");
        expectIllegal(() -> rules.prepare(knight, new Loadout(starter.skills(), "rogue_daggers", starter.armor(), List.of()), ""),
            "Invalid WEAPON");
        expectIllegal(() -> rules.prepare(knight, rules.starterLoadout(ClassId.ROGUE), ""), "another class");
        expectIllegal(() -> rules.prepare(knight, starter, knight.id()), "another recruit");
        expectIllegal(() -> rules.levelUp(knight, Attribute.VIT), "levels 3, 5, 7, and 9");
        var recruit = knight;
        for (int next = 2; next <= 10; next++) {
            recruit = rules.levelUp(recruit, next % 2 == 0 ? null : Attribute.VIT);
        }
        require(recruit.level() == 10 && recruit.skillRankPoints() == 5
            && recruit.attributes().get(Attribute.VIT) == knight.attributes().get(Attribute.VIT) + 4
            && rules.prepare(recruit, starter, "").unit().stats().maxHp() == unit.stats().maxHp() + 22, "Progression accrues HP and points");
        Recruit veteran = recruit;
        expectIllegal(() -> rules.levelUp(veteran, null), "Level cap");
    }

    private void skillsAndPrivateHooks() {
        for (ClassId role : ClassId.values()) {
            var classSkills = rules.definition(role).skills();
            for (String id : classSkills) {
                Skill skill = skills.get(id);
                var cast = java.util.stream.IntStream.range(1, 50)
                    .mapToObj(seed -> exercise(role, skill, seed)).filter(result -> landed(result, skill)).findFirst()
                    .orElseThrow(() -> new AssertionError("No landed execution for " + id));
                require(cast.events.stream().anyMatch(event -> event.get("skill_id") != null && event.get("skill_id").equals(id)),
                    "The real authority resolved " + id);
                if (!skill.effects().isEmpty()) {
                    require(cast.events.stream().anyMatch(event -> event.get("type").equals("status_applied")),
                        "Combat skill applies a status for " + id);
                }
                switch (id) {
                    case "knight_interpose" -> require(cast.started.characterSignals().stream()
                        .anyMatch(signal -> signal.kind() == CharacterCombat.Hook.OATH_BOUND),
                        "Knight's ward binding is authority-only");
                    case "knight_rally" -> require(signal(cast, CharacterCombat.Hook.TARGET_STRESS, -6),
                        "Rally publishes its private stress reduction");
                    case "barber_tourniquet" -> require(cast.events.stream().anyMatch(event -> event.get("type").equals("status_expired")
                        && event.get("status_id").equals("bleed")), "Tourniquet cures Bleed");
                    case "barber_amputate" -> require(signal(cast, CharacterCombat.Hook.AMPUTATE_SCAR, 1)
                        && cast.after.state().fighter(cast.target).hp() >= 25,
                        "Amputation closes Last Breath, heals by percentage, and requests a permanent scar");
                    case "dust_moonsight" -> require(signal(cast, CharacterCombat.Hook.REVEAL_INTENT, 2)
                        && signal(cast, CharacterCombat.Hook.ACTOR_STRESS, 3), "Moonsight emits private reveal and stress hooks");
                    case "dust_unmaking" -> require(cast.after.state().fighter("hero").hp()
                        == cast.before.fighter("hero").hp() - 4, "Dustreader HP cost is actually applied");
                    default -> { }
                }
                System.out.println("PASS executes " + id);
            }
        }
    }

    private Cast exercise(ClassId role, Skill skill, int seed) {
        var recruit = rules.recruit(role, "hero", 7);
        var starter = rules.starterLoadout(role);
        var equipped = new ArrayList<String>();
        equipped.add(skill.id());
        for (String other : rules.definition(role).skills()) {
            if (!other.equals(skill.id()) && equipped.size() < 4) equipped.add(other);
        }
        int slot = skill.actorRanks().stream().min(Integer::compareTo).orElseThrow();
        int neighbor = slot < 4 ? slot + 1 : slot - 1;
        String ward = role == ClassId.KNIGHT ? "ally_" + neighbor : "";
        var member = rules.prepare(recruit, new Loadout(equipped, starter.weapon(), starter.armor(), List.of()), ward);
        var party = new ArrayList<Unit>();
        var enemies = new ArrayList<Unit>();
        for (int rank = 1; rank <= 4; rank++) {
            if (rank == slot) party.add(member.unit());
            else {
                int hp = skill.id().equals("barber_amputate") && rank == neighbor ? 0 : 8;
                var conditions = skill.id().equals("barber_tourniquet")
                    ? List.of(new Condition(Status.BLEED, "foe_1", 20, 1, 1)) : List.<Condition>of();
                party.add(dummy("ally_" + rank, hp, 0, conditions));
            }
            enemies.add(dummy("foe_" + rank, 42, 0, List.of()));
        }
        var battle = new RankedBattle(rules.combatSkills(), List.of(), 5, rules.combatFeatures(List.of(member)));
        var started = battle.begin(seed, 0, "fixture", party, enemies, 75, 0, false, Opening.ADVANTAGE, Map.of());
        State state = started.state();
        for (int turns = 0; !state.actorId().equals("hero") && turns < 7; turns++) {
            state = accept(battle, state, new Pass()).state();
        }
        var targets = battle.options(state).skillTargets().get(skill.id());
        require(targets != null && !targets.isEmpty(), "Rank-gated fixture exposes " + skill.id());
        String target = targets.stream().filter(id -> !id.equals("hero")).findFirst().orElse(targets.getFirst());
        var after = accept(battle, state, new UseSkill(skill.id(), target));
        return new Cast(started, state, after, after.events(), target);
    }

    private void testOpportunist() {
        var recruit = rules.recruit(ClassId.ROGUE, "hero", 7);
        var hero = rules.prepare(recruit, rules.starterLoadout(ClassId.ROGUE), "");
        var mark = new Condition(Status.MARK, "hero", 2, 0, 1);
        Unit target = dummy("target", 40, 0, List.of(mark));
        var features = rules.combatFeatures(List.of(hero));
        var standard = new RankedBattle(rules.combatSkills(), List.of(), 5, features);
        var control = new RankedBattle(rules.combatSkills(), List.of(), 5,
            new CharacterCombat(Map.of(), features.skillRules()));
        int gained = 0;
        for (int seed = 1; seed < 100; seed++) {
            var active = attack(standard, seed, hero.unit(), target);
            var without = attack(control, seed, hero.unit(), target);
            if (active.equals("critical") && !without.equals("critical")) gained++;
            require(!without.equals("critical") || active.equals("critical"), "Opportunist never lowers a crit result");
        }
        require(gained > 0, "Opportunist increases critical chance on a Marked target");
    }

    private static String attack(RankedBattle rules, int seed, Unit hero, Unit target) {
        var state = rules.begin(seed, 0, "fixture", List.of(hero), List.of(target), 75, 0, false, Opening.NORMAL, Map.of()).state();
        return (String) accept(rules, state, new UseSkill("rogue_backstab", target.id())).events().stream()
            .filter(event -> "action_resolved".equals(event.get("type"))).findFirst().orElseThrow().get("result");
    }

    private static boolean landed(Cast cast, Skill skill) {
        return cast.events.stream().anyMatch(event -> skill.id().equals(event.get("skill_id")) && !"miss".equals(event.get("result")))
            && (skill.effects().isEmpty() || cast.events.stream().anyMatch(event -> "status_applied".equals(event.get("type"))));
    }

    private static boolean signal(Cast cast, CharacterCombat.Hook type, int amount) {
        return cast.after.characterSignals().stream().anyMatch(signal -> signal.kind() == type && signal.amount() == amount);
    }

    static Unit dummy(String id, int hp, int speed, List<Condition> conditions, String... skills) {
        var stats = new Stats(80, 1, 10, 10, 10, 10, 10, 10, speed, 0, 0, 0, 0, 0, Map.of());
        return new Unit(id, 1, stats, 4, 5, List.of(skills), hp, conditions);
    }

    static Accepted accept(RankedBattle rules, State state, Action action) {
        Result result = rules.command(state, action);
        require(result instanceof Accepted, "Expected acceptance of " + action + " from " + state.actorId());
        return (Accepted) result;
    }

    private static void expectIllegal(Runnable operation, String message) {
        try { operation.run(); } catch (IllegalArgumentException expected) {
            require(expected.getMessage().contains(message), "Different error: " + expected.getMessage());
            return;
        }
        throw new AssertionError("Expected validation error " + message);
    }

    static void require(boolean passed, String message) { if (!passed) throw new AssertionError(message); }

    private record Cast(Accepted started, State before, Accepted after, List<Map<String, Object>> events, String target) {}
}
