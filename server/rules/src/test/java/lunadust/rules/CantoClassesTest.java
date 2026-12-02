package lunadust.rules;

import lunadust.content.ContentJson;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static lunadust.rules.CharacterRules.*;
import static lunadust.rules.CharacterRulesTest.accept;
import static lunadust.rules.CharacterRulesTest.dummy;
import static lunadust.rules.CharacterRulesTest.require;
import static lunadust.rules.RankedBattle.*;

/**
 * #105: the Canto I classes, skills and prologue kits. Arguments: content/core/characters.json,
 * content/cantos/canto_01/classes.json, game/assets/art/skills/skill_art.json.
 */
public final class CantoClassesTest {
    private static final Item BANDAGE = new Item("bandage", Target.ALLY, 6, List.of(Status.BLEED));
    private static final Skill FOE_HIT = new Skill("test_foe_hit", Kind.STRENGTH, Target.OPPONENT,
        Set.of(1, 2, 3, 4), Set.of(1, 2, 3, 4), 1000, 0, 100, 0, 0, 0, List.of(), Displacement.NONE);
    private static final Skill FOE_MISS = new Skill("test_foe_miss", Kind.STRENGTH, Target.OPPONENT,
        Set.of(1, 2, 3, 4), Set.of(1, 2, 3, 4), -1000, 0, 1, 0, 0, 0, List.of(), Displacement.NONE);

    private final CharacterRules rules;
    private final Map<String, Skill> skills = new HashMap<>();

    private CantoClassesTest(CharacterRules rules) {
        this.rules = rules;
        rules.combatSkills().forEach(skill -> skills.put(skill.id(), skill));
    }

    public static void main(String[] args) throws Exception {
        var base = Path.of(args[0]);
        var canto = Path.of(args[1]);
        var test = new CantoClassesTest(CharacterRules.load(base, canto));
        test.fiveClassesValidate();
        rejections(Files.readString(base), Files.readString(canto));
        int checked = test.everySkillHonoursItsRanks();
        test.guestsJoinAndLeave();
        test.nobodyDiesInThePrologue();
        test.julianFallsOnRoundFourOfFightTwo();
        test.signatureMechanics();
        test.matchesTheSkillArtRoster(Path.of(args[2]));
        System.out.printf("PASS 5 classes, %d skills, %d rank placements, prologue kits, no prologue death, art roster%n",
            test.skills.size(), checked);
    }

    private void fiveClassesValidate() {
        require(rules.classIds().equals(Set.of(ClassId.values())), "All five Canto I classes load");
        for (ClassId role : rules.classIds()) {
            var definition = rules.definition(role);
            require(definition.skills().size() >= 6 && definition.skills().size() <= 7, "6-7 skills for " + role);
            require(definition.skills().stream().allMatch(id -> id.startsWith("canto1:")), "Namespaced skills for " + role);
            var recruit = rules.recruit(role, "candidate", 7);
            var prepared = rules.prepare(recruit, rules.starterLoadout(role), "");
            require(prepared.unit().skills().size() == 4, "Four equipped skills for " + role);
        }
        require(rules.kits().size() == 3 && rules.kits().stream().allMatch(kit -> kit.unit().skills().size() == 4),
            "Three prologue kits of four skills");
        var hp = rules.kits().stream().map(kit -> kit.unit().stats().maxHp()).toList();
        require(hp.equals(List.of(30, 36, 24)), "Kit HP from Lore XVIII §6: " + hp);
    }

    @SuppressWarnings("unchecked")
    private static void rejections(String base, String canto) {
        expectIllegal(() -> new CharacterRules(base, canto.replace("canto1-classes-v1", "other")), "format");
        expectIllegal(() -> new CharacterRules(base, canto.replace("\"canto1:priestess\"", "\"canto1:knight\"")), "Duplicate");
        // A class with five skills, a gap in the prologue fights, a kit with three skills.
        var fewer = mutable(ContentJson.read(canto));
        ((List<?>) ((Map<?, ?>) ((List<?>) fewer.get("classes")).getLast()).get("skills")).removeLast();
        expectIllegal(() -> new CharacterRules(base, ContentJson.write(fewer)), "six or seven");
        var gap = mutable(ContentJson.read(canto));
        var alice = (Map<String, Object>) ((List<?>) ((Map<?, ?>) gap.get("prologue")).get("kits")).getLast();
        alice.put("fights", List.of(5L));
        expectIllegal(() -> new CharacterRules(base, ContentJson.write(gap)), "Prologue fight 4");
        alice.put("fights", List.of(3L));
        ((List<?>) alice.get("skills")).removeLast();
        expectIllegal(() -> new CharacterRules(base, ContentJson.write(gap)), "four skills");
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> mutable(Object value) { return (Map<String, Object>) copy(value); }

    private static Object copy(Object value) {
        if (value instanceof Map<?, ?> map) {
            var result = new HashMap<String, Object>();
            map.forEach((key, item) -> result.put((String) key, copy(item)));
            return result;
        }
        if (value instanceof List<?> list) return new ArrayList<>(list.stream().map(CantoClassesTest::copy).toList());
        return value;
    }

    /** Every skill is offered only from its actor ranks and only against units on its target ranks. */
    private int everySkillHonoursItsRanks() {
        var battleSkills = new ArrayList<>(skills.values());
        battleSkills.add(FOE_MISS);
        var battle = new RankedBattle(battleSkills, List.of(), 0, rules.combatFeatures(List.of()));
        int checked = 0;
        for (Skill skill : skills.values()) {
            boolean adjacentOnly = skill.id().equals("canto1:barber_amputate");
            for (int rank = 1; rank <= 4; rank++) {
                var party = new ArrayList<Unit>();
                for (int position = 1; position <= 4; position++) {
                    party.add(position == rank ? dummy("actor", 90, 100, List.of(), skill.id())
                        : dummy("ally" + position, 0, 0, List.of()));
                }
                var foes = List.of(dummy("foe1", 90, 0, List.of(), FOE_MISS.id()), dummy("foe2", 90, 0, List.of(), FOE_MISS.id()),
                    dummy("foe3", 90, 0, List.of(), FOE_MISS.id()), dummy("foe4", 90, 0, List.of(), FOE_MISS.id()));
                var state = battle.begin(1, 0, "ranks", party, foes, 100, 0, true, Opening.ADVANTAGE, Map.of()).state();
                require("actor".equals(state.actorId()), "The tested actor acts first");
                var offered = new TreeSet<>(battle.options(state).skillTargets().get(skill.id()));
                var expected = new TreeSet<String>();
                if (skill.actorRanks().contains(rank)) {
                    for (Fighter unit : state.fighters()) {
                        boolean side = skill.target() == Target.OPPONENT ? unit.side() == Side.ENEMY
                            : skill.target() == Target.SELF ? unit.id().equals("actor") : unit.side() == Side.PARTY;
                        boolean adjacent = Math.abs(unit.rank() - rank) == 1 && unit.side() == Side.PARTY;
                        if (side && skill.targetRanks().contains(unit.rank()) && (!adjacentOnly || adjacent)) expected.add(unit.id());
                    }
                }
                require(offered.equals(expected), skill.id() + " from rank " + rank + " offers " + offered + ", expected " + expected);
                for (Fighter unit : state.fighters()) {
                    var result = battle.command(state, new UseSkill(skill.id(), unit.id()));
                    require(expected.contains(unit.id()) == result instanceof Accepted,
                        skill.id() + " from rank " + rank + " on " + unit.id() + " accepted outside its ranks");
                }
                checked++;
            }
        }
        return checked;
    }

    private void guestsJoinAndLeave() {
        require(rules.prologueFights() == 3, "Three prologue fights");
        require(ids(rules.prologueParty(1)).equals(List.of("canto1:awakened")), "Fight 1: the Awakened alone");
        require(ids(rules.prologueParty(2)).equals(List.of("canto1:julian", "canto1:awakened")), "Julian joins for fight 2");
        require(ids(rules.prologueParty(3)).equals(List.of("canto1:julian", "canto1:awakened", "canto1:alice")),
            "Alice joins for fight 3");
        expectIllegal(() -> rules.prologueParty(4), "prologue fight");  // both guests leave after fight 3 (T11)
        require(rules.kits().stream().noneMatch(kit -> rules.classIds().stream()
            .anyMatch(role -> kit.id().equals("canto1:" + role.name().toLowerCase(java.util.Locale.ROOT)))),
            "Guests are not recruitable classes");
    }

    private void nobodyDiesInThePrologue() {
        var battleSkills = new ArrayList<>(skills.values());
        battleSkills.add(FOE_HIT);
        var base = new RankedBattle(battleSkills, List.of(BANDAGE), 0, rules.combatFeatures(List.of()));
        int mortalDeaths = 0;
        for (int fight = 1; fight <= rules.prologueFights(); fight++) {
            var party = rules.prologueParty(fight);
            var prologue = rules.prologueBattle(base, fight);
            for (int seed = 1; seed <= 200; seed++) {
                var events = passUntilEnd(prologue, party, seed);
                require(events.getLast().get("outcome").equals("defeat"), "Every member falls, so the party loses");
                require(events.stream().noneMatch(event -> "unit_died".equals(event.get("type"))),
                    "Nobody dies permanently in prologue fight " + fight);
                mortalDeaths += (int) passUntilEnd(base, party, seed).stream()
                    .filter(event -> "unit_died".equals(event.get("type"))).count();
            }
        }
        require(mortalDeaths > 0, "The same fights kill without the prologue rule");
    }

    private static List<Map<String, Object>> passUntilEnd(RankedBattle battle, List<Unit> party, int seed) {
        var brute = new Unit("foe", 1, new Stats(200, 1, 10, 30, 10, 10, 10, 10, 100, 0, 0, 0, 0, 0, Map.of()),
            20, 30, List.of(FOE_HIT.id()), 210, List.of());
        var started = battle.begin(seed, 0, "prologue", party, List.of(brute), 100, 0, true, Opening.NORMAL, Map.of());
        var events = new ArrayList<>(started.events());
        var state = started.state();
        for (int turn = 0; state.outcome() == Outcome.ACTIVE; turn++) {
            require(turn < 500, "Prologue fight ends");
            var next = accept(battle, state, new Pass());
            events.addAll(next.events());
            state = next.state();
        }
        return events;
    }

    private void julianFallsOnRoundFourOfFightTwo() {
        var battleSkills = new ArrayList<>(skills.values());
        battleSkills.add(FOE_MISS);
        var battle = rules.prologueBattle(new RankedBattle(battleSkills, List.of(BANDAGE), 0, rules.combatFeatures(List.of())), 2);
        var root = dummy("foe", 90, 0, List.of(), FOE_MISS.id());
        var started = battle.begin(3, 0, "fight2", rules.prologueParty(2), List.of(root), 100, 0, true, Opening.NORMAL,
            Map.of(BANDAGE.id(), 2));
        var state = started.state();
        while (state.round() < 4) state = accept(battle, state, new Pass()).state();
        var julian = state.fighter("canto1:julian");
        require(julian.lastBreath() && !julian.dead(), "Julian has fallen (0 HP), not died, at round 4");
        require(state.fighter("canto1:awakened").hp() > 0, "Only Julian falls");
        var healed = accept(battle, state, new UseItem(BANDAGE.id(), "canto1:julian"));
        require(healed.state().fighter("canto1:julian").hp() == 6, "A bandage lifts the fallen Julian");
        require(healed.events().stream().anyMatch(event -> "last_breath_ended".equals(event.get("type"))), "Fall ends");
        // Julian stands up after the fight: the next fight's party starts at full HP.
        require(rules.prologueParty(3).getFirst().hp() == 36, "Julian returns at full HP for fight 3");
    }

    private void signatureMechanics() {
        var battleSkills = new ArrayList<>(skills.values());
        battleSkills.add(FOE_MISS);
        var battle = new RankedBattle(battleSkills, List.of(), 0, rules.combatFeatures(List.of()));
        // D-40: Cleanse Dust removes Blight.
        var blighted = dummy("ally", 50, 0, List.of(new Condition(Status.BLIGHT, "foe", 3, 3, 1)));
        var cleanse = cast(battle, "canto1:priestess_cleanse_dust", List.of(blighted, dummy("caster", 90, 100, List.of(),
            "canto1:priestess_cleanse_dust")), "ally", 1);
        require(cleanse.state().fighter("ally").condition(Status.BLIGHT) == null, "Cleanse Dust removes Blight");
        // A prayer may fail, and one roll heals the whole party.
        int failed = 0;
        int blessed = 0;
        for (int seed = 1; seed <= 100; seed++) {
            var party = List.of(dummy("a", 40, 0, List.of()), dummy("caster", 40, 100, List.of(), "canto1:priestess_prayer"),
                dummy("c", 40, 0, List.of()));
            var prayed = cast(battle, "canto1:priestess_prayer", party, "a", seed).state();
            int healed = (int) party.stream().filter(unit -> prayed.fighter(unit.id()).hp() > 40).count();
            require(healed == 0 || healed == 3, "The prayer succeeds or fails for the whole party");
            if (healed == 0) failed++;
            else blessed++;
        }
        require(failed > 20 && blessed > 20, "Uncertain Prayer has no guaranteed result: " + blessed + " of 100");
        // Priestess heals add no stress, unlike Field Surgery.
        require(rules.combatFeatures(List.of()).skillRules().entrySet().stream()
            .filter(entry -> entry.getKey().startsWith("canto1:priestess_"))
            .flatMap(entry -> entry.getValue().effects().stream())
            .noneMatch(effect -> effect.amount() > 0), "Priestess skills never add stress");
        // Command adds 2 damage; Defensive Stance halves the damage taken; Forward Charge advances one rank.
        var empowered = dummy("ally", 90, 0, List.of(new Condition(Status.EMPOWER, "x", 1, 2, 1)));
        var plain = dummy("ally", 90, 0, List.of());
        var warded = dummy("foe1", 90, 0, List.of(new Condition(Status.WARD, "foe1", 1, 50, 1)));
        require(damage(battle, empowered) == damage(battle, plain) + 2, "Empower adds its power to damage");
        require(damage(battle, plain, warded) == (damage(battle, plain) + 1) / 2, "Ward halves damage");
        var charge = new ArrayList<>(List.of(dummy("front", 90, 0, List.of()),
            dummy("caster", 90, 100, List.of(), "canto1:awakened_forward_charge")));
        var foes = List.of(dummy("foe1", 90, 0, List.of(), FOE_MISS.id()));
        for (int seed = 1; seed <= 50; seed++) {
            var start = battle.begin(seed, 0, "charge", charge, foes, 100, 0, true, Opening.ADVANTAGE, Map.of()).state();
            var after = accept(battle, start, new UseSkill("canto1:awakened_forward_charge", "foe1"));
            boolean hit = after.events().stream().filter(event -> "canto1:awakened_forward_charge".equals(event.get("skill_id")))
                .anyMatch(event -> "hit".equals(event.get("result")) || "critical".equals(event.get("result")));
            require(after.state().fighter("caster").rank() == (hit ? 1 : 2), "Forward Charge advances on a hit");
        }
    }

    /** Damage of one Julian thrust from {@code attacker} (rank 1) on the foe, averaged over seeds for determinism. */
    private int damage(RankedBattle battle, Unit attacker) {
        return damage(battle, attacker, dummy("foe1", 90, 0, List.of(), FOE_MISS.id()));
    }

    private int damage(RankedBattle battle, Unit attacker, Unit foe) {
        var actor = new Unit(attacker.id(), 1, attacker.stats(), 8, 8, List.of("canto1:julian_piercing_thrust"), 90,
            attacker.conditions());
        for (int seed = 1; ; seed++) {
            var start = battle.begin(seed, 0, "damage", List.of(actor),
                List.of(new Unit(foe.id(), 1, foe.stats(), 4, 5, List.of(FOE_MISS.id()), 90, foe.conditions())),
                100, 0, true, Opening.ADVANTAGE, Map.of()).state();
            var after = accept(battle, start, new UseSkill("canto1:julian_piercing_thrust", "foe1"));
            var hit = after.events().stream().filter(event -> "canto1:julian_piercing_thrust".equals(event.get("skill_id")))
                .filter(event -> "hit".equals(event.get("result"))).findFirst();
            if (hit.isPresent()) return -(int) hit.get().get("hp_delta");
            require(seed < 100, "A thrust lands within 100 seeds");
        }
    }

    private static Accepted cast(RankedBattle battle, String skill, List<Unit> party, String target, int seed) {
        var start = battle.begin(seed, 0, "cast", party, List.of(dummy("foe1", 90, 0, List.of(), FOE_MISS.id())),
            100, 0, true, Opening.ADVANTAGE, Map.of()).state();
        require("caster".equals(start.actorId()), "Caster acts first");
        return accept(battle, start, new UseSkill(skill, target));
    }

    private void matchesTheSkillArtRoster(Path art) throws Exception {
        var mapping = (Map<?, ?>) ((Map<?, ?>) ContentJson.read(Files.readString(art))).get("skills");
        require(new TreeSet<>(skills.keySet()).equals(new TreeSet<>(mapping.keySet().stream().map(String::valueOf).toList())),
            "Pack skill IDs equal the D-51 roster in skill_art.json");
    }

    private static List<String> ids(List<Unit> units) { return units.stream().map(Unit::id).toList(); }

    private static void expectIllegal(Runnable operation, String message) {
        try { operation.run(); } catch (IllegalArgumentException expected) {
            require(expected.getMessage().contains(message), "Different error: " + expected.getMessage());
            return;
        }
        throw new AssertionError("Expected validation error " + message);
    }
}
