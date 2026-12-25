package lunadust.runtime;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import lunadust.rules.Exploration;
import lunadust.rules.ForgeSupplies;
import lunadust.rules.RankedBattle;
import lunadust.rules.StressMind;

/** Accepts shared combat using the same exploration transition as a solo ranked encounter. */
final class CoopExplorationBridge {
    record Entry(Exploration.State initiator, Exploration.State peer) {}

    private CoopExplorationBridge() {}

    static Entry joinAtTrigger(Exploration.State initiator, Exploration.State peer) {
        if (initiator.pendingEncounter() == null || initiator.ending() != null || peer.ending() != null
                || peer.pendingEncounter() != null || !sameLayout(initiator, peer) || !initiator.roomId().equals(peer.roomId())) {
            throw new IllegalStateException("Peer is outside this encounter's opening support range");
        }
        var encounter = initiator.pendingEncounter();
        var shared = new Exploration.PendingEncounter(encounter.id(), encounter.opening(), encounter.sealed() || peer.previousRoom() == null);
        return new Entry(copy(initiator, initiator.resolved(), shared), copy(peer, peer.resolved(), shared));
    }

    static Exploration.Accepted resolve(Exploration engine, Exploration.State before, long account, RankedBattle.State battle,
                                        List<CoopPartyRules.Actor> owners, Map<String, StressMind.State> minds, int bandagesSpent) {
        return resolve(engine, before, account, battle, owners, minds, bandagesSpent, 0);
    }

    static Exploration.Accepted resolve(Exploration engine, Exploration.State before, long account, RankedBattle.State battle,
                                        List<CoopPartyRules.Actor> owners, Map<String, StressMind.State> minds,
                                        int bandagesSpent, int oilSpent) {
        return resolve(engine, before, account, battle, owners, minds, bandagesSpent, oilSpent, Map.of());
    }

    static Exploration.Accepted resolve(Exploration engine, Exploration.State before, long account, RankedBattle.State battle,
                                        List<CoopPartyRules.Actor> owners, Map<String, StressMind.State> minds,
                                        int bandagesSpent, int oilSpent, Map<String, Integer> fieldSpent) {
        return resolve(engine, before, account, battle, owners, minds, bandagesSpent, oilSpent, fieldSpent, Map.of());
    }

    static Exploration.Accepted resolve(Exploration engine, Exploration.State before, long account, RankedBattle.State battle,
                                        List<CoopPartyRules.Actor> owners, Map<String, StressMind.State> minds,
                                        int bandagesSpent, int oilSpent, Map<String, Integer> fieldSpent,
                                        Map<String, RankedBattle.Fighter> withdrawn) {
        if (before.pendingEncounter() == null || battle.outcome() == RankedBattle.Outcome.ACTIVE || bandagesSpent < 0 || oilSpent < 0) {
            throw new IllegalArgumentException("A terminal battle and its originating expedition are required");
        }
        var party = new ArrayList<Exploration.Member>();
        for (var member : before.party()) {
            if (member.dead()) {
                party.add(member);
                continue;
            }
            var actor = owners.stream().filter(candidate -> candidate.account() == account && candidate.localId().equals(member.id()))
                    .findFirst().orElse(null);
            String id = account + ":" + member.id();
            var fighter = actor == null ? withdrawn.get(id) : battle.fighter(actor.id());
            party.add(fighter == null ? member : member.vitals(fighter.hp(), minds.get(id).stress(), fighter.dead()));
        }
        var pack = new ArrayList<>(before.pack());
        for (var iterator = pack.iterator(); iterator.hasNext() && bandagesSpent > 0;) {
            var item = iterator.next();
            if (item.kind() == Exploration.ItemKind.SUPPLY && item.id().equals("bandage")) {
                iterator.remove();
                bandagesSpent--;
            }
        }
        if (bandagesSpent != 0) throw new IllegalStateException("Battle overdraws the account's own bandages");
        for (var iterator = pack.iterator(); iterator.hasNext() && oilSpent > 0;) {
            var item = iterator.next();
            if (item.kind() == Exploration.ItemKind.SUPPLY && item.id().equals(Exploration.OIL)) {
                iterator.remove();
                oilSpent--;
            }
        }
        if (oilSpent != 0) throw new IllegalStateException("Battle overdraws the account's own oil");
        var outcome = party.stream().allMatch(Exploration.Member::dead) ? Exploration.BattleOutcome.WIPE
                : switch (battle.outcome()) {
                    case VICTORY -> Exploration.BattleOutcome.VICTORY;
                    case RETREAT -> Exploration.BattleOutcome.RETREAT;
                    case DEFEAT -> before.pendingEncounter().sealed() || before.previousRoom() == null
                            ? Exploration.BattleOutcome.OVERRUN : Exploration.BattleOutcome.RETREAT;
                    default -> throw new IllegalStateException("Battle still active");
                };
        long acceptedSequence = Math.max(before.sequence(), battle.sequence());
        var command = new Exploration.ResolveBattle(outcome, party, battle.light(), ForgeSupplies.spend(pack, fieldSpent), acceptedSequence);
        if (engine.apply(before, command) instanceof Exploration.Accepted accepted) return accepted;
        throw new IllegalStateException("The exploration authority rejected the completed shared battle");
    }

    static Exploration.State observeResolution(Exploration.State explorer, Exploration.State resolvedRoom, List<Exploration.PackItem> loot) {
        if (!sameLayout(explorer, resolvedRoom) || !resolvedRoom.resolved().contains(resolvedRoom.roomId())
                || explorer.pack().size() + loot.size() > Exploration.MAX_PACK_SLOTS) {
            throw new IllegalArgumentException("A verified room resolution and sufficient pack space are required");
        }
        var resolved = new TreeSet<>(explorer.resolved());
        if (!resolved.add(resolvedRoom.roomId()) && loot.isEmpty()) return explorer;
        var pack = new ArrayList<>(explorer.pack());
        pack.addAll(loot);
        return copy(explorer, pack, resolved, explorer.pendingEncounter());
    }

    static Exploration.State light(Exploration.State s, int value) {
        return new Exploration.State(s.rulesHash(), s.seed(), s.sequence(), s.roomId(), s.previousRoom(), value,
                s.lightDecay(), s.transitions(), s.party(), s.pack(), s.visited(), s.resolved(), s.discoveredHidden(),
                s.objectiveDone(), s.pendingEncounter(), s.ending());
    }

    static Exploration.State replacePack(Exploration.State state, List<Exploration.PackItem> items) {
        return copy(state, items, state.resolved(), state.pendingEncounter());
    }

    static Exploration.State carry(Exploration.State state, String item) {
        if (state.pack().size() >= Exploration.MAX_PACK_SLOTS) throw new HostedCoopExpedition.Refused("pack_full");
        var pack = new ArrayList<>(state.pack());
        pack.add(new Exploration.PackItem(item, Exploration.ItemKind.FOUND_LOOT));
        return copy(state, pack, state.resolved(), state.pendingEncounter());
    }

    private static boolean sameLayout(Exploration.State first, Exploration.State second) {
        return first.seed() == second.seed() && first.rulesHash().equals(second.rulesHash());
    }

    private static Exploration.State copy(Exploration.State state, java.util.Set<String> resolved,
                                          Exploration.PendingEncounter encounter) {
        return copy(state, state.pack(), resolved, encounter);
    }

    private static Exploration.State copy(Exploration.State state, List<Exploration.PackItem> pack,
                                          java.util.Set<String> resolved, Exploration.PendingEncounter encounter) {
        return new Exploration.State(state.rulesHash(), state.seed(), state.sequence(), state.roomId(), state.previousRoom(),
                state.light(), state.lightDecay(), state.transitions(), state.party(), pack, state.visited(), resolved,
                state.discoveredHidden(), state.objectiveDone(), encounter, state.ending());
    }
}
