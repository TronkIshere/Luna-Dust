package lunadust.rules;

import static lunadust.rules.DungeonGenerator.Direction.EAST;
import static lunadust.rules.DungeonGenerator.Direction.NORTH;
import static lunadust.rules.DungeonGenerator.Direction.SOUTH;
import static lunadust.rules.DungeonGenerator.Direction.WEST;
import static lunadust.rules.DungeonGenerator.Kind.*;
import static lunadust.rules.Exploration.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class ExplorationTest {
    private static final String[] ROOMS = {"entry", "curio", "camp", "trap", "watch", "objective", "exit"};
    private static final DungeonGenerator.Kind[] KINDS =
            {ENTRY, PASSAGE, PASSAGE, PASSAGE, PASSAGE, OBJECTIVE, EXTRACTION};
    private static final Member SCOUT = new Member("scout", 20, 16, 10, 13, 8);
    private static final Member GUARD = new Member("guard", 25, 25, 0, 9, 0);
    private static final Move FORWARD = new Move("east");
    private static final Move BACK = new Move("west");

    public static void main(String[] arguments) throws Exception {
        var rules = new Exploration(layout(), Map.of(
                "curio", new Curio("key", 0, "relic"),
                "camp", new Camp(),
                "trap", new Trap(0, 3, 4),
                "watch", new Encounter("watch", true, 0),
                "objective", new Treasure("cache")));
        var supplies = List.of(supply("key"), supply("ration"), supply("ration"), supply("lantern_oil"));
        var initial = rules.start(11, 80, 6, List.of(SCOUT, GUARD), supplies);
        var dim = step(rules, initial, FORWARD).state();
        require(dim.light() == 74 && dim.transitions() == 1, "Room transition must charge six light once");
        var slower = rules.start(11, 80, 2, List.of(SCOUT, GUARD), supplies);
        require(step(rules, slower, FORWARD).state().light() == 78, "Embark-pinned decay modifier");
        reject(rules, initial, BACK, "invalid_exit");
        reject(rules, initial, new Extract(), "extraction_unavailable");
        reject(rules, initial, null, "invalid_command");
        reject(rules, dim, new Interact("unknown", null), "invalid_member");
        reject(rules, dim, new Interact("scout", "ration"), "wrong_supply");
        var opened = step(rules, dim, new Interact("scout", "key")).state();
        require(opened.pack().stream().noneMatch(item -> item.id().equals("key"))
                && opened.pack().stream().anyMatch(item -> item.id().equals("relic")), "Matched supply trading for curio loot");
        require(opened.light() == dim.light() && opened.transitions() == dim.transitions(), "Interaction must not charge room costs");
        reject(rules, opened, new Interact("scout", null), "interaction_unavailable");

        var fullSupplies = Collections.nCopies(16, supply("ration"));
        var full = step(rules, rules.start(11, 100, 6, List.of(SCOUT, GUARD), fullSupplies), FORWARD).state();
        require(full.pack().size() == 16, "Pack must support sixteen occupied slots");
        reject(rules, full, new Discard(16), "invalid_slot");
        require(step(rules, full, new Discard(15)).state().pack().size() == 15, "Discard frees one pack slot");

        var route = new Exploration(layout(), Map.of());
        var routeInitial = route.start(11, 80, 6, List.of(SCOUT, GUARD), supplies);
        reject(route, initial, FORWARD, "rules_mismatch");
        reject(route, route.start(11, 100, 6, List.of(SCOUT), supplies), new UseOil(), "light_full");
        reject(route, route.start(11, 80, 6, List.of(SCOUT), List.of()), new UseOil(), "missing_supply");
        var moondew = new PackItem(ForgeSupplies.RAW, ItemKind.MINERAL, 2);
        var field = route.start(11, 80, 6, List.of(SCOUT, GUARD), List.of(moondew));
        reject(route, field, new UseFieldItem(GUARD.id(), ForgeSupplies.RAW), "invalid_command");
        var treated = step(route, field, new UseFieldItem(SCOUT.id(), ForgeSupplies.RAW)).state();
        require(treated.party().getFirst().hp() == SCOUT.hp() + 3
                && treated.pack().getFirst().quantity() == 1 && treated.roomId().equals(field.roomId()),
                "Inhaling Moondew heals a wounded member, spends exactly one unit and keeps the party in the room");
        var fed = travel(route, route.start(11, 100, 6, List.of(SCOUT, GUARD), List.of(supply("ration"))), 6);
        var starving = travel(route, route.start(11, 100, 6, List.of(SCOUT, GUARD), List.of()), 6);
        require(fed.pack().isEmpty() && starving.party().getFirst().hp() < fed.party().getFirst().hp()
                && starving.party().getFirst().stress() > fed.party().getFirst().stress(), "Sixth transition meal or starvation");
        var dark = step(route, route.start(11, 50, 6, List.of(SCOUT, GUARD), supplies), FORWARD).state();
        var pitch = step(route, route.start(11, 25, 6, List.of(SCOUT, GUARD), supplies), FORWARD).state();
        require(dark.lightBand().name().equals("DARK") && dark.party().getFirst().stress() == SCOUT.stress() + 2,
                "Darkness applies the Dark band and two stress per transition");
        require(pitch.lightBand().name().equals("PITCH") && pitch.party().getFirst().stress() == SCOUT.stress() + 4,
                "Pitch applies four stress per transition");
        require(dark.lightBand() != dim.lightBand() && slower.lightBand() != dim.lightBand(), "Distinct light bands");
        require(step(rules, dim, new UseOil()).state().light() > dim.light(), "Lantern oil raises light");

        var partial = step(route, travel(route, routeInitial, 6), new Extract()).state();
        require(partial.ending() == Ending.PARTIAL_EXTRACTION, "Arrive and extract without completing the objective");
        var atObjective = travel(route, routeInitial, 5);
        var completed = step(route, atObjective, new Interact("scout", null)).state();
        var fullExtraction = step(route, step(route, completed, FORWARD).state(), new Extract()).state();
        require(fullExtraction.ending() == Ending.FULL_EXTRACTION, "Complete the objective then extract");
        var retreated = step(rules, opened, new DesperateRetreat()).state();
        require(retreated.ending() == Ending.DESPERATE_RETREAT
                && retreated.party().getFirst().stress() == opened.party().getFirst().stress() + 15
                && retreated.pack().stream().noneMatch(item -> item.id().equals("relic")),
                "Desperate Retreat adds stress and forfeits found loot");
        reject(rules, retreated, FORWARD, "expedition_ended");

        var camp = travel(rules, initial, 2);
        reject(rules, initial, new CampRest("scout", CampSkill.TEND), "camp_unavailable");
        reject(rules, camp, new CampRest("scout", null), "invalid_camp_skill");
        var rested = step(rules, camp, new CampRest("scout", CampSkill.TEND)).state();
        require(rested.transitions() == camp.transitions() && rested.pack().size() < camp.pack().size()
                && rested.party().getFirst().hp() > camp.party().getFirst().hp(),
                "A camp rest in a safe room spends rations and treats HP");

        var approachEvents = new HashSet<String>();
        var openings = new HashSet<RankedBattle.Opening>();
        var trapOutcomes = new HashSet<Object>();
        boolean nightEvent = false;
        for (int seed = 0; seed < 100; seed++) {
            var base = rules.start(seed, 100, 6, List.of(SCOUT, GUARD), supplies);
            var comfort = step(rules, travel(rules, base, 2), new CampRest("scout", CampSkill.COMFORT));
            require(comfort.state().party().getFirst().stress() < SCOUT.stress(), "Comfort reduces stress");
            nightEvent |= comfort.events().stream().anyMatch(event -> event.kind().equals("night_event"));
            var trap = travel(rules, base, 3);
            reject(rules, trap, FORWARD, "room_blocked");
            var disarmed = step(rules, trap, new Interact("scout", null));
            var trapEvent = disarmed.events().stream().filter(event -> event.kind().equals("trap_resolved")).findFirst().orElseThrow();
            boolean success = Boolean.TRUE.equals(trapEvent.data().get("success"));
            trapOutcomes.add(success);
            require(disarmed.state().party().getFirst().hp() == (success ? SCOUT.hp() : SCOUT.hp() - 3),
                    "Trap failure applies its configured damage");
            var watch = step(rules, disarmed.state(), FORWARD).state();
            for (boolean avoid : List.of(true, false)) {
                var action = new Approach("scout", avoid);
                var result = step(rules, watch, action);
                require(result.equals(step(rules, watch, action)), "Retry evaluates the same encounter roll");
                result.events().forEach(event -> approachEvents.add(event.kind()));
                var pending = result.state().pendingEncounter();
                if (pending != null) {
                    openings.add(pending.opening());
                    reject(rules, result.state(), new DesperateRetreat(), "combat_active");
                }
            }
        }
        require(approachEvents.containsAll(List.of("encounter_avoided", "encounter_started")),
                "Visible encounters can be bypassed or start combat");
        require(openings.containsAll(List.of(RankedBattle.Opening.values())),
                "Encounter rolls cover advantage, ordinary approach and surprise");
        require(nightEvent && trapOutcomes.equals(java.util.Set.of(true, false)), "Both trap outcomes and a camp night event occur");
        require(checkChance(14, -8) == 58 && checkChance(1, -100) == 5 && checkChance(30, 100) == 95,
                "Attribute checks use the documented slope and clamps");
        require(LightBand.at(76).showsFullIntent() && !LightBand.at(75).showsFullIntent()
                && LightBand.at(51) == LightBand.DIM && LightBand.at(50).accuracy() == -5
                && LightBand.at(26).critical() == 3 && LightBand.at(25).accuracy() == -10
                && LightBand.at(0).critical() == 6, "Every light boundary and combat presentation modifier");

        var cache = new Exploration(layout(), Map.of("curio", new Treasure("relic")));
        var fullCache = step(cache, cache.start(11, 80, 6, List.of(SCOUT), fullSupplies), FORWARD).state();
        var search = new Interact("scout", null);
        require(cache.apply(fullCache, search) instanceof Rejected rejected && rejected.code().equals("pack_full")
                && rejected.retryable() && rejected.state() == fullCache, "A full pack leaves the treasure available");
        var freeSlot = step(cache, fullCache, new Discard(15)).state();
        var recovered = step(cache, freeSlot, search).state();
        require(recovered.pack().size() == 16 && recovered.pack().getLast().id().equals("relic"),
                "A discarded slot can be reused to take the treasure");

        var fightRules = new Exploration(layout(), Map.of("curio", new Encounter("watch", false, 0)));
        var watch = step(fightRules, fightRules.start(11, 80, 6, List.of(SCOUT, GUARD), supplies), FORWARD).state();
        reject(fightRules, watch, new Approach("scout", true), "encounter_unavoidable");
        var fighting = step(fightRules, watch, new Approach("scout", false)).state();
        // #257: a real-time strike or catch decides the opening without the detection roll.
        require(step(fightRules, watch, new Approach("scout", false, Initiative.PARTY)).state().pendingEncounter().opening()
                == RankedBattle.Opening.ADVANTAGE, "Striking the foe first opens with advantage");
        require(step(fightRules, watch, new Approach("scout", false, Initiative.ENEMY)).state().pendingEncounter().opening()
                == RankedBattle.Opening.SURPRISED, "A foe that catches the party opens surprised");
        reject(fightRules, watch, new Approach("scout", true, Initiative.PARTY), "encounter_unavoidable");
        var extraLoot = new ArrayList<>(fighting.pack());
        extraLoot.add(new PackItem("forged", ItemKind.FOUND_LOOT));
        reject(fightRules, fighting, new ResolveBattle(BattleOutcome.VICTORY, fighting.party(),
                fighting.light(), extraLoot, fighting.sequence()), "invalid_battle_result");
        var battleRetreat = step(fightRules, fighting, new ResolveBattle(BattleOutcome.RETREAT, fighting.party(),
                fighting.light(), fighting.pack(), fighting.sequence() + 4)).state();
        require(battleRetreat.ending() == null && battleRetreat.roomId().equals("entry")
                && battleRetreat.transitions() == fighting.transitions() && battleRetreat.sequence() == fighting.sequence() + 5,
                "Combat retreat returns to prior room and preserves the accepted command timeline");
        var dead = List.of(new Member("scout", 20, 0, 10, 13, 8, 30, true),
                new Member("guard", 25, 0, 0, 9, 0, 30, true));
        var wipe = step(fightRules, fighting, new ResolveBattle(BattleOutcome.WIPE, dead,
                fighting.light(), fighting.pack(), fighting.sequence() + 4)).state();
        require(wipe.ending() == Ending.PARTY_WIPE && wipe.pack().isEmpty() && wipe.ending().reward() == Reward.NONE,
                "A party wipe loses the pack and pays no reward");
        require(fullExtraction.ending().reward() == Reward.FULL && fullExtraction.ending().securesLoot()
                && partial.ending().reward() == Reward.PARTIAL && partial.ending().securesLoot(), "Extraction reward policy");
        verifyHazardDeaths();
        verifyVisibility();

        var replayScripts = List.of(
                new Script("curio-supply", rules, initial, List.of(FORWARD, new Interact("scout", "key"), new DesperateRetreat())),
                new Script("trap", rules, initial, List.of(FORWARD, FORWARD, FORWARD, new Interact("scout", null), BACK)),
                new Script("partial", route, routeInitial, List.of(FORWARD, FORWARD, FORWARD, FORWARD, FORWARD, FORWARD, new Extract())),
                new Script("starvation", route, route.start(11, 32, 6, List.of(SCOUT, GUARD), List.of()),
                        List.of(FORWARD, FORWARD, FORWARD, FORWARD, FORWARD, FORWARD, new Extract())),
                new Script("oil-and-backtrack", route, routeInitial, List.of(FORWARD, FORWARD, new UseOil(), BACK, BACK)));
        var measured = new ArrayList<String>();
        for (Script script : replayScripts) {
            String actual = replay(script);
            require(actual.equals(replay(script)), script.name() + " must reproduce ordered commands, events and state");
            measured.add(script.name() + "\t" + actual);
        }
        if (arguments.length == 1 && arguments[0].equals("--record")) {
            measured.forEach(System.out::println);
        } else {
            var expected = Files.readAllLines(Path.of(arguments[0]));
            require(measured.equals(expected), "Golden exploration traces changed: " + measured);
            System.out.println("PASS " + measured.size() + " ordered exploration golden replays");
        }
    }

    private static String replay(Script script) throws Exception {
        var state = script.initial();
        var trace = new ArrayList<String>();
        for (Command command : script.commands()) {
            trace.add(command.toString());
            var accepted = step(script.engine(), state, command);
            for (Event event : accepted.events()) {
                trace.add(event.kind() + " " + new TreeMap<>(event.data()));
            }
            state = accepted.state();
        }
        trace.add(state.hash());
        byte[] bytes = String.join("\n", trace).getBytes(StandardCharsets.UTF_8);
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    private static void verifyVisibility() {
        var base = layout();
        var rooms = new LinkedHashMap<>(base.rooms());
        var junction = rooms.get("curio");
        rooms.put("curio", new DungeonGenerator.Room("curio", junction.cell(), junction.kind(), junction.template(),
                Map.of(WEST, "entry", EAST, "camp", NORTH, "hidden")));
        rooms.put("hidden", new DungeonGenerator.Room("hidden", new DungeonGenerator.Cell(1, -1), HIDDEN,
                "hidden", Map.of(SOUTH, "curio")));
        var layout = new DungeonGenerator.Layout(base.entry(), base.objective(), base.extraction(), rooms);
        var engine = new Exploration(layout, Map.of("curio", new Treasure("relic"),
                "hidden", new AuthoredEvent("lost_echo", 3)));
        int brightFinds = 0;
        int pitchFinds = 0;
        int brightLoot = 0;
        int pitchLoot = 0;
        for (int seed = 0; seed < 100; seed++) {
            var bright = step(engine, engine.start(seed, 100, 6, List.of(SCOUT), List.of()), FORWARD).state();
            var pitch = step(engine, engine.start(seed, 18, 6, List.of(SCOUT), List.of()), FORWARD).state();
            if (engine.visibleExits(bright).containsKey("north")) brightFinds++;
            if (engine.visibleExits(pitch).containsKey("north")) {
                pitchFinds++;
                var hidden = step(engine, pitch, new Move("north")).state();
                var echo = step(engine, hidden, new Interact("scout", null));
                require(echo.events().stream().anyMatch(event -> event.kind().equals("authored_event")),
                        "Discovered hidden room supports its authored feature");
            } else {
                reject(engine, pitch, new Move("north"), "invalid_exit");
            }
            brightLoot += step(engine, bright, new Interact("scout", null)).state().pack().size();
            pitchLoot += step(engine, pitch, new Interact("scout", null)).state().pack().size();
        }
        require(pitchFinds > brightFinds && brightFinds < 100 && pitchLoot > brightLoot,
                "More darkness reveals more hidden rooms and bonus loot for the same seeds");
    }

    private static void verifyHazardDeaths() {
        var engine = new Exploration(layout(), Map.of("curio", new Trap(-100, 3, 2)));
        var deathOutcomes = new HashSet<Boolean>();
        var noRations = new Exploration(layout(), Map.of());
        var weak = new Member("scout", 20, 2, 0, 13, 8);
        require(travel(noRations, noRations.start(11, 100, 6, List.of(weak), List.of()), 6)
                .party().getFirst().lastBreath(), "Hunger reaches Last Breath before death");
        for (int seed = 0; seed < 100; seed++) {
            var critical = new Member("scout", 20, 0, 0, 13, 8);
            var before = step(engine, engine.start(seed, 100, 6, List.of(critical), List.of()), FORWARD).state();
            var hazard = step(engine, before, new Interact("scout", null));
            if (hazard.events().stream().noneMatch(event -> event.kind().equals("deathblow"))) continue;
            boolean dead = hazard.state().party().getFirst().dead();
            deathOutcomes.add(dead);
            require(dead ? hazard.state().ending() == Ending.PARTY_WIPE : hazard.state().party().getFirst().lastBreath(),
                    "A repeated hazard on Last Breath rolls Deathblow and can wipe the party");
        }
        require(deathOutcomes.size() == 2, "Both Last Breath outcomes exercised");
    }

    private static State travel(Exploration rules, State state, int rooms) {
        for (int i = 0; i < rooms; i++) {
            state = step(rules, state, FORWARD).state();
        }
        return state;
    }

    private static Accepted step(Exploration rules, State state, Command command) {
        var result = rules.apply(state, command);
        require(result instanceof Accepted, "Expected accepted " + command + " in " + state.roomId() + ": " + result);
        return (Accepted) result;
    }

    private static void reject(Exploration rules, State state, Command command, String expectedError) {
        var result = rules.apply(state, command);
        require(result instanceof Rejected rejected && rejected.state() == state && rejected.code().equals(expectedError),
                "Documented rejection must keep the state and sequence for " + command);
    }

    private static PackItem supply(String id) {
        return new PackItem(id, ItemKind.SUPPLY);
    }

    private static DungeonGenerator.Layout layout() {
        var rooms = new LinkedHashMap<String, DungeonGenerator.Room>();
        for (int i = 0; i < ROOMS.length; i++) {
            var exits = new LinkedHashMap<DungeonGenerator.Direction, String>();
            if (i > 0) exits.put(WEST, ROOMS[i - 1]);
            if (i < ROOMS.length - 1) exits.put(EAST, ROOMS[i + 1]);
            var id = ROOMS[i];
            rooms.put(id, new DungeonGenerator.Room(id, new DungeonGenerator.Cell(i, 0), KINDS[i], id, exits));
        }
        return new DungeonGenerator.Layout("entry", "objective", "exit", rooms);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private record Script(String name, Exploration engine, State initial, List<Command> commands) {}
}
