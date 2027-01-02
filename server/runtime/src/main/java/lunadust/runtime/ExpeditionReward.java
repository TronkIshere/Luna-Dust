package lunadust.runtime;

import lunadust.rules.Exploration;

final class ExpeditionReward {
    static final int QUEST_GOLD = 50;

    private ExpeditionReward() {}

    static int gold(Exploration.Ending ending, boolean guildQuest, int victories, boolean securedLoot) {
        if (!ending.securesLoot()) return 0;
        boolean full = ending == Exploration.Ending.FULL_EXTRACTION;
        int gold = 8 * victories;
        if (full) gold += 100;
        else if (victories > 0 || securedLoot) gold += 40;
        if (full && guildQuest) gold += QUEST_GOLD;
        return gold;
    }
}
