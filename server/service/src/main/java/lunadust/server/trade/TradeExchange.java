package lunadust.server.trade;

import java.util.HashMap;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import lunadust.rules.ExpeditionConsequences.GearKind;
import lunadust.runtime.TradeInventory;
import lunadust.runtime.ForgeWear;

/** Computes one revalidated exchange after both account inventories are locked. The caller persists both sides and LD atomically. */
final class TradeExchange {
    enum Reason { STALE_OWNERSHIP, INELIGIBLE_ITEM, INSUFFICIENT_CAPACITY, INSUFFICIENT_BALANCE, EMPTY_TRADE }

    static final class Rejected extends RuntimeException {
        final Reason reason;

        Rejected(Reason reason) {
            super(reason.name());
            this.reason = reason;
        }
    }

    record Gear(String template, GearKind kind, String equippedMember, boolean bound, boolean away, String lockedBy, ForgeWear wear) {
        Gear(String template, GearKind kind, String equippedMember, boolean bound, boolean away, String lockedBy) {
            this(template, kind, equippedMember, bound, away, lockedBy, null);
        }
        Gear(String template, GearKind kind, String equippedMember, boolean bound, boolean away) {
            this(template, kind, equippedMember, bound, away, null);
        }

        Gear transfer() {
            return new Gear(template, kind, null, bound, away, lockedBy, wear);
        }
    }

    record Company(Map<String, Gear> gear, Map<String, Integer> supplies, long dust, int packSlots,
                   Set<String> issuedRoster, int observedSettlements) {
        Company {
            gear = Map.copyOf(gear);
            supplies = Map.copyOf(supplies);
            issuedRoster = Set.copyOf(issuedRoster);
            if (dust < 0 || packSlots < 0 || supplies.values().stream().anyMatch(quantity -> quantity <= 0)) {
                throw new IllegalArgumentException("Invalid account inventory snapshot");
            }
        }

        // One free gear instance or fungible supply stack occupies one slot. Equipped items are outside the pack.
        long packUsed() {
            return gear.values().stream().filter(item -> item.equippedMember() == null).count() + supplies.size();
        }

        TradeInventory inventory() {
            var items = new HashMap<String, TradeInventory.Item>();
            gear.forEach((id, item) -> items.put(id, new TradeInventory.Item(item.template(), item.kind(), item.equippedMember(), item.bound(), item.lockedBy(), item.wear())));
            return new TradeInventory(items, supplies, issuedRoster, observedSettlements);
        }
    }

    record Contribution(Set<String> gear, Map<String, Integer> supplies, long dust) {
        Contribution {
            gear = Set.copyOf(gear);
            supplies = Map.copyOf(supplies);
            if (dust < 0 || supplies.values().stream().anyMatch(quantity -> quantity <= 0)) {
                throw new IllegalArgumentException("Invalid contribution");
            }
        }

        boolean empty() {
            return gear.isEmpty() && supplies.isEmpty() && dust == 0;
        }
    }

    /** The signed first-account LD change. Record balanced inverse ledger legs only when it is nonzero. */
    record Outcome(Company first, Company second, long firstDustChange) {}

    static Outcome exchange(Company first, Contribution fromFirst, Company second, Contribution fromSecond,
                            Predicate<String> tradeable) {
        if (fromFirst.empty() && fromSecond.empty()) throw new Rejected(Reason.EMPTY_TRADE);
        if (!Collections.disjoint(first.gear().keySet(), second.gear().keySet())) throw new Rejected(Reason.STALE_OWNERSHIP);
        validate(first, fromFirst, tradeable);
        validate(second, fromSecond, tradeable);
        Company nextFirst = receipt(first, fromFirst, second, fromSecond);
        Company nextSecond = receipt(second, fromSecond, first, fromFirst);
        return new Outcome(nextFirst, nextSecond, fromSecond.dust() - fromFirst.dust());
    }

    private static void validate(Company owner, Contribution lines, Predicate<String> tradeable) {
        if (owner.dust() < lines.dust()) throw new Rejected(Reason.INSUFFICIENT_BALANCE);
        for (String id : lines.gear()) {
            Gear item = owner.gear().get(id);
            if (item == null) throw new Rejected(Reason.STALE_OWNERSHIP);
            if (item.away() || item.bound() || item.lockedBy() != null || !tradeable.test(item.template())) throw new Rejected(Reason.INELIGIBLE_ITEM);
        }
        for (var line : lines.supplies().entrySet()) {
            if (owner.supplies().getOrDefault(line.getKey(), 0) < line.getValue()) throw new Rejected(Reason.STALE_OWNERSHIP);
            if (!tradeable.test(line.getKey())) throw new Rejected(Reason.INELIGIBLE_ITEM);
        }
    }

    private static Company receipt(Company owner, Contribution outgoing, Company peer, Contribution incoming) {
        var gear = new HashMap<>(owner.gear());
        outgoing.gear().forEach(gear::remove);
        for (String id : incoming.gear()) {
            if (gear.putIfAbsent(id, peer.gear().get(id).transfer()) != null) throw new Rejected(Reason.STALE_OWNERSHIP);
        }
        var supplies = new HashMap<>(owner.supplies());
        for (var line : outgoing.supplies().entrySet()) {
            supplies.compute(line.getKey(), (key, previous) -> previous.equals(line.getValue()) ? null : previous - line.getValue());
        }
        try {
            incoming.supplies().forEach((id, quantity) -> supplies.merge(id, quantity, Math::addExact));
        } catch (ArithmeticException overflow) {
            throw new Rejected(Reason.INSUFFICIENT_CAPACITY);
        }
        long dust;
        try {
            dust = Math.addExact(owner.dust() - outgoing.dust(), incoming.dust());
        } catch (ArithmeticException overflow) {
            throw new Rejected(Reason.INSUFFICIENT_BALANCE);
        }
        var result = new Company(gear, supplies, dust, owner.packSlots(), owner.issuedRoster(), owner.observedSettlements());
        if (result.packUsed() > result.packSlots()) throw new Rejected(Reason.INSUFFICIENT_CAPACITY);
        return result;
    }

    private TradeExchange() {}
}
