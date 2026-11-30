package lunadust.runtime;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import lunadust.rules.CharacterCombat;
import lunadust.rules.RankedBattle;

/** Replays a temporary hunt from pinned company inputs. No state is written back to either roster. */
public final class HostedBountyDuel {
    private static final int MAX_DECISIONS = 80;
    private final long hunter;
    private final long wanted;
    private final RankedSessions rules;
    private final RankedBattle battle;
    private RankedBattle.State state;
    private int decisions;

    public HostedBountyDuel(String id, int seed, HostedCoopExpedition.Company hunter, HostedCoopExpedition.Company wanted)
            throws IOException {
        this.hunter = hunter.account();
        this.wanted = wanted.account();
        if (this.hunter == this.wanted) throw new HostedCoopExpedition.Refused("ineligible_hunt");
        try {
            boolean sharedPriestessRules = hunter.hasPriestess() || wanted.hasPriestess();
            var one = expedition(id, seed, hunter, sharedPriestessRules);
            var two = expedition(id, seed, wanted, sharedPriestessRules);
            rules = one.rules;
            var party = identify(this.hunter, one.party);
            var opposition = identify(this.wanted, two.party);
            if (!party.features().skillRules().equals(opposition.features().skillRules())) {
                throw new HostedCoopExpedition.Refused("mismatched_content");
            }
            var perks = new TreeMap<>(party.features().fighterPerks());
            perks.putAll(opposition.features().fighterPerks());
            var features = new CharacterCombat(perks, party.features().skillRules());
            battle = new RankedBattle(rules.skills(), List.of(), 0, features).duel();
            state = battle.begin(seed, 0, id, party.units(), opposition.units(), 100, 0, true,
                    RankedBattle.Opening.NORMAL, Map.of()).state();
        } catch (LocalSettlement.Refused invalid) {
            throw new HostedCoopExpedition.Refused(invalid.reason);
        }
    }

    private static ExpeditionSessions.Run expedition(String id, int seed, HostedCoopExpedition.Company company,
                                                     boolean sharedPriestessRules)
            throws IOException, LocalSettlement.Refused {
        var sessions = company.authority().cooperativeSessions();
        return sessions.prepareCoop(id, company.roster(), "expedition", "easy", seed, sessions.cooperativeModifier(), null, null, false, sharedPriestessRules);
    }

    private static RankedSessions.PreparedParty identify(long account, RankedSessions.PreparedParty party) {
        var formation = new ArrayList<CoopPartyRules.Actor>();
        int rank = 1;
        for (var unit : party.units()) {
            formation.add(new CoopPartyRules.Actor(account + ":" + unit.id(), account, unit.id(), rank, unit.size()));
            rank += unit.size();
        }
        return CoopCombatFormation.combine(formation, Map.of(account, party));
    }

    public long owner() {
        var actor = state.fighter(state.actorId());
        if (actor == null) return 0;
        return actor.side() == RankedBattle.Side.PARTY ? hunter : wanted;
    }

    public String outcome() {
        return switch (state.outcome()) {
            case VICTORY -> "hunter_won";
            case DEFEAT -> "target_won";
            case RETREAT -> throw new IllegalStateException("A sealed hunt cannot retreat");
            case ACTIVE -> decisions >= MAX_DECISIONS ? "expired" : "active";
        };
    }

    public List<Map<String, Object>> decide(long account, Object payload) {
        if (!outcome().equals("active") || owner() != account) throw new HostedCoopExpedition.Refused("hunt_turn_unavailable");
        var result = battle.command(state, CoopDecisionAction.read(payload));
        if (result instanceof RankedBattle.Rejected rejected) throw new HostedCoopExpedition.Refused(rejected.code());
        var accepted = (RankedBattle.Accepted) result;
        state = accepted.state();
        decisions++;
        return accepted.events();
    }

    public Map<String, Object> view(long account) {
        if (account != hunter && account != wanted) throw new HostedCoopExpedition.Refused("hunt_unavailable");
        if (!outcome().equals("active")) return Map.of("type", "complete", "outcome", outcome());
        var panel = new HashMap<>(rules.combatView(battle, state, id -> 0, false));
        if (account == wanted) {
            panel.put("combatants", ((List<?>) panel.get("combatants")).stream().map(Map.class::cast).map(row -> {
                @SuppressWarnings("unchecked")
                var fighter = new HashMap<>((Map<String, Object>) row);
                fighter.put("side", "party".equals(row.get("side")) ? "enemy" : "party");
                return Map.copyOf(fighter);
            }).toList());
        }
        if (owner() != account) {
            panel.put("actions", List.of());
            panel.put("move_target_ids", List.of());
        }
        return Map.copyOf(panel);
    }
}
