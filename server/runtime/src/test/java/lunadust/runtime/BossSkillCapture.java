package lunadust.runtime;

import lunadust.content.ContentJson;
import lunadust.rules.RankedBattle;
import lunadust.rules.StressMind;
import lunadust.wire.WireContract;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Records actual authority commands and replies for Godot's combat-scene capture. */
public final class BossSkillCapture {
    private static final List<String> ROLES = List.of("knight", "rogue", "barber_surgeon", "dustreader");
    private static final List<String> IDS = List.of("knight_1", "rogue_2", "barber_surgeon_3", "dustreader_4");

    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        var content = RankedEncounterContent.withCanto1(root);
        var wire = new WireContract(root.resolve("contracts/wire/schema.json"));
        var sessions = new RankedSessions(content, wire, () -> 0, ignored -> {});
        var directory = Path.of(args[1]);
        Files.createDirectories(directory);
        var all = new HashSet<String>();
        for (String boss : CantoBossSimulator.bosses(content)) {
            var phases = content.enemyRules().unitRules().get(boss).phases();
            Set<String> wanted = new HashSet<>();
            phases.forEach(phase -> wanted.addAll(phase.skills()));
            var takes = new ArrayList<>();
            var seen = new HashSet<String>();
            var cues = new HashSet<String>();
            if (boss.endsWith("tidewarden")) {
                for (int stress : List.of(0, 30, 60, 90)) {
                    record(sessions, content, wire, boss, 18 + stress, stress, false, seen, cues, takes);
                }
            } else {
                record(sessions, content, wire, boss, 18, 30, false, seen, cues, takes);
            }
            for (int seed = 1; seed <= 18; seed++) {
                if (seen.containsAll(wanted) && seed >= 3) break;
                record(sessions, content, wire, boss, 90 + seed, boss.endsWith("tidewarden") ? (seed % 4)*30 : 24,
                        seed % 2 == 1, seen, cues, takes);
            }
            if (!seen.containsAll(wanted)) {
                wanted.removeAll(seen);
                throw new AssertionError("Approved skills absent in authoritative combat: " + wanted);
            }
            all.addAll(seen);
            System.out.printf("%s %d recorded takes %s %s%n", boss, takes.size(), new java.util.TreeSet<>(seen), new java.util.TreeSet<>(cues));
            Files.writeString(directory.resolve(boss.substring(7) + ".json"), ContentJson.write(takes));
        }
        if (all.stream().filter(id -> !id.endsWith("_back")).count() != 39) throw new AssertionError("39 approved actions required");
    }

    private static void record(RankedSessions sessions, RankedEncounterContent content, WireContract wire,
                               String boss, int seed, int stress, boolean alternate,
                               Set<String> seen, Set<String> cues, List<Object> takes) {
        var run = new ArrayList<Map<String, Object>>();
        var ownSkills = new HashSet<String>();
        var ourCues = new HashSet<String>();
        var ids = new ArrayList<>(IDS);
        var party = sessions.prepare(ROLES, ids, List.of(seed, seed+9, seed+20, seed+40), List.of(5,5,5,5));
        var encounter = content.encounters().get(boss);
        var setup = sessions.prepareBattle(encounter.enemies(), party);
        var battle = setup.battle();
        var initial = new TreeMap<String, StressMind.State>();
        party.units().forEach(unit -> initial.put(unit.id(), StressMind.initial(stress)));
        var mind = new ExpeditionMind(party.minds(), initial, 0);
        var stock = new TreeMap<>(Map.of("bandage", 12));
        if (boss.endsWith("root_mother")) stock.put("lantern_oil", 2);
        var result = battle.begin(seed, 0, boss, party.units(), setup.enemies(), encounter.light(), 0,
                false, RankedBattle.Opening.ADVANTAGE, stock, mind);
        var type = "foe_" + boss;
        var phaseMoves = new HashMap<Integer, Integer>();
        var transition = new HashSet<String>();
        boolean interaction = false;
        int lastPhase = 1;
        for (int turn = 0; turn < 180; turn++) {
            var state = result.state();
            var view = sessions.combatView(battle, state, mind::stress, true);
            var response = new LinkedHashMap<String, Object>(Map.of("type", "command_result", "request_id", "capture",
                    "session_id", "capture", "versions", RankedSessions.VERSIONS, "revision", state.sequence(),
                    "view", view, "events", result.events()));
            if (!wire.validResponse(response)) throw new AssertionError("Authority reply is invalid: " + response);
            run.add(response);
            for (var event : result.events()) {
                if (!type.equals(event.get("actor_id"))) continue;
                String skill = (String) event.get("skill_id");
                if ("action_resolved".equals(event.get("type"))) {
                    if (content.enemyRules().unitRules().get(boss).phases().stream().anyMatch(phase -> phase.tell().equals(skill))) {
                        transition.add(skill);
                    } else ownSkills.add(skill);
                }
                if ("boss_cue".equals(event.get("type")) && !event.get("cue").equals("prepare"))
                    ourCues.add(skill + "/" + event.get("cue"));
            }
            if (state.outcome() != RankedBattle.Outcome.ACTIVE) break;
            var bossUnit = state.fighter(type);
            int phase = battle.bossPhase(bossUnit);
            if (phase > 0) lastPhase = phase;
            int actions = phaseMoves.merge(lastPhase, 1, Integer::sum);
            var viewBoss = battle.bossView(state).getOrDefault(type, Map.of());
            String pending = (String) viewBoss.getOrDefault("skill_id", "");
            var options = battle.options(state);
            var actor = state.fighter(state.actorId());
            String interact = boss.endsWith("matriarch") ? "canto1:open_sluice"
                    : boss.endsWith("beast") ? "canto1:close_shutter" : "canto1:burn_root_bed";
            RankedBattle.Action choice;
            boolean useful = pending.endsWith("_double_tide_back") || pending.endsWith("_moon_mark")
                    || pending.endsWith("_feed") || boss.endsWith("matriarch") && lastPhase == 2
                    && viewBoss.containsKey("mark_skill");
            if (alternate && !interaction && useful && options.skillTargets().containsKey(interact)) {
                choice = new RankedBattle.UseSkill(interact, actor.id());
                interaction = true;
            } else if (alternate && pending.endsWith("_anchor") && !options.moveTargets().isEmpty()
                    && viewBoss.get("targets") instanceof List<?> marked && marked.contains(actor.id())) {
                choice = new RankedBattle.Move(options.moveTargets().getFirst());
            } else if (pending.endsWith("_canopy") && alternate || pending.endsWith("_judgment") && alternate) {
                choice = bestAttack(battle, state, type);
            } else if (actor.hp() * 2 < actor.maxHp() && options.itemTargets().getOrDefault("bandage", List.of()).contains(actor.id())) {
                choice = new RankedBattle.UseItem("bandage", actor.id());
            } else if (bossUnit.dead()) {
                choice = CantoBossSimulator.choose(battle, state, CantoBossSimulator.Agent.COMPETENT, content);
            } else {
                int wait = lastPhase == 3 ? 33 : lastPhase == 2 ? 26 : 24;
                if (boss.endsWith("tidewarden") && stress >= 75 && lastPhase == 2) wait = 37;
                if (boss.endsWith("root_mother") && lastPhase == 3 && !alternate && actions >= 11) {
                    var attack = bestAttack(battle, state, type);
                    choice = pending.endsWith("_canopy") && ownSkills.contains("canto1:root_mother_canopy") ? attack
                            : actions > wait ? attack : help(battle, content, state, type);
                } else choice = actions > wait ? bestAttack(battle, state, type) : help(battle, content, state, type);
            }
            if (!(battle.command(state, choice, mind) instanceof RankedBattle.Accepted accepted))
                throw new AssertionError("Capture attempted illegal action " + choice);
            result = accepted;
        }
        if (!seen.containsAll(ownSkills) || !cues.containsAll(ourCues) || takes.isEmpty()) {
            seen.addAll(ownSkills);
            cues.addAll(ourCues);
            takes.add(Map.of("boss", boss, "seed", seed, "stress", stress, "replies", run, "transitions", transition.stream().sorted().toList()));
        }
    }

    private static RankedBattle.Action bestAttack(RankedBattle battle, RankedBattle.State state, String target) {
        RankedBattle.UseSkill best = null;
        int score = 0;
        for (var row : battle.options(state).skillTargets().entrySet()) {
            if (!row.getValue().contains(target)) continue;
            var preview = battle.preview(state, row.getKey(), target);
            if (preview != null && battle.publicCritPercent(state, row.getKey(), target) != null && preview.hitPercent() > score) {
                score = preview.hitPercent();
                best = new RankedBattle.UseSkill(row.getKey(), target);
            }
        }
        return best == null ? new RankedBattle.Pass() : best;
    }

    private static RankedBattle.Action help(RankedBattle battle, RankedEncounterContent content,
                                            RankedBattle.State state, String boss) {
        var options = battle.options(state);
        var wounded = state.living(RankedBattle.Side.PARTY).stream().filter(hero -> hero.hp() * 3 <= hero.maxHp() * 2)
                .min(java.util.Comparator.comparingInt(RankedBattle.Fighter::hp));
        if (wounded.isPresent()) {
            String id = wounded.get().id();
            for (var skill : content.skills()) {
                if (skill.kind() == RankedBattle.Kind.HEAL && options.skillTargets().getOrDefault(skill.id(), List.of()).contains(id))
                    return new RankedBattle.UseSkill(skill.id(), id);
            }
            if (options.itemTargets().getOrDefault("bandage", List.of()).contains(id)) return new RankedBattle.UseItem("bandage", id);
        }
        for (var enemy : state.living(RankedBattle.Side.ENEMY)) {
            if (boss.equals(enemy.id()) || boss.endsWith("root_mother")) continue;
            var action = bestAttack(battle, state, enemy.id());
            if (action instanceof RankedBattle.UseSkill) return action;
        }
        return new RankedBattle.Pass();
    }
}
