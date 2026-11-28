package lunadust.server.trade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import java.util.Set;
import lunadust.rules.ExpeditionConsequences.GearKind;
import lunadust.runtime.TradeInventory;
import org.junit.jupiter.api.Test;

class ItemLockTest {
    @Test
    void journalReadsOldItemsAndPreservesLocks() {
        var old = new TradeInventory(Map.of("blade", new TradeInventory.Item("sword", GearKind.WEAPON, null, false)),
                Map.of(), Set.of(), 0);
        assertNull(TradeInventory.read(old.snapshot()).gear().get("blade").lockedBy());
        var locked = new TradeInventory(Map.of("blade", new TradeInventory.Item("sword", GearKind.WEAPON, null, false, "bridge:1")),
                Map.of(), Set.of(), 0);
        assertEquals(locked, TradeInventory.read(locked.snapshot()));
    }

    @Test
    void tradeRejectsLockedItemAndKeepsUnrelatedLockInSnapshot() {
        var gear = new TradeExchange.Gear("sword", GearKind.WEAPON, null, false, false, "bridge:1");
        var owner = new TradeExchange.Company(Map.of("blade", gear), Map.of(), 5, 20, Set.of(), 0);
        var peer = new TradeExchange.Company(Map.of(), Map.of(), 5, 20, Set.of(), 0);
        var empty = new TradeExchange.Contribution(Set.of(), Map.of(), 0);
        var blade = new TradeExchange.Contribution(Set.of("blade"), Map.of(), 0);
        var rejected = assertThrows(TradeExchange.Rejected.class, () -> TradeExchange.exchange(owner, blade, peer, empty, id -> true));
        assertEquals(TradeExchange.Reason.INELIGIBLE_ITEM, rejected.reason);
        var dust = new TradeExchange.Contribution(Set.of(), Map.of(), 1);
        var result = TradeExchange.exchange(owner, dust, peer, empty, id -> true);
        assertEquals("bridge:1", result.first().inventory().gear().get("blade").lockedBy());
    }
}
