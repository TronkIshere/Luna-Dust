package lunadust.runtime;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lunadust.rules.CharacterCombat;
import lunadust.rules.ExpeditionConsequences;
import lunadust.rules.RankedBattle;
import lunadust.rules.StressMind;

/** Builds the existing ranked engine's inputs from an encounter's frozen roster. */
final class CoopCombatFormation {
    private CoopCombatFormation() {}

    static RankedSessions.PreparedParty combine(List<CoopPartyRules.Actor> formation,
                                                Map<Long, RankedSessions.PreparedParty> parties) {
        var units = new ArrayList<RankedBattle.Unit>();
        var members = new ArrayList<ExpeditionConsequences.Member>();
        var profiles = new LinkedHashMap<String, StressMind.Profile>();
        var perks = new LinkedHashMap<String, CharacterCombat.Perks>();
        Map<String, CharacterCombat.SkillRules> skills = null;
        int rank = 1;
        for (var actor : formation) {
            var party = parties.get(actor.account());
            if (party == null || actor.rank() != rank || profiles.containsKey(actor.id())) {
                throw new IllegalArgumentException("Invalid frozen formation");
            }
            if (skills == null) skills = party.features().skillRules();
            if (!skills.equals(party.features().skillRules())) throw new IllegalArgumentException("Mismatched pinned skill packs");
            var unit = party.units().stream().filter(source -> source.id().equals(actor.localId())).findFirst().orElseThrow();
            var member = party.roster().stream().filter(source -> source.id().equals(actor.localId())).findFirst().orElseThrow();
            var profile = party.minds().get(actor.localId());
            if (unit.size() != actor.size() || profile == null) throw new IllegalArgumentException("Prepared member differs from frozen roster");
            rank += unit.size();

            var conditions = unit.conditions().stream().map(condition -> new RankedBattle.Condition(condition.status(),
                    peerId(formation, actor.account(), condition.sourceId(), condition.sourceId()),
                    condition.remaining(), condition.power(), condition.stacks())).toList();
            units.add(new RankedBattle.Unit(actor.id(), unit.size(), unit.stats(), unit.weaponMin(), unit.weaponMax(), unit.skills(), unit.hp(), conditions));
            profiles.put(actor.id(), new StressMind.Profile(actor.id(), profile.temperament(), profile.wisdom(),
                    profile.stressPercent(), profile.clarityBonus()));
            var memberPerks = party.features().fighterPerks().getOrDefault(actor.localId(), CharacterCombat.NO_PERKS);
            perks.put(actor.id(), new CharacterCombat.Perks(memberPerks.opportunist(), memberPerks.fieldSurgery(),
                    peerId(formation, actor.account(), memberPerks.oathWardId(), "")));
            var gear = member.loadout().stream().map(item -> new ExpeditionConsequences.Gear(
                    item.id().startsWith("account:") ? item.id() : "account:" + actor.account() + ":" + item.id(),
                    item.templateId(), item.kind())).toList();
            members.add(new ExpeditionConsequences.Member(actor.id(), member.name(), member.portrait(), member.history(), gear));
        }
        if (skills == null || rank > CoopPartyRules.COMBAT_RANKS + 1) throw new IllegalArgumentException("Invalid formation occupancy");
        return new RankedSessions.PreparedParty(List.copyOf(units), new CharacterCombat(perks, skills), Map.copyOf(profiles), List.copyOf(members));
    }

    private static String peerId(List<CoopPartyRules.Actor> formation, long account, String localId, String absent) {
        return formation.stream().filter(actor -> actor.account() == account && actor.localId().equals(localId))
                .findFirst().map(CoopPartyRules.Actor::id).orElse(absent);
    }
}
