package lunadust.runtime;

import lunadust.rules.Exploration;

record ExpeditionReward(int gold, int dust) {
    static ExpeditionReward earned(Exploration.Ending ending, boolean guildQuest, boolean bossDefeated,
                                   boolean winningRoll, int victories, boolean securedLoot) {
        if (!ending.securesLoot()) return new ExpeditionReward(0, 0);
        boolean full = ending == Exploration.Ending.FULL_EXTRACTION;
        int gold = 8 * victories;
        if (full) gold += 100;
        else if (victories > 0 || securedLoot) gold += 40;
        if (full && guildQuest) gold += 50;
        return new ExpeditionReward(gold, full && !guildQuest && bossDefeated && winningRoll ? 2 : 0);
    }
}
