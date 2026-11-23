package lunadust.rules;

import lunadust.content.ContentCatalog.Skill;
import lunadust.content.ContentCatalog.Unit;

/** Provisional GDD §6.2 formula order for the P2 physical attack. */
public final class CombatMath {
    private CombatMath() {}

    public static int hitPercent(Unit actor, Skill skill, Unit target, int dexterityModifier, int light) {
        return clamp(actor.accuracy() + skill.accuracyBonus() + dexterityModifier + light
                - target.dodge(), 5, 95);
    }

    public static int critPercent(Unit actor, Skill skill, int luckModifier, int light) {
        return clamp(actor.crit() + skill.critBonus() + luckModifier / 2 + light, 0, 40);
    }

    public static int damage(int roll, int skillPercent, int strength, boolean critical, int protection) {
        long base = Math.max(1, roll * (long) skillPercent * (100 + 3 * (strength - 10)) / 10000);
        long multiplied = critical ? base * 3 / 2 : base;
        return Math.toIntExact((multiplied * (100 - clamp(protection, 0, 60)) + 99) / 100);
    }

    public static int deathblowResistance(Unit target) {
        return clamp(target.deathblowResistance(), 10, 60);
    }

    public static boolean survivesDeathblow(int roll, Unit target) {
        return roll <= deathblowResistance(target);
    }

    private static int clamp(int value, int min, int max) {
        return Math.min(max, Math.max(min, value));
    }
}
