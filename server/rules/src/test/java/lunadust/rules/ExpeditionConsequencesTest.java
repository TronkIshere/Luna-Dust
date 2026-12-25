package lunadust.rules;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static lunadust.rules.ExpeditionConsequences.*;
import static lunadust.rules.Exploration.Ending.*;
import static lunadust.rules.Exploration.ItemKind.*;

public final class ExpeditionConsequencesTest {
    private static final Gear KNIGHT_BLADE = new Gear("ada-blade", "iron_sword", GearKind.WEAPON);
    private static final Gear KNIGHT_ARMOR = new Gear("ada-armor", "coat", GearKind.ARMOR);
    private static final Gear ROGUE_BLADE = new Gear("ren-blade", "dagger", GearKind.WEAPON);
    private static final Gear ROGUE_AMULET = new Gear("ren-amulet", "charm", GearKind.TRINKET);
    private static final Gear VAULTED = new Gear("sanctuary-axe", "axe", GearKind.WEAPON);
    private static final Member ADA = new Member("ada", "Ada", "knight", "A keeper of the lantern road.",
            List.of(KNIGHT_BLADE, KNIGHT_ARMOR));
    private static final Member REN = new Member("ren", "Ren", "rogue", "They carried a token from home.",
            List.of(ROGUE_BLADE, ROGUE_AMULET));
    private static final Exploration.PackItem RATION = new Exploration.PackItem("ration", SUPPLY);
    private static final Exploration.PackItem RELIC = new Exploration.PackItem("hidden_relic", FOUND_LOOT);
    private static final Exploration.PackItem RECOVERED = new Exploration.PackItem("ren-blade", RECOVERED_GEAR);

    public static void main(String[] args) {
        var home = new Home(6, 12, List.of(VAULTED), List.of(RATION), List.of(), List.of(), List.of(), Map.of());
        var fallen = recoveryAndErrors(home);
        verifyEnding(home, fallen, FULL_EXTRACTION, 2, true);
        verifyEnding(home, fallen, PARTIAL_EXTRACTION, 2, true);
        verifyEnding(home, fallen, DESPERATE_RETREAT, 0, false);
        verifyWipe(home, fallen);
        verifyIdempotenceAndPermanentDeath(home, fallen);
        System.out.println("PASS four endings, fixed loadouts, Fallen recovery and burn, Chronicle, local idempotence, and error cases");
    }

    private static Run recoveryAndErrors(Home home) {
        var run = embark(home, "proof-1", List.of(ADA, REN));
        verifyLoadout(run, "ren", REN.loadout());
        expect("invalid_loadout", () -> verifyLoadout(run, "ren", List.of(ROGUE_BLADE)));
        expect("invalid_loadout", () -> embark(home, "bad-gear", List.of(ADA,
                new Member("other", "Other", "knight", "Another history.", List.of(KNIGHT_BLADE)))));
        expect("unknown_member", () -> recordDeath(run, "unknown", "deathblow", "room-2", "room-2:10"));

        var dead = recordDeath(run, "ren", "deathblow", "room-2", "room-2:10");
        require(recordDeath(dead, "ren", "deathblow", "room-2", "room-2:10") == dead, "same death returns unchanged run");
        expect("death_conflict", () -> recordDeath(dead, "ren", "trap", "room-4", null));
        expect("gear_unavailable", () -> recover(dead, "room-2", "ada", "ren-blade", List.of(RATION)));
        var differentBattle = recordVictory(dead, "room-2:11");
        require(recoverable(differentBattle, "room-2").isEmpty(), "later fight does not qualify old gear");
        var won = recordVictory(dead, "room-2:10");
        require(recordVictory(won, "room-2:10") == won, "duplicate victory is idempotent");
        require(recoverable(won, "room-2").stream().map(Fallen::gear).toList().equals(REN.loadout()), "won room lists fallen gear");
        expect("gear_unavailable", () -> recover(won, "room-3", "ada", "ren-blade", List.of()));
        expect("member_unavailable", () -> recover(won, "room-2", "ren", "ren-blade", List.of()));
        expect("member_unavailable", () -> recover(won, "room-2", "unknown", "ren-blade", List.of()));
        expect("invalid_pack", () -> recover(won, "room-2", "ada", "ren-blade", List.of(RECOVERED)));
        expect("pack_full", () -> recover(won, "room-2", "ada", "ren-blade", java.util.Collections.nCopies(16, RATION)));

        var packed = recover(won, "room-2", "ada", "ren-blade", List.of(RATION, RELIC));
        require(packed.pack().equals(List.of(RATION, RELIC, RECOVERED)) && packed.stressCost() == 5, "recovery costs one pack slot and stress");
        require(recoverable(packed.run(), "room-2").stream().map(Fallen::gear).toList().equals(List.of(ROGUE_AMULET)),
                "recovered gear cannot be claimed twice");
        expect("gear_unavailable", () -> recover(packed.run(), "room-2", "ada", "ren-blade", packed.pack()));
        expect("invalid_ending", () -> settle(home, packed.run(), PARTY_WIPE, packed.pack(), List.of()));
        expect("invalid_scar", () -> settle(home, packed.run(), FULL_EXTRACTION, packed.pack(), List.of(new Scar("ren", "fear"))));
        expect("invalid_pack", () -> settle(home, packed.run(), FULL_EXTRACTION,
                List.of(RATION, RECOVERED, RECOVERED), List.of()));

        var trapDeath = recordDeath(run, "ren", "trap", "room-4", null);
        require(recoverable(trapDeath, "room-4").isEmpty(), "noncombat death offers no won-fight recovery");
        require(fallenInRoom(trapDeath, "room-4").stream().map(Fallen::gear).toList().equals(REN.loadout()),
                "a corpse preserves the exact equipped gear even when there was no battle");
        require(fallenInRoom(trapDeath, "room-2").isEmpty(), "corpse gear is scoped to its room");
        require(fallenInRoom(packed.run(), "room-2").stream().map(Fallen::gear).toList().equals(List.of(ROGUE_AMULET)),
                "a recovered item is no longer on its original corpse");
        var lost = settle(home, packed.run(), FULL_EXTRACTION, List.of(RATION, RELIC), List.of()).receipt();
        require(lost.recoveredGear().isEmpty() && lost.tombstones().stream().anyMatch(item -> item.itemId().equals("ren-blade")),
                "discarded recovered gear cannot teleport home");
        return packed.run();
    }

    private static void verifyEnding(Home home, Run run, Exploration.Ending ending, int reward, boolean secure) {
        var scar = new Scar("ada", "wrathful_mark");
        var result = settle(home, run, ending, List.of(RATION, RELIC, RECOVERED), List.of(scar), 2);
        var receipt = result.receipt();
        require(result.applied() && receipt.ending() == ending && receipt.week() == 7, "one completed expedition advances one Week");
        require(receipt.lunaDustGained() == reward && receipt.lunaDust() == 12 + reward, "ending reward in local numeric LD");
        require(receipt.survivors().equals(List.of(ADA)) && receipt.survivors().getFirst().loadout().equals(ADA.loadout()),
                "survivor returns with fixed gear intact");
        require(receipt.recoveredGear().equals(List.of(ROGUE_BLADE)) && receipt.returnedPack().contains(RATION)
                && receipt.returnedPack().contains(RECOVERED), "pack supply and recovered gear survive");
        require(receipt.securedLoot().equals(secure ? List.of(RELIC) : List.of())
                && receipt.forfeitedLoot().equals(secure ? List.of() : List.of(RELIC))
                && receipt.returnedPack().contains(RELIC) == secure, "ending secures or forfeits found loot");
        require(receipt.scars().equals(List.of(scar)) && result.home().scars().contains(scar), "survivor scar kept at home");
        require(receipt.tombstones().equals(List.of(new Tombstone("proof-1", "ren-amulet", "charm", "ren", BurnSource.FALLEN, 1))),
                "unrecovered Fallen gear burns with Chronicle tombstone");
        var memorial = receipt.memorials().getFirst();
        require(memorial.memberId().equals("ren") && memorial.name().equals("Ren") && memorial.portrait().equals("rogue")
                && memorial.history().equals(REN.history()) && memorial.cause().equals("deathblow")
                && memorial.roomId().equals("room-2") && memorial.epitaph().contains("Ren"), "complete permanent memorial");
        require(result.home().storedGear().equals(List.of(VAULTED, ROGUE_BLADE)), "stored Sanctuary gear remains safe");
    }

    private static void verifyWipe(Home home, Run run) {
        var annihilated = recordDeath(run, "ada", "hunger", "room-8", null);
        var result = settle(home, annihilated, PARTY_WIPE, List.of(RATION, RELIC, RATION, RECOVERED), List.of(), 110);
        var receipt = result.receipt();
        require(result.applied() && receipt.week() == 7 && receipt.lunaDustGained() == 0 && receipt.lunaDust() == 12,
                "wipe advances Week without reward");
        require(receipt.survivors().isEmpty() && receipt.returnedPack().isEmpty() && receipt.securedLoot().isEmpty()
                && receipt.forfeitedLoot().equals(List.of(RELIC)) && receipt.recoveredGear().isEmpty(), "wipe forfeits unsecured loot");
        require(receipt.tombstones().size() == 5 && receipt.tombstones().stream().anyMatch(item -> item.itemId().equals("ration")
                && item.source() == BurnSource.PACK_WIPE && item.quantity() == 2), "carried home supplies burn with exact quantity");
        require(receipt.tombstones().stream().anyMatch(item -> item.itemId().equals("ren-blade")
                && item.source() == BurnSource.RECOVERED_WIPE), "recovered gear burns if nobody gets home");
        require(receipt.tombstones().stream().noneMatch(item -> item.itemId().equals(RELIC.id())
                || item.itemId().equals(VAULTED.id())), "never-owned loot and Sanctuary storage are excluded from burns");
        require(receipt.memorials().size() == 2 && result.home().storedGear().equals(home.storedGear())
                && result.home().storedPack().equals(home.storedPack()), "wipe preserves memorials and never touches Sanctuary stock");
        expect("invalid_ending", () -> settle(home, annihilated, DESPERATE_RETREAT, List.of(), List.of()));
    }

    private static void verifyIdempotenceAndPermanentDeath(Home home, Run run) {
        var incoming = new ArrayList<>(List.of(RATION, RELIC, RECOVERED));
        var settled = settle(home, run, FULL_EXTRACTION, incoming, List.of(), 2);
        var repeated = settle(settled.home(), run, FULL_EXTRACTION, incoming, List.of(), 2);
        require(!repeated.applied() && repeated.home() == settled.home() && repeated.receipt() == settled.receipt(),
                "reapplying settlement changes no funds, Week, storage, or journal");
        expect("settlement_conflict", () -> settle(settled.home(), run, PARTIAL_EXTRACTION, incoming, List.of()));
        expect("settlement_conflict", () -> settle(settled.home(), run, FULL_EXTRACTION, incoming, List.of(), 4));
        incoming.clear();
        require(settled.receipt().returnedPack().size() == 3, "settlement snapshots are immutable");
        expect("member_unavailable", () -> embark(settled.home(), "new", List.of(REN)));
        expect("invalid_loadout", () -> embark(settled.home(), "new", List.of(new Member("ria", "Ria", "rogue",
                "Another history.", List.of(ROGUE_AMULET)))));
        var nextRun = embark(settled.home(), "new", List.of(ADA));
        var next = settle(settled.home(), nextRun, PARTIAL_EXTRACTION, List.of(), List.of());
        require(next.home().week() == 8 && next.home().lunaDust() == 14, "An unmined expedition only advances the Week");
        require(!settle(next.home(), run, FULL_EXTRACTION, List.of(RATION, RELIC, RECOVERED), List.of(), 2).applied(),
                "old receipt stays idempotent after another expedition");
    }

    private static void expect(String code, Runnable action) {
        try {
            action.run();
        } catch (RuleError error) {
            require(code.equals(error.code()), "Expected " + code + ", got " + error.code());
            return;
        }
        throw new AssertionError("Expected " + code);
    }

    private static void require(boolean condition, String detail) {
        if (!condition) throw new AssertionError(detail);
    }
}
