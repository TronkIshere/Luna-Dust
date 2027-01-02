package lunadust.runtime;

import java.util.*;
import lunadust.rules.RankedBattle;
import lunadust.rules.StressMind;

/** Private settlement evidence. Qualified companion IDs never belong in a public receipt. */
public record CharacterJourney(String member, String role, int level, String route, String tier,
                               List<String> company, List<String> foughtTogether, int victories,
                               String boss, boolean stilled, int rescues, int recoveries, int relief) {
    static final class Log {
        final Map<String, Set<String>> comrades = new TreeMap<>();
        final Map<String, Integer> wins = new TreeMap<>(), saved = new TreeMap<>(), recovered = new TreeMap<>();
        final Map<String, String> bosses = new TreeMap<>();
        /** When the route's boss fell, on the authority's clock. Null until then. */
        java.time.Instant bossAt;
        /** The route's boss was stilled, not killed. */
        boolean stilled;
        final Map<String, Integer> relief = new TreeMap<>();

        // Attribute a rescue only to an actual healing action on the unit leaving Last Breath.
        void observe(List<Map<String, Object>> events) {
            var help = new HashMap<String, String>();
            for (var e : events) {
                String kind = String.valueOf(e.get("type"));
                if ("unit_died".equals(kind) && "stilled".equals(e.get("source"))) stilled = true;
                if (("action_resolved".equals(kind) && e.get("hp_delta") instanceof Number delta && delta.intValue()>0
                        || "item_used".equals(kind))
                        && e.get("actor_id") instanceof String actor && e.get("target_id") instanceof String target
                        && !actor.equals(target)) help.put(target, actor);
                if ("last_breath_ended".equals(kind) && e.get("unit_id") instanceof String id) {
                    recovered.merge(id, 1, Integer::sum);
                    String rescuer = help.remove(id);
                    if (rescuer != null) saved.merge(rescuer, 1, Integer::sum);
                }
            }
        }

        Map<String, StressMind.State> victory(RankedBattle.State battle, List<String> deployed, String boss,
                                              Map<String, StressMind.State> minds, Map<String, List<String>> bonds) {
            if (battle.outcome() != RankedBattle.Outcome.VICTORY) return minds;
            var alive = deployed.stream().filter(id -> battle.fighter(id) != null && !battle.fighter(id).dead()).toList();
            var result = new TreeMap<>(minds);
            for (String id : alive) {
                wins.merge(id, 1, Integer::sum);
                if (battle.encounterId().equals(boss)) bosses.put(id, boss);
                var peers = comrades.computeIfAbsent(id, ignored -> new TreeSet<>());
                for (String other : alive) if (!other.equals(id)) peers.add(other);
                var bonded = bonds.getOrDefault(id, List.of());
                var state = minds.get(id);
                if (relief.containsKey(id) || state == null || state.stress() == 0 || state.collapsed()
                        || alive.stream().noneMatch(other -> !other.equals(id) && bonded.contains(other))) continue;
                int amount = Math.min(2, state.stress());
                relief.put(id, amount);
                result.put(id, new StressMind.State(state.stress()-amount, state.affliction(), state.clarity(),
                        state.breakSource(), state.collapsed()));
            }
            return result;
        }

        List<CharacterJourney> report(ExpeditionSessions.Run run, String route, String prefix) {
            if (run == null || run.embarked == null || run.snapshot.settlement() == null) return List.of();
            return run.embarked.stream().map(hero -> {
                String id = prefix + hero.id();
                return new CharacterJourney(hero.id(), hero.role(), hero.level(), route, run.tier.id(),
                        run.embarked.stream().map(LocalSettlement.Character::id).filter(peer -> !peer.equals(hero.id())).toList(),
                        List.copyOf(comrades.getOrDefault(id, Set.of())), wins.getOrDefault(id, 0),
                        bosses.getOrDefault(id, ""), stilled && bosses.containsKey(id), saved.getOrDefault(id, 0), recovered.getOrDefault(id, 0),
                        relief.getOrDefault(id, 0));
            }).toList();
        }
    }
}
