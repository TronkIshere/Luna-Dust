package lunadust.rules;

import lunadust.content.ContentCatalog;
import lunadust.content.ContentCatalog.Skill;
import lunadust.content.ContentCatalog.Unit;

import java.nio.file.Path;
import java.util.List;

/** Combat formula ordering and clamps shared by the ranked battle. */
public final class CombatRulesTest {
    public static void main(String[] args) throws Exception {
        formulas(ContentCatalog.load(Path.of(args[0])));
        System.out.println("PASS combat formula ordering and clamping");
    }

    private static void formulas(ContentCatalog content) {
        Unit actor = content.characters.get("scout");
        Unit target = content.enemies.get("foe");
        Skill strike = content.skills.get("strike");
        require(CombatMath.hitPercent(actor, strike, target, 0, 0) == 78, "Base hit");
        require(CombatMath.hitPercent(actor, strike, target, 0, -90) == 5, "Hit lower clamp");
        require(CombatMath.hitPercent(actor, strike, target, 0, 90) == 95, "Hit upper clamp");
        require(CombatMath.critPercent(actor, strike, -3, 0) == 6, "Negative luck truncation");
        require(CombatMath.critPercent(actor, strike, 0, 100) == 40, "Crit upper clamp");
        require(CombatMath.critPercent(actor, strike, 0, -100) == 0, "Crit lower clamp");
        require(CombatMath.damage(7, 80, 12, true, 31) == 5, "Damage truncates, then crit truncates, then PROT rounds up");
        require(CombatMath.damage(5, 100, 10, false, 75) == 2, "PROT upper clamp");
        require(CombatMath.damage(5, 100, 10, false, -20) == 5, "PROT lower clamp");
        require(CombatMath.damage(0, 0, 1, false, 60) == 1, "Damage lower clamp");
        require(CombatMath.survivesDeathblow(30, target) && !CombatMath.survivesDeathblow(31, target),
                "Deathblow inclusive threshold");
        var weak = new Unit(1, 0, 0, 0, 0, 0, 0, 0, List.of("claw"));
        var strong = new Unit(1, 0, 0, 0, 0, 100, 0, 0, List.of("claw"));
        require(CombatMath.deathblowResistance(weak) == 10 && CombatMath.deathblowResistance(strong) == 60,
                "Deathblow clamps");
    }

    private static void require(boolean checked, String failure) {
        if (!checked) {
            throw new AssertionError(failure);
        }
    }
}
