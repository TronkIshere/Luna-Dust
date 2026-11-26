package lunadust.runtime;

import lunadust.content.ContentJson;
import lunadust.rules.RankedBattle;
import lunadust.rules.StressMind;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * #288 boss check: each Canto I boss fight against the p3 starter party with its common gear (starter loadout, the
 * ranked demo's bandages), for a novice (first legal attack) and a competent player (heal or bandage the wounded,
 * else the attack most likely to hit, weakest target first). Prints the win rates as JSON.
 * Usage: {@code CantoBossSimulator <repo root> <fights per boss> <first seed> [party stress]}.
 */
public final class CantoBossSimulator {
    static final List<String> ROLES = List.of("knight", "rogue", "barber_surgeon", "dustreader");
    private static final int TURN_LIMIT = 400;

    enum Agent { NOVICE, COMPETENT }

    record Fight(RankedBattle.Outcome outcome, int rounds, int deaths, boolean phaseTwo, List<Map<String, Object>> events) {}

    public static void main(String[] args) throws IOException {
        Path root = Path.of(args[0]);
        int fights = Integer.parseInt(args[1]);
        int first = Integer.parseInt(args[2]);
        int stress = args.length > 3 ? Integer.parseInt(args[3]) : 30;
        if (fights < 1 || fights > 100_000 || stress < 0 || stress > 100) throw new IllegalArgumentException("Bad arguments");
        var content = RankedEncounterContent.withCanto1(root);
        var sessions = new RankedSessions(content, null, () -> 0, ignored -> {});
        var bosses = new TreeMap<String, Object>();
        for (var boss : bosses(content)) {
            var agents = new TreeMap<String, Object>();
            for (var agent : Agent.values()) {
                var outcomes = new TreeMap<String, Integer>();
                var rounds = new ArrayList<Integer>();
                int deaths = 0;
                int phaseTwo = 0;
                for (int seed = first; seed < first + fights; seed++) {
                    var fight = fight(sessions, content, boss, agent, seed, stress);
                    outcomes.merge(RankedSessions.token(fight.outcome()), 1, Integer::sum);
                    rounds.add(fight.rounds());
                    deaths += fight.deaths();
                    if (fight.phaseTwo()) phaseTwo++;
                }
                rounds.sort(Comparator.naturalOrder());
                int wins = outcomes.getOrDefault("victory", 0);
                agents.put(RankedSessions.token(agent), Map.of("fights", fights, "outcomes", outcomes,
                        "wins", wins, "win_percent", 100 * wins / fights, "median_rounds", rounds.get(rounds.size() / 2),
                        "hero_deaths", deaths, "phase_two_reached", phaseTwo));
            }
            bosses.put(boss, agents);
        }
        System.out.println(ContentJson.write(Map.of("first_seed", first, "fights_per_boss", fights, "party", ROLES,
                "party_stress", stress, "gear", "p3 starter loadouts + ranked demo bandages", "bosses", bosses)));
    }

    static List<String> bosses(RankedEncounterContent content) {
        return content.enemies().entrySet().stream().filter(entry -> entry.getValue().boss()).map(Map.Entry::getKey).toList();
    }

    /** One seeded fight of a boss encounter; the party mind starts at {@code stress} (it arrives worn). */
    static Fight fight(RankedSessions sessions, RankedEncounterContent content, String encounterId, Agent agent, int seed,
                       int stress) {
        var encounter = content.encounters().get(encounterId);
        var party = sessions.prepare(ROLES, seed);
        var setup = sessions.prepareBattle(encounter.enemies(), party);
        var initial = new TreeMap<String, StressMind.State>();
        party.units().forEach(unit -> initial.put(unit.id(), StressMind.initial(stress)));
        var mind = new ExpeditionMind(party.minds(), initial, 0);
        var battle = setup.battle();
        var events = new ArrayList<Map<String, Object>>();
        RankedBattle.Result result = battle.begin(seed, 0, encounterId, party.units(), setup.enemies(), encounter.light(), 0,
                encounter.sealed(), RankedBattle.Opening.NORMAL, Map.of(content.bandage().id(), content.bandages()), mind);
        events.addAll(((RankedBattle.Accepted) result).events());
        for (int turn = 0; turn < TURN_LIMIT && result.state().outcome() == RankedBattle.Outcome.ACTIVE; turn++) {
            result = battle.command(result.state(), choose(battle, result.state(), agent, content), mind);
            if (!(result instanceof RankedBattle.Accepted accepted)) throw new IllegalStateException("Policy chose an illegal action");
            events.addAll(accepted.events());
        }
        var state = result.state();
        if (state.outcome() == RankedBattle.Outcome.ACTIVE) throw new IllegalStateException("Boss fight did not end: " + encounterId);
        String boss = "foe_" + encounterId;
        boolean phaseTwo = events.stream().anyMatch(event -> "action_resolved".equals(event.get("type"))
                && boss.equals(event.get("actor_id")) && content.enemyRules().unitRules().get(encounterId).phases().get(1).tell()
                .equals(event.get("skill_id")));
        int deaths = (int) events.stream().filter(event -> "unit_died".equals(event.get("type"))
                && party.units().stream().anyMatch(unit -> unit.id().equals(event.get("unit_id")))).count();
        return new Fight(state.outcome(), state.round(), deaths, phaseTwo, events);
    }

    static RankedBattle.Action choose(RankedBattle battle, RankedBattle.State state, Agent agent, RankedEncounterContent content) {
        var options = battle.options(state);
        var foes = state.living(RankedBattle.Side.ENEMY);
        if (agent == Agent.COMPETENT) {
            var wounded = state.living(RankedBattle.Side.PARTY).stream().filter(hero -> hero.hp() * 2 <= hero.maxHp())
                    .min(Comparator.comparingInt(RankedBattle.Fighter::hp));
            if (wounded.isPresent()) {
                String id = wounded.get().id();
                for (var heal : options.skillTargets().entrySet()) {
                    var skill = content.skills().stream().filter(value -> value.id().equals(heal.getKey())).findFirst().orElseThrow();
                    if (skill.kind() == RankedBattle.Kind.HEAL && heal.getValue().contains(id)) {
                        return new RankedBattle.UseSkill(heal.getKey(), id);
                    }
                }
                var bandage = options.itemTargets().get(content.bandage().id());
                if (bandage != null && bandage.contains(id)) return new RankedBattle.UseItem(content.bandage().id(), id);
            }
        }
        RankedBattle.UseSkill best = null;
        int bestScore = -1;
        for (var entry : options.skillTargets().entrySet()) {
            for (var foe : foes) {
                if (!entry.getValue().contains(foe.id())) continue;
                var attack = new RankedBattle.UseSkill(entry.getKey(), foe.id());
                if (agent == Agent.NOVICE) return attack;
                var preview = battle.preview(state, entry.getKey(), foe.id());
                // Highest hit chance; between equals, the weakest foe (adds and summons fall first).
                int score = preview.hitPercent() * 1000 + (999 - Math.min(999, foe.hp()));
                if (score > bestScore) {
                    bestScore = score;
                    best = attack;
                }
            }
        }
        return best == null ? new RankedBattle.Pass() : best;
    }
}
