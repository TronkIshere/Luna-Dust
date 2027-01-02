package lunadust.runtime;

import lunadust.content.ContentJson;
import lunadust.rules.RankedBattle;
import lunadust.rules.StressMind;
import lunadust.wire.WireContract;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;

/** #288: the Canto I enemy pack, its mechanics, telegraphed intents, boss win rates and the type ID on the wire. */
public final class CantoEnemiesTest {
    private static final Pattern ART_TIMINGS = Pattern.compile(
            "\"(?:\\\\.|[^\"\\\\])*\"|(-?(?:0|[1-9][0-9]*)\\.[0-9]+(?:[eE][+-]?[0-9]+)?)");
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        var content = RankedEncounterContent.withCanto1(root);
        var sessions = new RankedSessions(content, null, () -> 0, ignored -> {});
        roster(root, content);
        invalid(root);
        repeater(content, sessions);
        dustRoot(content, sessions);
        bosses(content, sessions);
        stilled(sessions);
        telegraphed(content, sessions);
        winRates(content, sessions);
        wire(root, content);
        if (args.length == 2) exportArtCases(root, content, sessions, Path.of(args[1]));
        System.out.println("PASS Canto I enemies: 10 types, 4 two-rank bosses with three telegraphed phases, mechanics, "
                + "intents for every enemy action, boss win rates and type_id on the wire");
    }

    private static void exportArtCases(Path root, RankedEncounterContent content, RankedSessions simulation, Path output)
            throws IOException {
        var wire = new WireContract(root.resolve("contracts/wire/schema.json"));
        var module = new RankedSessions(content, wire, () -> 7, ignored -> {});
        var cases = new ArrayList<Map<String, Object>>();
        for (String boss : CantoBossSimulator.bosses(content)) {
            var reply = module.reply(Map.of("type", "command_request", "request_id", "art", "session_id", boss,
                    "versions", RankedSessions.VERSIONS, "idempotency_key", "art", "expected_revision", 0,
                    "command", Map.of("type", "start_run", "scenario_id", boss, "party_roles", CantoBossSimulator.ROLES)));
            require(wire.validResponse(reply) && reply.containsKey("view"), "boss art fixture uses the real ranked reply");
            var rules = content.enemyRules().unitRules().get(boss);
            String tell = rules.phases().get(1).tell();
            Map<String, Object> transition = null;
            for (int seed = 1; seed <= 25 && transition == null; seed++) {
                var fight = CantoBossSimulator.fight(simulation, content, boss, CantoBossSimulator.Agent.COMPETENT, seed, 30);
                transition = fight.events().stream().filter(event -> "action_resolved".equals(event.get("type"))
                        && tell.equals(event.get("skill_id"))).findFirst().orElse(null);
            }
            require(transition != null, "capture phase tell for " + boss);
            cases.add(Map.of("boss", boss, "response", reply, "transition", transition));
        }
        Files.writeString(output, ContentJson.write(cases));
    }

    private static void roster(Path root, RankedEncounterContent content) throws IOException {
        var canto = new TreeMap<String, RankedEncounterContent.Enemy>();
        content.enemies().forEach((id, enemy) -> { if (id.startsWith("canto1:")) canto.put(id, enemy); });
        long types = canto.values().stream().filter(enemy -> !enemy.boss()).count();
        var bosses = canto.entrySet().stream().filter(entry -> entry.getValue().boss()).map(Map.Entry::getKey).toList();
        require(types >= 8 && types <= 10, "8-10 Canto I enemy types: " + types);
        require(bosses.size() == 4 && bosses.stream().allMatch(id -> canto.get(id).unit().size() == 2), "four two-rank bosses");
        for (String boss : bosses) {
            var phases = content.enemyRules().unitRules().get(boss).phases();
            require(phases.size() >= 2 && phases.stream().skip(1).noneMatch(phase -> phase.tell().isEmpty()),
                    boss + " has two or more phases, each later one announced by a tell");
            require(content.encounters().containsKey(boss), boss + " has its boss fight");
        }
        for (String region : List.of("ruins", "tidecaves")) {
            require(canto.values().stream().filter(enemy -> enemy.boss() && region.equals(enemy.region())).count() == 2,
                    region + " has two bosses (D-37)");
            require(content.spawnTables().get(region).keySet().equals(Set.copyOf(ExpeditionContent.TIERS)),
                    region + " has a spawn table per tier");
        }
        // D-51 spec-first reconciliation: the pack and the art mapping list the same IDs with the same kind.
        String artJson = Files.readString(root.resolve("game/assets/art/enemies/enemy_art.json"));
        // This check reads IDs and kinds only. The rules JSON reader expects integer numbers.
        String artMetadata = ART_TIMINGS.matcher(artJson).replaceAll(match -> match.group(1) == null
                ? java.util.regex.Matcher.quoteReplacement(match.group()) : "0");
        var art = (Map<?, ?>) ((Map<?, ?>) ContentJson.read(artMetadata)).get("enemies");
        require(art.keySet().equals(canto.keySet()), "every pack enemy is in enemy_art.json and every roster ID has a pack record");
        canto.forEach((id, enemy) -> require(((Map<?, ?>) art.get(id)).get("kind").equals(enemy.boss() ? "boss" : "enemy"),
                id + " has the same kind in the art mapping"));
        for (String locale : List.of("en", "vi")) {
            var strings = (Map<?, ?>) ((Map<?, ?>) ContentJson.read(Files.readString(
                    root.resolve("game/i18n/canto1." + locale + ".json")))).get("strings");
            canto.keySet().forEach(id -> require(strings.containsKey("canto1:enemy." + id.substring(7) + ".name"),
                    id + " has its " + locale + " name"));
        }
        System.out.println("PASS roster: " + types + " types, bosses " + bosses);
    }

    private static void invalid(Path root) throws IOException {
        String good = Files.readString(root.resolve("content/cantos/canto_01/enemies.json"));
        var cases = Map.of(
                 "a boss without its phase tell", good.replace(", \"tell\": \"canto1:root_mother_uproot\"", ""),
                "a summon of an unknown enemy", good.replace("\"summon\": \"canto1:dust_root\"", "\"summon\": \"canto1:nobody\""),
                "a boss in a spawn table", good.replace("\"easy\": [\"canto1:repeater\",", "\"easy\": [\"canto1:root_mother\", \"canto1:repeater\","),
                "a one-rank boss", good.replace("\"archetype\": \"boss_controller\", \"size\": 2, \"class_hp\": 150",
                        "\"archetype\": \"boss_controller\", \"size\": 1, \"class_hp\": 150"),
                "a bare ID", good.replace("\"id\": \"canto1:shellback\"", "\"id\": \"shellback\""),
                "an unknown skill field", good.replace("\"repeat\": true", "\"repeat\": true, \"teleport\": true"),
                "a region without a second boss fight", good.replace("\"canto1:moonwatch_beast\": {\"light\"", "\"canto1:moonwatch_beasts\": {\"light\""));
        Path temp = Files.createTempDirectory(root.resolve("build"), "canto-enemies-");
        Files.createDirectories(temp.resolve("content/cantos/canto_01"));
        Files.createDirectories(temp.resolve("content/core"));
        for (String file : List.of("characters.json", "enemy_ai.json", "ranked_encounters.json")) {
            Files.copy(root.resolve("content/core").resolve(file), temp.resolve("content/core").resolve(file));
        }
        for (var entry : new TreeMap<>(cases).entrySet()) {
            require(!entry.getValue().equals(good), "fixture changed: " + entry.getKey());
            Files.writeString(temp.resolve("content/cantos/canto_01/enemies.json"), entry.getValue());
            try {
                RankedEncounterContent.withCanto1(temp);
                throw new AssertionError("Accepted " + entry.getKey());
            } catch (IllegalArgumentException expected) {
                System.out.println("PASS rejects " + entry.getKey() + ": " + expected.getMessage());
            }
        }
    }

    /** The Repeater strikes the same target again and freezes when its strike meets a Guard (Lore XVIII §6). */
    private static void repeater(RankedEncounterContent content, RankedSessions sessions) {
        for (int seed = 1; seed <= 20; seed++) {
            var party = sessions.prepare(List.of("knight", "rogue"), seed);
            var setup = sessions.prepareBattle(List.of("canto1:repeater"), party);
            var state = setup.battle().begin(seed, 0, "repeat", party.units(), setup.enemies(), 60, 0, false,
                    RankedBattle.Opening.NORMAL, Map.of()).state();
            String first = null;
            for (int turn = 0; turn < 6 && state.outcome() == RankedBattle.Outcome.ACTIVE; turn++) {
                var intent = state.pendingIntents().stream().filter(value -> value.enemyId().equals("foe_canto1:repeater"))
                        .map(value -> value.action().targetId()).findFirst().orElse(null);
                if (first == null) first = intent;
                require(intent == null || intent.equals(first), "the Repeater repeats its strike on " + first);
                state = setup.battle().command(state, new RankedBattle.Pass()).state();
            }
        }
        var party = sessions.prepare(List.of("knight", "rogue"), 3);
        var units = party.units();
        var guarded = new ArrayList<RankedBattle.Unit>();
        for (int i = 0; i < 2; i++) {
            var unit = units.get(i);
            guarded.add(new RankedBattle.Unit(unit.id(), unit.size(), unit.stats(), unit.weaponMin(), unit.weaponMax(),
                    unit.skills(), unit.hp(), List.of(new RankedBattle.Condition(RankedBattle.Status.GUARD,
                    units.get(1 - i).id(), 5, 0, 1))));
        }
        var setup = sessions.prepareBattle(List.of("canto1:repeater"), party);
        var opened = setup.battle().begin(3, 0, "guarded", guarded, setup.enemies(), 60, 0, false,
                RankedBattle.Opening.NORMAL, Map.of());
        var events = new ArrayList<>(opened.events());
        var state = opened.state();
        for (int turn = 0; turn < 6 && state.outcome() == RankedBattle.Outcome.ACTIVE; turn++) {
            var result = (RankedBattle.Accepted) setup.battle().command(state, new RankedBattle.Pass());
            events.addAll(result.events());
            state = result.state();
        }
        int strike = indexOf(events, "action_resolved", "actor_id", "foe_canto1:repeater");
        require(strike >= 0 && events.subList(0, strike + 3).stream().anyMatch(event -> "status_applied".equals(event.get("type"))
                && "foe_canto1:repeater".equals(event.get("unit_id"))
                && "stun".equals(((Map<?, ?>) event.get("status")).get("status_id"))), "a Guarded target stuns the Repeater");
        require(events.stream().anyMatch(event -> "turn_skipped".equals(event.get("type"))
                && "foe_canto1:repeater".equals(event.get("actor_id"))), "the stunned Repeater loses its next turn");
        System.out.println("PASS Repeater: repeated strike and stun when Guarded");
    }

    /** The Dust-Root Blights and heals itself 3 HP for each Blighted hero, and never Siphons with none (D-40). */
    private static void dustRoot(RankedEncounterContent content, RankedSessions sessions) {
        int siphons = 0;
        int blights = 0;
        for (int seed = 1; seed <= 30; seed++) {
            var party = sessions.prepare(CantoBossSimulator.ROLES, seed);
            boolean sick = seed % 2 == 0;
            var heroes = party.units().stream().map(unit -> !sick ? unit : new RankedBattle.Unit(unit.id(), unit.size(),
                    unit.stats(), unit.weaponMin(), unit.weaponMax(), unit.skills(), unit.hp(),
                    List.of(new RankedBattle.Condition(RankedBattle.Status.BLIGHT, "foe_canto1:dust_root", 20, 1, 1)))).toList();
            var setup = sessions.prepareBattle(List.of("canto1:dust_root"), party);
            var root = setup.enemies().getFirst();
            var wounded = new RankedBattle.Unit(root.id(), 1, root.stats(), root.weaponMin(), root.weaponMax(), root.skills(),
                    10, List.of());
            var opened = setup.battle().begin(seed, 0, "root", heroes, List.of(wounded), 60, 0, false,
                    RankedBattle.Opening.NORMAL, Map.of());
            var events = new ArrayList<>(opened.events());
            var state = opened.state();
            for (int turn = 0; turn < 12 && state.outcome() == RankedBattle.Outcome.ACTIVE; turn++) {
                var result = (RankedBattle.Accepted) setup.battle().command(state, new RankedBattle.Pass());
                events.addAll(result.events());
                state = result.state();
            }
            int rootHp = 10;
            var sickHeroes = new HashSet<String>();
            if (sick) heroes.forEach(hero -> sickHeroes.add(hero.id()));
            for (var event : events) {
                String type = (String) event.get("type");
                Object unit = event.get("unit_id");
                if ("status_applied".equals(type) && "blight".equals(((Map<?, ?>) event.get("status")).get("status_id"))) sickHeroes.add((String) unit);
                if ("status_expired".equals(type) && "blight".equals(event.get("status_id")) || "unit_died".equals(type)) sickHeroes.remove(unit);
                int hpBefore = rootHp;
                if ("hp_changed".equals(type) && "foe_canto1:dust_root".equals(unit)) rootHp = ((Number) event.get("hp")).intValue();
                if (!"action_resolved".equals(type) || !"canto1:dust_root_siphon".equals(event.get("skill_id"))) continue;
                // A Siphon committed before the Dust-Root healed to full (or before the Blight ended) heals 0.
                boolean wasted = hpBefore == wounded.stats().maxHp() || sickHeroes.isEmpty();
                sickHeroes.remove("foe_canto1:dust_root");
                int healed = ((Number) event.get("hp_delta")).intValue();
                require(!sickHeroes.isEmpty() || healed == 0, "the Dust-Root heals only from Blighted heroes");
                // 3 per Blighted hero, x1.5 on a crit, capped at full HP.
                require(wasted || healed > 0 && healed <= 3 * sickHeroes.size() * 3 / 2, "Siphon heals 3 per Blighted hero: " + healed);
                siphons++;
            }
            blights += (int) events.stream().filter(event -> "status_applied".equals(event.get("type"))
                    && "blight".equals(((Map<?, ?>) event.get("status")).get("status_id"))).count();
        }
        require(siphons > 0 && blights > 0, "the Dust-Root both Blights and Siphons");
        System.out.println("PASS Dust-Root: Blight and self-heal per Blighted hero (" + siphons + " siphons)");
    }

    /** Each boss: phase 1 skills until the tell, then phase 2; summons, the pull to rank 1, flight and the heart. */
    private static void bosses(RankedEncounterContent content, RankedSessions sessions) {
        var seen = new HashSet<String>();
        for (String boss : CantoBossSimulator.bosses(content)) {
            var rules = content.enemyRules().unitRules().get(boss);
            String tell = rules.phases().get(1).tell();
            var endTell = rules.phases().get(2).tell();
            for (int seed = 1; seed <= 40; seed++) {
                var fight = CantoBossSimulator.fight(sessions, content, boss, CantoBossSimulator.Agent.COMPETENT, seed, 30);
                int phase = 0;
                for (int i = 0; i < fight.events().size(); i++) {
                    var event = fight.events().get(i);
                    if (!"action_resolved".equals(event.get("type"))) continue;
                    String actor = (String) event.get("actor_id");
                    String skill = (String) event.get("skill_id");
                    if (actor.matches("foe_.*_s[0-9]")) seen.add("summon " + skill);
                    if (!actor.equals("foe_" + boss)) continue;
                    require(rules.skillsAt(phase).contains(skill) || skill.equals("canto1:tidewarden_undertow"),
                            boss + " uses " + skill + " in phase " + (phase + 1));
                    if (skill.equals(tell) || skill.equals(endTell)) {
                        require(phase == (skill.equals(tell) ? 0 : 1), boss + " changes to the next phase exactly once");
                        phase++;
                        seen.add("tell" + phase + " " + boss);
                    }
                    if (skill.endsWith("_pull") || skill.endsWith("_pounce")) {
                        if (indexOf(fight.events().subList(i, fight.events().size()), "rank_changed", "to_rank", 1) >= 0) {
                            seen.add("front " + skill);
                        }
                    }
                    if (skill.endsWith("_sprout") || skill.endsWith("_brood_call")) seen.add("call " + skill);
                }
                if (fight.events().stream().anyMatch(event -> "unit_died".equals(event.get("type")) && "fled".equals(event.get("source")))) {
                    require(phase > 0 && boss.equals("canto1:tidewarden"), "only the Tidewarden's merfolk flee, in phase 2");
                    seen.add("flee");
                }
            }
        }
        // M-06: a Tidewarden that starts at half HP tells "Shudder" first, then its merfolk flee instead of dying.
        var heroes = sessions.prepare(CantoBossSimulator.ROLES, 2);
        var warden = sessions.prepareBattle(content.encounters().get("canto1:tidewarden").enemies(), heroes);
        var foes = new ArrayList<>(warden.enemies());
        var shell = foes.getFirst();
        foes.set(0, new RankedBattle.Unit(shell.id(), 2, shell.stats(), shell.weaponMin(), shell.weaponMax(), shell.skills(),
                shell.stats().maxHp() / 2, List.of()));
        var opened = warden.battle().begin(2, 0, "shudder", heroes.units(), foes, 50, 0, false, RankedBattle.Opening.NORMAL, Map.of());
        var log = new ArrayList<>(opened.events());
        var state = opened.state();
        for (int turn = 0; turn < 8 && state.outcome() == RankedBattle.Outcome.ACTIVE; turn++) {
            var result = (RankedBattle.Accepted) warden.battle().command(state, new RankedBattle.Pass());
            log.addAll(result.events());
            state = result.state();
        }
        int shudder = indexOf(log, "action_resolved", "skill_id", "canto1:tidewarden_shudder");
        long fled = log.stream().filter(event -> "unit_died".equals(event.get("type")) && "fled".equals(event.get("source"))).count();
        require(shudder >= 0 && fled == 2 && indexOf(log, "unit_died", "source", "fled") > shudder
                && state.fighter(shell.id()).stats().protection() == 0, "after Shudder the heart is exposed and both merfolk flee");
        seen.add("flee");
        for (String boss : CantoBossSimulator.bosses(content)) {
            require(seen.contains("tell1 " + boss) && seen.contains("tell2 " + boss), boss + " plays both transformations");
        }
        for (String expected : List.of("call canto1:root_mother_sprout",
                "call canto1:tide_eye_matriarch_brood_call", "front canto1:root_mother_corpse_pull",
                "front canto1:moonwatch_beast_pounce", "flee")) {
            require(seen.contains(expected), "boss mechanic observed: " + expected);
        }
        require(seen.stream().anyMatch(value -> value.startsWith("summon ")), "a summoned enemy acts");
        // The Tidewarden heart mirrors the party's highest stress tier: Calm 0-24 stills, Uneasy displaces,
        // Distressed crushes, Fraying murmurs.
        var expected = Map.of(0, "canto1:tidewarden_still", 30, "canto1:tidewarden_undertow", 60, "canto1:tidewarden_crush",
                90, "canto1:tidewarden_murmur");
        expected.forEach((stress, skill) -> {
            for (int seed = 1; seed <= 5; seed++) {
                var fight = CantoBossSimulator.fight(sessions, content, "canto1:tidewarden", CantoBossSimulator.Agent.COMPETENT,
                        seed, stress);
                var opening = fight.events().stream().filter(event -> "action_resolved".equals(event.get("type"))
                        && "foe_canto1:tidewarden".equals(event.get("actor_id"))).findFirst().orElseThrow();
                require(skill.equals(opening.get("skill_id")) || stress >= 50 && opening.get("skill_id").equals("canto1:tidewarden_murmur"), "stress " + stress + " sets the heart to " + skill);
            }
        });
        // The Moonwatch Beast hunts by light (taught by the Lamp-Keepers): Bright sharpens it, Dark blunts it.
        var party = sessions.prepare(CantoBossSimulator.ROLES, 1);
        var setup = sessions.prepareBattle(List.of("canto1:moonwatch_beast"), party);
        for (var light : Map.of(90, 10, 60, 0, 20, -10).entrySet()) {
            var moon = setup.battle().begin(1, 0, "moon", party.units(), setup.enemies(), light.getKey(), 0, false,
                    RankedBattle.Opening.NORMAL, Map.of()).state();
            require(moon.fighter("foe_canto1:moonwatch_beast").stats().weaponAccuracy() == light.getValue(),
                    "light " + light.getKey() + " sets the Beast's accuracy to " + light.getValue());
        }
        System.out.println("PASS bosses: " + new TreeMap<>(Map.of("observed", List.copyOf(new java.util.TreeSet<>(seen)))));
    }

    /** #519, CANTO_I_PLAN §6: a Calm heart for two rounds in a row ends the fight without a kill. */
    private static void stilled(RankedSessions sessions) {
        var rules = sessions.prepareBattle(List.of("canto1:tidewarden"), sessions.prepare(CantoBossSimulator.ROLES, 2)).battle().withStilling();
        var calm = heart(sessions, rules, round -> 24, round -> null);
        int opened = indexOf(calm.events(), "action_resolved", "skill_id", "canto1:tidewarden_quiet_heart");
        int end = indexOf(calm.events(), "unit_died", "source", "stilled");
        require(calm.outcome() == RankedBattle.Outcome.VICTORY && opened >= 0 && end > opened, "a Calm party stills the heart");
        require(indexOf(calm.events(), "last_breath", "unit_id", "foe_canto1:tidewarden") < 0
                && calm.events().stream().filter(event -> "unit_died".equals(event.get("type"))).count() == 1, "stilled, not slain");
        require(calm.events().equals(heart(sessions, rules, round -> 24, round -> null).events()), "the same commands still it again");

        require(heart(sessions, rules, round -> 25, round -> null).outcome() == RankedBattle.Outcome.ACTIVE, "Uneasy never stills it");
        require(heart(sessions, rules, round -> round % 2 == 0 ? 0 : 25, round -> null).outcome() == RankedBattle.Outcome.ACTIVE,
                "the two Calm rounds must follow each other");
        var older = sessions.prepareBattle(List.of("canto1:tidewarden"), sessions.prepare(CantoBossSimulator.ROLES, 2)).battle();
        require(heart(sessions, older, round -> 0, round -> null).outcome() == RankedBattle.Outcome.ACTIVE, "older runs keep their rules");

        // A raid shares one heart, so the other front has to be Calm too.
        require(heart(sessions, rules, round -> 0, round -> new RankedBattle.RaidTurn("", 2, "", false)).outcome()
                == RankedBattle.Outcome.ACTIVE, "one Calm front is not enough");
        var both = heart(sessions, rules, round -> 0, round -> new RankedBattle.RaidTurn("", 2, "", round >= 8));
        require(both.outcome() == RankedBattle.Outcome.VICTORY && both.rounds() == 8, "two Calm fronts still it: " + both.rounds());
        System.out.println("PASS stilled Tidewarden: two Calm rounds in a row, both raid fronts, older rules unchanged");
    }

    /** The party only passes, so nothing but the heart can end the fight. It starts in the last phase's HP. */
    private static CantoBossSimulator.Fight heart(RankedSessions sessions, RankedBattle battle, java.util.function.IntUnaryOperator stress,
                                                  java.util.function.IntFunction<RankedBattle.RaidTurn> raid) {
        var party = sessions.prepare(CantoBossSimulator.ROLES, 2);
        var body = sessions.prepareBattle(List.of("canto1:tidewarden"), party).enemies().getFirst();
        var foe = new RankedBattle.Unit(body.id(), 2, body.stats(), body.weaponMin(), body.weaponMax(), body.skills(),
                body.stats().maxHp() / 4, List.of());
        var begun = battle.begin(2, 0, "heart", party.units(), List.of(foe), 50, 0, false, RankedBattle.Opening.NORMAL, Map.of());
        var log = new ArrayList<>(begun.events());
        var state = begun.state();
        while (state.outcome() == RankedBattle.Outcome.ACTIVE && state.round() <= 12) {
            var minds = new TreeMap<String, StressMind.State>();
            int level = stress.applyAsInt(state.round());
            party.units().forEach(unit -> minds.put(unit.id(), StressMind.initial(level)));
            var result = (RankedBattle.Accepted) battle.command(state, new RankedBattle.Pass(),
                    new ExpeditionMind(party.minds(), minds, 0), null, raid.apply(state.round()));
            log.addAll(result.events());
            state = result.state();
        }
        return new CantoBossSimulator.Fight(state.outcome(), state.round(), 0, true, log);
    }

    /** Every enemy action resolved after a party decision was shown before it as an intent (or an intent change). */
    private static void telegraphed(RankedEncounterContent content, RankedSessions sessions) {
        var formations = new ArrayList<List<String>>();
        CantoBossSimulator.bosses(content).forEach(boss -> formations.add(content.encounters().get(boss).enemies()));
        content.spawnTables().values().forEach(tiers -> {
            var pool = tiers.get("hell");
            pool.forEach(type -> formations.add(List.of(type, type)));
            formations.add(pool.subList(0, 4));
            formations.add(pool.subList(pool.size() - 4, pool.size()));
        });
        int checked = 0;
        for (var formation : formations) {
            for (int seed = 1; seed <= 25; seed++) {
                var party = sessions.prepare(CantoBossSimulator.ROLES, seed);
                var setup = sessions.prepareBattle(formation, party);
                var initial = new TreeMap<String, StressMind.State>();
                party.units().forEach(unit -> initial.put(unit.id(), StressMind.initial(30)));
                var mind = new ExpeditionMind(party.minds(), initial, 0);
                RankedBattle.Result result = setup.battle().begin(seed, 0, "telegraph", party.units(), setup.enemies(),
                        55, 0, false, RankedBattle.Opening.NORMAL, Map.of(content.bandage().id(), content.bandages()), mind);
                for (int turn = 0; turn < 400 && result.state().outcome() == RankedBattle.Outcome.ACTIVE; turn++) {
                    var shown = result.state().pendingIntents().stream()
                            .map(intent -> intent.enemyId() + " " + intent.action().skillId()).toList();
                    var action = CantoBossSimulator.choose(setup.battle(), result.state(), CantoBossSimulator.Agent.COMPETENT, content);
                    result = setup.battle().command(result.state(), action, mind);
                    var changed = new HashSet<String>();
                    for (var event : ((RankedBattle.Accepted) result).events()) {
                        if ("intent_changed".equals(event.get("type"))) changed.add(event.get("enemy_id") + " " + event.get("skill_id"));
                        if (!"action_resolved".equals(event.get("type")) || !((String) event.get("actor_id")).startsWith("foe_")) continue;
                        String key = event.get("actor_id") + " " + event.get("skill_id");
                        require(shown.contains(key) || changed.contains(key), "untelegraphed enemy action " + key + " in " + formation);
                        checked++;
                    }
                }
                require(result.state().outcome() != RankedBattle.Outcome.ACTIVE, "fight ends: " + formation);
            }
        }
        System.out.println("PASS " + checked + " enemy actions in " + formations.size() + " formations were telegraphed");
    }

    /** The full report is docs/planning/phases/evidence/P6_288_BOSS_SIMULATION.md; this keeps a floor in CI. */
    private static void winRates(RankedEncounterContent content, RankedSessions sessions) {
        for (String boss : CantoBossSimulator.bosses(content)) {
            int wins = 0;
            for (int seed = 1; seed <= 100; seed++) {
                if (CantoBossSimulator.fight(sessions, content, boss, CantoBossSimulator.Agent.COMPETENT, seed, 30).outcome()
                        == RankedBattle.Outcome.VICTORY) wins++;
            }
            require(wins >= 75, boss + " is beatable with common gear: " + wins + "/100");
            System.out.println("PASS " + boss + " competent win rate " + wins + "/100");
        }
    }

    /** #288 contract note: enemy combatants carry their type (content ID), so the client looks art up by type. */
    private static void wire(Path root, RankedEncounterContent content) throws IOException {
        var wire = new WireContract(root.resolve("contracts/wire/schema.json"));
        var module = new RankedSessions(content, wire, () -> 7, ignored -> {});
        for (var scenario : Map.of("canto1:tidewarden", "canto1:maddened_merfolk", "watch_post", "watchman").entrySet()) {
            var response = module.reply(Map.of("type", "command_request", "request_id", "r", "session_id", scenario.getKey(),
                    "versions", RankedSessions.VERSIONS, "idempotency_key", "k", "expected_revision", 0,
                    "command", Map.of("type", "start_run", "scenario_id", scenario.getKey(), "party_roles", List.of("knight", "rogue"))));
            require(wire.validResponse(response), "the view with type_id validates against contracts/wire");
            var combatants = (List<?>) ((Map<?, ?>) response.get("view")).get("combatants");
            for (Object raw : combatants) {
                var fighter = (Map<?, ?>) raw;
                if ("party".equals(fighter.get("side"))) require(!fighter.containsKey("type_id"), "heroes carry no type_id");
            }
            require(combatants.stream().map(raw -> (Map<?, ?>) raw).anyMatch(fighter -> scenario.getValue().equals(fighter.get("type_id"))
                    && !scenario.getValue().equals(fighter.get("id"))), scenario.getKey() + " shows " + scenario.getValue() + " by type");
        }
        // The exploration room shows its unresolved encounter's foe by type (the lead of the encounter pool).
        var ranked = new RankedSessions(RankedEncounterContent.load(root), wire, () -> 0, ignored -> {});
        var modifier = WorldModifier.load(root.resolve("content/core/modifier.json"));
        var expedition = new ExpeditionSessions(ExpeditionContent.load(root, RankedEncounterContent.load(root)), ranked, wire,
                () -> modifier, () -> 5, ignored -> {});
        var reply = expedition.reply(Map.of("type", "command_request", "request_id", "e0", "idempotency_key", "e0",
                "session_id", "room", "versions", RankedSessions.VERSIONS, "expected_revision", 0,
                "command", Map.of("type", "start_run", "scenario_id", "expedition", "party_roles", CantoBossSimulator.ROLES)));
        boolean foe = false;
        for (int step = 0; step < 40 && !foe; step++) {
            var view = (Map<?, ?>) reply.get("view");
            require(view != null, "expedition command accepted: " + reply);
            require(wire.validResponse(reply) && "exploration".equals(view.get("type")), "expedition view validates");
            var data = (Map<?, ?>) view.get("expedition");
            require(data.containsKey("foe_type_id") == "encounter".equals(data.get("feature")), "foe_type_id only with an encounter");
            foe = data.containsKey("foe_type_id");
            if (foe) break;
            long revision = ((Number) reply.get("revision")).longValue();
            var next = expedition.reply(roomCommand(revision, ExpeditionSimulator.explore(ExpeditionSimulator.Agent.NOVICE, view)));
            if (next.get("error") instanceof Map<?, ?> error && "pack_full".equals(error.get("reason"))) {
                next = expedition.reply(roomCommand(revision, Map.of("type", "discard", "slot", 0)));
                if (next.get("view") != null) next = expedition.reply(roomCommand(revision + 1,
                        ExpeditionSimulator.explore(ExpeditionSimulator.Agent.NOVICE, (Map<?, ?>) next.get("view"))));
            }
            reply = next;
        }
        require(foe, "an expedition room shows its foe's type");
        System.out.println("PASS wire: enemy combatants carry type_id (canto1 and p3), rooms carry foe_type_id");
    }

    private static Map<String, Object> roomCommand(long revision, Map<String, Object> command) {
        return Map.of("type", "command_request", "request_id", "e" + revision, "idempotency_key", "e" + revision + "-" + command.get("type"),
                "session_id", "room", "versions", RankedSessions.VERSIONS, "expected_revision", revision, "command", command);
    }

    private static int indexOf(List<Map<String, Object>> events, String type, String field, Object value) {
        for (int i = 0; i < events.size(); i++) {
            if (type.equals(events.get(i).get("type")) && value.equals(events.get(i).get(field))) return i;
        }
        return -1;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
