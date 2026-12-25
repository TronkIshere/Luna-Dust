package lunadust.runtime;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;
import java.util.TreeMap;
import lunadust.rules.Exploration;
import lunadust.rules.ForgeSupplies;
import lunadust.rules.RankedBattle;
import lunadust.rules.StressMind;

/** Applies a co-op decision to detached ranked and expedition state before the durable store advances. */
final class CoopCombatDecision {
    record Snapshot(RankedBattle.State battle, Map<String, StressMind.State> minds, int revealedThrough,
                    Map<Long, Integer> bandages, Map<Long, Integer> oil, Map<Long, Map<String, Integer>> fieldStock) {
        Snapshot(RankedBattle.State battle, Map<String, StressMind.State> minds, int revealedThrough,
                 Map<Long, Integer> bandages, Map<Long, Integer> oil) {
            this(battle, minds, revealedThrough, bandages, oil, Map.of());
        }
        Snapshot(RankedBattle.State battle, Map<String, StressMind.State> minds, int revealedThrough,
                 Map<Long, Integer> bandages) {
            this(battle, minds, revealedThrough, bandages, Map.of());
        }

        Snapshot withBattle(RankedBattle.State state) {
            return new Snapshot(state, minds, revealedThrough, bandages, oil, fieldStock);
        }

        Snapshot {
            minds = Map.copyOf(minds);
            bandages = Map.copyOf(bandages);
            oil = Map.copyOf(oil);
            fieldStock = Map.copyOf(fieldStock);
            for (String id : ForgeSupplies.COMBAT) {
                if (fieldStock.values().stream().mapToInt(stock -> stock.getOrDefault(id, 0)).sum()
                        != battle.items().getOrDefault(id, 0)) {
                    throw new IllegalArgumentException("Ranked field items must be backed by participant packs");
                }
            }
            if (bandages.values().stream().anyMatch(count -> count < 0)
                    || bandages.values().stream().mapToLong(Integer::longValue).sum() != battle.items().getOrDefault("bandage", 0)) {
                throw new IllegalArgumentException("Ranked stock must be backed by participant packs");
            }
            if (oil.values().stream().anyMatch(count -> count < 0)
                    || oil.values().stream().mapToLong(Integer::longValue).sum() != battle.items().getOrDefault(Exploration.OIL, 0)) {
                throw new IllegalArgumentException("Ranked oil must be backed by participant packs");
            }
        }
    }

    record Accepted(Snapshot snapshot, List<Map<String, Object>> events, Map<String, RankedBattle.Fighter> withdrawn) {}

    CoopCombatDecision include(List<CoopPartyRules.Actor> current, List<CoopPartyRules.Actor> joining,
                               Map<String, StressMind.Profile> incoming) {
        var all = new java.util.ArrayList<>(current);
        joining.stream().filter(actor -> !ownership.containsKey(actor.id())).forEach(all::add);
        var merged = new TreeMap<>(profiles);
        merged.putAll(incoming);
        return new CoopCombatDecision(engine, merged, all);
    }

    CoopCombatDecision deployed(List<CoopPartyRules.Actor> line) {
        var selected = new TreeMap<String, StressMind.Profile>();
        for (var actor : line) selected.put(actor.id(), profiles.get(actor.id()));
        return new CoopCombatDecision(engine, selected, line);
    }

    private final RankedBattle engine;
    private final Map<String, StressMind.Profile> profiles;
    private final Map<String, Long> ownership;

    CoopCombatDecision(RankedBattle engine, Map<String, StressMind.Profile> profiles, List<CoopPartyRules.Actor> formation) {
        this.engine = engine;
        this.profiles = Map.copyOf(profiles);
        var owners = new TreeMap<String, Long>();
        for (var actor : formation) {
            if (owners.putIfAbsent(actor.id(), actor.account()) != null) throw new IllegalArgumentException("Duplicate actor in frozen ownership");
        }
        if (!owners.keySet().equals(profiles.keySet())) throw new IllegalArgumentException("Combat profiles differ from frozen ownership");
        ownership = Map.copyOf(owners);
    }

    Map<String, Long> ownership() { return ownership; }

    StressMind.Projection projection(RankedSessions rules, Snapshot snapshot) {
        var state = snapshot.battle();
        String actor = state.actorId();
        var lastBreath = new TreeSet<String>();
        state.living(RankedBattle.Side.PARTY).stream().filter(RankedBattle.Fighter::lastBreath)
                .forEach(fighter -> lastBreath.add(fighter.id()));
        return StressMind.project(snapshot.minds().get(actor), profiles.get(actor), rules.mindIntents(engine, state, lastBreath),
                lastBreath, state.round() <= snapshot.revealedThrough(), Exploration.LightBand.at(state.light()).showsFullIntent(),
                state.seed(), state.sequence());
    }

    CoopDecisionPolicy.Live live(CoopDecisionPolicy.Window window, Snapshot snapshot, RankedBattle.Action rulesForce) {
        return new CoopDecisionPolicy.Live(window, engine, snapshot.battle(), ownership, rulesForce);
    }

    record Support(long owner, RankedBattle.Reinforcements allies, Map<String, StressMind.State> minds,
                   Map<String, Integer> fieldStock) {}

    Optional<Accepted> apply(Snapshot snapshot, RankedBattle.Action action) {
        return apply(snapshot, action, null);
    }

    Optional<Accepted> apply(Snapshot snapshot, RankedBattle.Action action, Support support) {
        return apply(snapshot, action, support, null);
    }

    Optional<Accepted> apply(Snapshot snapshot, RankedBattle.Action action, Support support, RankedBattle.RaidTurn raid) {
        var state = snapshot.battle();
        String actor = state.actorId();
        Long account = actor == null ? null : ownership.get(actor);
        if (account == null) return Optional.empty();
        var bandages = new TreeMap<>(snapshot.bandages());
        var fieldStock = new TreeMap<>(snapshot.fieldStock());
        if (action instanceof RankedBattle.UseItem item) {
            if (item.itemId().equals("bandage")) {
                int available = bandages.getOrDefault(account, 0);
                if (available == 0) return Optional.empty();
                bandages.put(account, available - 1);
            } else {
                var own = new TreeMap<>(fieldStock.getOrDefault(account, Map.of()));
                int available = own.getOrDefault(item.itemId(), 0);
                if (available == 0) return Optional.empty();
                own.put(item.itemId(), available - 1);
                fieldStock.put(account, Map.copyOf(own));
            }
        }
        var oils = new TreeMap<>(snapshot.oil());
        if (action instanceof RankedBattle.UseSkill skill && skill.skillId().equals("canto1:burn_root_bed")) {
            int available = oils.getOrDefault(account, 0);
            if (available == 0) return Optional.empty();
            oils.put(account, available - 1);
        }
        var initial = new TreeMap<>(snapshot.minds());
        if (support != null) initial.putAll(support.minds());
        var mind = new ExpeditionMind(profiles, initial, snapshot.revealedThrough());
        var result = engine.command(state, action, mind, support == null ? null : support.allies(), raid);
        if (!(result instanceof RankedBattle.Accepted accepted)) return Optional.empty();
        var minds = new TreeMap<>(mind.snapshot());
        if (support != null) {
            if (accepted.state().fighter(support.allies().units().getFirst().id()) != null) {
                bandages.put(support.owner(), support.allies().supplies().getOrDefault("bandage", 0));
                fieldStock.put(support.owner(), support.fieldStock());
            } else minds.keySet().removeAll(support.minds().keySet());
        }
        var next = new Snapshot(accepted.state(), minds, mind.revealedThrough(), bandages, oils, fieldStock);
        return Optional.of(new Accepted(next, List.copyOf(accepted.events()), accepted.withdrawn()));
    }
}
