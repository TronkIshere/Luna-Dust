package lunadust.rules;

import static lunadust.rules.CharacterRules.Temperament.*;
import static lunadust.rules.StressMind.*;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class StressMindTest {
    public static void main(String[] args) {
        var profile = new Profile("scout", FIGHT, 10, 100, 0);
        check(initial(0).tier() == Tier.CALM && initial(24).tier() == Tier.CALM, "Calm boundary");
        check(initial(25).tier() == Tier.UNEASY && initial(49).tier() == Tier.UNEASY, "Uneasy boundary");
        check(initial(50).tier() == Tier.DISTRESSED && initial(74).tier() == Tier.DISTRESSED, "Distressed boundary");
        check(initial(75).tier() == Tier.FRAYING && initial(99).tier() == Tier.FRAYING, "Fraying boundary");
        var expected = new EnumMap<CharacterRules.Temperament, Affliction>(CharacterRules.Temperament.class);
        expected.putAll(Map.of(FIGHT, Affliction.WRATHFUL, FLIGHT, Affliction.PARANOID,
                FREEZE, Affliction.HAUNTED, FAWN, Affliction.DEVOTED));
        var clarities = new HashSet<Clarity>();
        for (var entry : expected.entrySet()) {
            var subject = new Profile("scout", entry.getKey(), 10, 100, 0);
            var direct = findBreak(subject, Source.ALLY_DIED, false);
            var indirect = findBreak(subject, Source.HUNGER, false);
            check(direct.state().affliction() == entry.getValue() && indirect.state().affliction() == entry.getValue(),
                    "Temperament selects " + entry.getValue());
            check(direct.state().breakSource() == Source.ALLY_DIED && indirect.state().breakSource() == Source.HUNGER
                    && direct.state().stress() == 70 && indirect.state().stress() == 70, "Track source and reset affliction");
            check(!direct.state().directive().equals(indirect.state().directive()), "Source changes the affliction directive");
            check(direct.events().stream().anyMatch(event -> event.type().equals("stress_break")
                    && event.data().get("affliction").equals(entry.getValue().name().toLowerCase(java.util.Locale.ROOT))),
                    "The player-visible event carries the chosen affliction");
            for (var source : List.of(Source.ALLY_DIED, Source.HUNGER)) {
                var result = findBreak(subject, source, true);
                var clarity = result.state().clarity();
                clarities.add(clarity);
                check(result.state().stress() == 40 && result.state().breakSource() == source
                        && result.events().stream().anyMatch(event -> event.type().equals("stress_break")
                        && event.data().containsKey("clarity")), "Clarity reset and source event");
            }
        }
        check(clarities.equals(Set.of(Clarity.LUCID, Clarity.KINDLED)), "Both prototype clarity outcomes exercised");
        var afflicted = findBreak(profile, Source.ALLY_DIED, false).state();
        var raised = apply(afflicted, profile, 18, new Impact(Source.ENEMY_STRESS, 15), 11, 2);
        var collapsed = apply(raised.state(), profile, 18, Impact.fixed(Source.ALLY_DIED), 11, 3);
        check(collapsed.hp() == 0 && collapsed.state().collapsed(), "Second threshold reaches Last Breath");
        check(collapsed.events().stream().anyMatch(event -> event.type().equals("stress_collapse"))
                && collapsed.events().stream().anyMatch(event -> event.type().equals("last_breath")),
                "Collapse emits public events");
        var recovered = apply(initial(22), profile, 18, new Impact(Source.CAMP, -5), 11, 1);
        check(recovered.state().stress() == 17 && recovered.hp() == 18, "Camp and other relief reduce stress");
        var safe = apply(initial(2), profile, 18, Impact.fixed(Source.LANDING_CRIT), 11, 1);
        check(safe.state().stress() == 0, "Landing crit relief clamps at zero");
        var threatened = apply(initial(30), profile, 18, Impact.fixed(Source.TAKING_CRIT), 11, 1);
        check(threatened.state().stress() == 38, "Receiving a crit adds eight stress");
        var resilient = new Profile("scout", FIGHT, 13, 75, 4);
        check(clarityChance(resilient) == 17
                && apply(initial(30), resilient, 18, Impact.fixed(Source.TAKING_CRIT), 11, 1).state().stress() == 36,
                "Wisdom, clarity bonus and stress resistance apply separately");
        check(apply(initial(30), resilient, 18, Impact.fixed(Source.DESPERATE_RETREAT), 11, 1).state().stress() == 45,
                "Desperate Retreat always adds its specified fifteen stress");
        verifyTics(profile);
        verifyProjection(profile);
        invalid(() -> new Profile("scout", FIGHT, 10, -101, 0));
        invalid(() -> initial(100));
        invalid(() -> new Impact(Source.DARKNESS, 3));
        invalid(() -> Impact.fixed(Source.HUNGER));
        invalid(() -> apply(initial(70), profile, -1, Impact.fixed(Source.TAKING_CRIT), 11, 1));
        invalid(() -> apply(initial(70), profile, 18, Impact.fixed(Source.TAKING_CRIT), 11, 0));
        System.out.println("PASS stress tiers, all prototype breaks, collapse, relief, seeded tics and safe intent projection");
    }

    private static Applied findBreak(Profile profile, Source source, boolean clarity) {
        var impact = source == Source.HUNGER ? new Impact(source, 5) : Impact.fixed(source);
        for (int seed = 1; seed <= 256; seed++) {
            var first = apply(initial(99), profile, 18, impact, seed, 1);
            if ((first.state().clarity() != null) == clarity) {
                check(first.equals(apply(initial(99), profile, 18, impact, seed, 1)), "Break replay");
                return first;
            }
        }
        throw new AssertionError("Could not find expected Break for " + source);
    }

    private static void verifyTics(Profile profile) {
        int distressed = 0;
        int fraying = 0;
        for (int seed = 1; seed <= 1000; seed++) {
            check(tic(initial(49), profile, seed, 1).isEmpty(), "Uneasy does not tic");
            var lower = tic(initial(50), profile, seed, 1);
            var upper = tic(initial(75), profile, seed, 1);
            if (lower.isPresent()) distressed++;
            if (upper.isPresent()) fraying++;
            check(upper.equals(tic(initial(75), profile, seed, 1)), "Tic roll replay");
        }
        check(distressed >= 75 && distressed <= 130 && fraying >= 160 && fraying <= 240,
                "Expected 10% and 20% tic bands over fixed seeds");
    }

    private static void verifyProjection(Profile profile) {
        var lethal = new Intent("warden", IntentKind.ATTACK, "iron_blow", "dying_scout");
        var normal = new Intent("shade", IntentKind.ATTACK, "secret_strike", "healthy_scout");
        var intents = List.of(lethal, normal);
        var protectedTargets = Set.of("dying_scout");
        var normalFrame = project(initial(80), profile, intents, protectedTargets, true, 11, 1);
        check(normalFrame.frame() == Frame.NORMAL, "Truth-revealing skill restores the normal view");
        var projection = project(initial(80), profile, intents, protectedTargets, false, 11, 1);
        check(projection.frame() == Frame.FRACTURED && projection.equals(
                project(initial(80), profile, intents, protectedTargets, false, 11, 1)), "Fracture is deterministic");
        var warnings = projection.intents().stream().map(VisibleIntent::payload).toList();
        check(warnings.getFirst().get("target_id").equals("dying_scout")
                && warnings.getFirst().get("intent_type").equals("attack"), "Last Breath attack stays explicit");
        check(!warnings.getLast().get("intent_type").equals("attack")
                && !warnings.getLast().containsKey("skill_id") && !warnings.getLast().containsKey("target_id"),
                "The forged intent omits the true skill and target");
        check(project(initial(80), profile, List.of(lethal), protectedTargets, false, 11, 1).frame() == Frame.NORMAL,
                "No distortion when the only enemy threatens a Last Breath ally");
        var dark = project(initial(80), profile, intents, protectedTargets, false, false, 11, 1);
        check(dark.intents().getFirst().payload().get("target_id").equals("dying_scout"),
                "Darkness also preserves the lethal warning");
        // #240: an enemy acting last this round and first next round carries two intents, projected in order.
        check(project(initial(80), profile, List.of(lethal, lethal), protectedTargets, false, 11, 1).intents().size() == 2,
                "An enemy that acts twice before the next party decision shows both intents");
    }

    private static void invalid(Runnable action) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError("Expected a documented input validation error");
    }

    private static void check(boolean result, String message) {
        if (!result) throw new AssertionError(message);
    }
}
