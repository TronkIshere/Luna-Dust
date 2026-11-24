package lunadust.rules;

import lunadust.content.ContentCatalog.Skill;
import lunadust.content.ContentCatalog.Unit;

/** Provisional GDD Â§6.2 formula order for the P2 physical attack. */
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
        return protect(critical(physical(roll, skillPercent, strength), critical), protection);
    }

    static long physical(int roll, int skillPercent, int attribute) {
        return Math.max(1, roll * (long) skillPercent * (100 + 3L * (attribute - 10)) / 10000);
    }

    static long magic(int roll, int intelligence) {
        return Math.max(1, roll * (100 + 4L * (intelligence - 10)) / 100);
    }

    static long healing(int roll, int wisdom) {
        return Math.max(0, roll * (100 + 3L * (wisdom - 10)) / 100);
    }

    static long critical(long amount, boolean critical) {
        return critical ? amount * 3 / 2 : amount;
    }

    static int protect(long damage, int protection) {
        return Math.toIntExact((damage * (100 - clamp(protection, 0, 60)) + 99) / 100);
    }

    public static int deathblowResistance(Unit target) {
        return clamp(target.deathblowResistance(), 10, 60);
    }

    public static boolean survivesDeathblow(int roll, Unit target) {
        return roll <= deathblowResistance(target);
    }

    static int effectChance(int chance, int resistance) {
        return clamp(chance - resistance, 5, 95);
    }

    static int clamp(int value, int min, int max) {
        return Math.min(max, Math.max(min, value));
    }
}
