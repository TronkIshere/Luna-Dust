package lunadust.rules;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static lunadust.rules.CharacterRules.*;
import static lunadust.rules.CharacterRulesTest.accept;
import static lunadust.rules.CharacterRulesTest.dummy;
import static lunadust.rules.CharacterRulesTest.require;
import static lunadust.rules.RankedBattle.*;

/**
 * Reproducible benchmark: 25,000 level-one recruits per role, each with matched starter equipment. An optional second
 * argument (content/cantos/canto_01/classes.json) runs it on the five Canto I classes (#105).
 */
public final class RecruitBalanceTest {
    private static final int PER_CLASS = 25_000;
    private static final int BATTLE_SEEDS = 256;
    private static final Skill WARD_STRIKE = new Skill("benchmark_ward_strike", Kind.STRENGTH, Target.OPPONENT,
        Set.of(1), Set.of(2), 85, 0, 100, 0, 0, 0, List.of(), Displacement.NONE);

    private RecruitBalanceTest() {}

    public static void main(String[] args) throws Exception {
        var catalog = args.length > 1 ? CharacterRules.load(Path.of(args[0]), Path.of(args[1]))
            : CharacterRules.load(Path.of(args[0]));
        String prefix = args.length > 1 ? "canto1:" : "";
        int recruits = 0;
        int simulations = 0;
        System.out.println("class\tsamples\tsignatures\tsimulations\tmin\tmin_seed\tmax\tmax_seed\tratio");
        for (ClassId role : catalog.classIds()) {
            var signatures = new HashMap<List<Integer>, Integer>();
            var loadout = catalog.starterLoadout(role);
            var base = catalog.definition(role).birthStats();
            int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE, minSeed = 0, maxSeed = 0;
            for (int index = 0; index < PER_CLASS; index++) {
                int seed = role.ordinal() * PER_CLASS + index + 1;
                var recruit = catalog.recruit(role, "candidate", seed);
                int offsets = 0;
                for (Attribute attribute : Attribute.values()) {
                    int offset = recruit.attributes().get(attribute) - base.get(attribute);
                    require(Math.abs(offset) <= 2, "An individual recruit attribute escaped the bell-curve bounds");
                    offsets += offset;
                }
                require(offsets >= -3 && offsets <= 5, "A recruit escaped the total attribute guardrail");
                var prepared = catalog.prepare(recruit, loadout, role == ClassId.KNIGHT ? "ward" : "");
                var key = signature(role, prepared.unit());
                int score = signatures.computeIfAbsent(key, ignored -> score(catalog, role, prepared, prefix));
                if (score < min) { min = score; minSeed = seed; }
                if (score > max) { max = score; maxSeed = seed; }
            }
            recruits += PER_CLASS;
            simulations += signatures.size() * BATTLE_SEEDS;
            System.out.printf(Locale.ROOT, "%s\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%.6f%n",
                role.name().toLowerCase(Locale.ROOT), PER_CLASS, signatures.size(), signatures.size() * BATTLE_SEEDS,
                min, minSeed, max, maxSeed, (double) max / min);
            // Check the exact inequality before formatting the ratio.
            require(min > 0 && 4L * max <= 5L * min, "Recruit power exceeds 1.25 for " + role);
        }
        require(recruits == PER_CLASS * catalog.classIds().size(), "Sample count");
        System.out.printf("PASS %d recruits, %d ranked-battle runs, fixed encounter seeds 1..%d%n",
            recruits, simulations, BATTLE_SEEDS);
    }

    private static List<Integer> signature(ClassId role, Unit unit) {
        var stats = unit.stats();
        return switch (role) {
            // The SPD-100 ward acts first and passes. The Knight's health, protection, and
            // dodge then affect party HP after the foe's single attack and possible Guard redirect.
            case KNIGHT -> List.of(stats.protection(), stats.dodge(), unit.hp());
            // Two-action trials end on the cast and the static targets do not attack. DEX and LCK
            // affect hit/crit and, for the Rogue, weapon damage; INT/WIS govern the corresponding spell.
            case ROGUE -> List.of(stats.dexterity(), stats.luck(), stats.weaponAccuracy(), stats.weaponCrit(),
                unit.weaponMin(), unit.weaponMax());
            case BARBER_SURGEON, PRIESTESS -> List.of(stats.wisdom(), stats.luck(), stats.weaponCrit());
            case DUSTREADER -> List.of(stats.dexterity(), stats.intelligence(), stats.luck(),
                stats.weaponAccuracy(), stats.weaponCrit());
        };
    }

    private static int score(CharacterRules catalog, ClassId role, Prepared candidate, String prefix) {
        Unit hero = candidate.unit();
        var party = switch (role) {
            case KNIGHT -> List.of(hero, new Unit("ward", 1,
                new Stats(2, 1, 10, 10, 10, 10, 10, 10, 100, 0, 0, 0, 0, 0, Map.of()),
                4, 5, List.of(), 10, List.of()));
            case ROGUE -> List.of(hero);
            case BARBER_SURGEON, PRIESTESS -> List.of(dummy("ward", 0, 100, List.of()), hero);
            case DUSTREADER -> List.of(dummy("ward", 90, 100, List.of()), hero);
        };
        var foe = switch (role) {
            case KNIGHT -> new Unit("foe", 1,
                new Stats(80, 1, 10, 10, 10, 10, 10, 10, 0, 0, 0, 0, 0, 0, Map.of()),
                9, 12, List.of(WARD_STRIKE.id()), 90, List.of());
            case ROGUE -> dummy("foe", 90, 0, List.of(new Condition(Status.MARK, hero.id(), 2, 0, 1)));
            default -> dummy("foe", 90, 0, List.of());
        };
        var skills = new ArrayList<>(catalog.combatSkills());
        skills.add(WARD_STRIKE);
        var authority = new RankedBattle(skills, List.of(), 0, catalog.combatFeatures(List.of(candidate)));
        String selected = prefix + switch (role) {
            case KNIGHT -> "knight_interpose";
            case ROGUE -> "rogue_backstab";
            case BARBER_SURGEON -> "barber_field_surgery";
            case DUSTREADER -> "dust_pale_bolt";
            case PRIESTESS -> "priestess_mending";
        };
        boolean heals = role == ClassId.BARBER_SURGEON || role == ClassId.PRIESTESS;
        String target = role == ClassId.KNIGHT || heals ? "ward" : "foe";
        int total = 0;
        int redirects = 0;
        for (int seed = 1; seed <= BATTLE_SEEDS; seed++) {
            var state = authority.begin(seed, 0, "benchmark", party, List.of(foe), 75, 0, false,
                Opening.ADVANTAGE, Map.of()).state();
            if (state.actorId().equals("ward")) state = accept(authority, state, new Pass()).state();
            require(state.actorId().equals(hero.id()), "Benchmark changed who can act");
            var cast = accept(authority, state, new UseSkill(selected, target));
            if (role == ClassId.KNIGHT) {
                require(cast.events().stream().anyMatch(event -> WARD_STRIKE.id().equals(event.get("skill_id"))),
                    "Knight scenario did not resolve its incoming attack");
                redirects += (int) cast.characterSignals().stream()
                    .filter(signal -> signal.kind() == CharacterCombat.Hook.OATH_WARD_PROTECTED).count();
                total += cast.state().fighter(hero.id()).hp() + cast.state().fighter("ward").hp();
                continue;
            }
            total += cast.events().stream().filter(event -> "action_resolved".equals(event.get("type")))
                .filter(event -> selected.equals(event.get("skill_id")))
                .mapToInt(event -> heals ? (int) event.get("hp_delta") : -(int) event.get("hp_delta")).sum();
        }
        if (role == ClassId.KNIGHT) require(redirects > 0, "Benchmark did not protect the ward");
        return total;
    }
}
