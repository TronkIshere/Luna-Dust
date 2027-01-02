package lunadust.runtime;

import java.util.List;
import java.util.Map;
import lunadust.rules.RankedBattle;

/**
 * #521: how a dungeon grows with the difficulty tier (Easy, Medium, Hard, Hell). The values bring a competent solo crew
 * of the tier's usual level near its casualty target ({@link lunadust.rules.DungeonRisk}).
 * A change here needs a new layout version: a recorded run must replay with the foes it met.
 */
final class DungeonTier {
    private static final List<Integer> BOSS_HP_PERCENT = List.of(100, 110, 120, 130);
    /** These two bosses alone passed the Easy target. */
    private static final Map<String, Integer> EASY_BOSS_DAMAGE = Map.of(OssuaryDungeon.BOSS, -8, RiptideDungeon.BOSS, -10);
    /** Average foes in a fight on the road, in percent: 150 is one or two, drawn once per run. */
    private static final Map<String, List<Integer>> PATROL_PERCENT = Map.of(
            OssuaryDungeon.BOSS, List.of(100, 100, 150, 180),
            MoonwatchDungeon.BOSS, List.of(100, 200, 245, 280),
            RiptideDungeon.BOSS, List.of(100, 100, 160, 200),
            TidewardenDungeon.BOSS, List.of(100, 160, 260, 300));

    private DungeonTier() {}

    /** Foes in this run's patrols. {@code roll} is 0-99. */
    static int patrol(String boss, String tier, int roll) {
        int percent = PATROL_PERCENT.get(boss).get(rank(tier));
        return percent / 100 + (roll < percent % 100 ? 1 : 0);
    }

    /** The boss at this tier. Its summons and companions keep their authored strength. */
    static RankedBattle.Unit boss(RankedBattle.Unit unit, String boss, String tier) {
        if (!unit.id().equals("foe_" + boss)) return unit;
        return resize(unit, BOSS_HP_PERCENT.get(rank(tier)), rank(tier) == 0 ? EASY_BOSS_DAMAGE.getOrDefault(boss, 0) : 0);
    }

    static RankedBattle.Unit resize(RankedBattle.Unit unit, int hpPercent, int damage) {
        var s = unit.stats();
        int max = (s.maxHp() * hpPercent + 50) / 100;
        var stats = new RankedBattle.Stats(s.classHp() + max - s.maxHp(), s.level(), s.vitality(), s.strength(),
                s.dexterity(), s.intelligence(), s.wisdom(), s.luck(), s.speed(), s.weaponAccuracy(),
                s.weaponCrit(), s.dodge(), s.protection(), s.deathblowBonus(), s.resistance());
        return new RankedBattle.Unit(unit.id(), unit.size(), stats, unit.weaponMin() + damage, unit.weaponMax() + damage,
                unit.skills(), max, unit.conditions());
    }

    private static int rank(String tier) { return ExpeditionContent.TIERS.indexOf(tier); }
}
