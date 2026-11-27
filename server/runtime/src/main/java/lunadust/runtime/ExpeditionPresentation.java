package lunadust.runtime;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import lunadust.rules.ExpeditionConsequences;
import lunadust.rules.Exploration;
import lunadust.rules.RankedBattle;
import lunadust.rules.StressMind;

/** Optional view metadata, assembled without changing canonical v2 events, state, or action eligibility. */
final class ExpeditionPresentation {
    private static final String MOONWATCH = "canto1:moonwatch_beast";

    private ExpeditionPresentation() {}

    static Map<String, Object> combat(RankedSessions rules, RankedBattle battle, RankedBattle.State state,
                                     Map<String, ExpeditionConsequences.Member> company, Map<String, StressMind.State> minds,
                                     boolean mayDecide, boolean normalFrame, String skill, String target) {
        var combatants = new TreeMap<String, Object>();
        for (var side : RankedBattle.Side.values()) for (var fighter : state.living(side)) {
            var member = company.get(fighter.id());
            if (member == null) continue;
            var row = new TreeMap<String, Object>();
            row.put("portrait_id", member.portrait());
            row.put("display_name", member.name());
            var mind = minds.get(fighter.id());
            if (mind != null && mind.affliction() != null) row.put("affliction", RankedSessions.token(mind.affliction()));
            combatants.put(fighter.id(), Map.copyOf(row));
        }
        var ranks = new TreeMap<String, Object>();
        if (mayDecide) {
            var options = battle.options(state).skillTargets();
            for (var action : rules.skills()) if (options.containsKey(action.id())) {
                ranks.put(action.id(), Map.of("actor_ranks", action.actorRanks().stream().sorted().toList(),
                        "target_ranks", action.targetRanks().stream().sorted().toList()));
            }
        }
        var result = new TreeMap<String, Object>();
        result.put("combatants", combatants);
        result.put("ranks", ranks);
        if (mayDecide && normalFrame && skill != null && target != null) {
            var estimate = battle.preview(state, skill, target);
            if (estimate != null) {
                var preview = new TreeMap<String, Object>();
                preview.put("skill_id", skill);
                preview.put("target_id", target);
                preview.put("hit_percent", estimate.hitPercent());
                var chance = battle.publicCritPercent(state, skill, target);
                if (chance != null) preview.put("crit_percent", chance);
                result.put("preview", Map.copyOf(preview));
            }
        }
        return Map.copyOf(result);
    }

    static Map<String, ExpeditionConsequences.Member> company(ExpeditionSessions.Snapshot snapshot) {
        var members = new TreeMap<String, ExpeditionConsequences.Member>();
        snapshot.consequences().party().forEach(member -> members.put(member.id(), member));
        return members;
    }

    static Map<String, Object> exploration(ExpeditionSessions.Snapshot snapshot, boolean moonwatch) {
        var equipment = new TreeMap<String, Object>();
        var living = snapshot.exploration().party().stream().filter(member -> !member.dead())
                .map(Exploration.Member::id).toList();
        for (var member : snapshot.consequences().party()) {
            if (!living.contains(member.id())) continue;
            var loadout = new TreeMap<String, Object>();
            int trinkets = 0;
            for (var gear : member.loadout()) {
                String slot = switch (gear.kind()) {
                    case WEAPON -> "weapon";
                    case ARMOR -> "armour";
                    case TRINKET -> "trinket_" + ++trinkets;
                };
                loadout.put(slot, Map.of("id", gear.id(), "template_id", gear.templateId()));
            }
            equipment.put(member.id(), Map.copyOf(loadout));
        }
        return Map.of("equipment", equipment, "world_flags", worldFlags(moonwatch));
    }

    static List<String> worldFlags(boolean moonwatch) {
        return moonwatch ? List.of(MOONWATCH + "_defeated") : List.of();
    }

    static boolean defeatedMoonwatch(ExpeditionSessions.Run run) {
        if (run.route == null || !MOONWATCH.equals(run.route.boss()) || run.snapshot.consequences().victories().isEmpty()) return false;
        return run.route.features().entrySet().stream().anyMatch(feature -> feature.getValue() instanceof Exploration.Encounter encounter
                && MOONWATCH.equals(encounter.id()) && run.snapshot.exploration().resolved().contains(feature.getKey()));
    }
}
