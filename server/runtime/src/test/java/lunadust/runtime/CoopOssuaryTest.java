package lunadust.runtime;

import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

final class CoopOssuaryTest {
    private static final Instant DEPARTURE = Instant.parse("2026-11-30T07:00:00Z");
    private final HostedAuthority.Content content;
    private final HostedCoopExpedition live;
    private final String tier;
    private final String scenario;
    private final boolean procedural;
    private Map<?, ?> plans;
    private int wellSeed;
    private boolean full;
    private int partySize = 2;
    private boolean stilled;
    private static final List<String> FOUR = List.of("knight_1", "rogue_2", "barber_surgeon_3", "dustreader_4");
    private final List<Consumer<HostedCoopExpedition>> commands = new ArrayList<>();
    private Instant now = DEPARTURE;
    private long nextWorker = 1;

    private CoopOssuaryTest(Path root, String tier) throws Exception {
        this(root, tier, OssuaryDungeon.BOSS);
    }

    private CoopOssuaryTest(Path root, String tier, String scenario) throws Exception {
        this(root, tier, scenario, false);
    }

    private CoopOssuaryTest(Path root, String tier, String scenario, boolean procedural) throws Exception {
        this.scenario = scenario;
        this.procedural = procedural;
        content = HostedAuthority.Content.load(root);
        this.tier = tier;
        live = embark();
    }

    static void verify(Path root) throws Exception {
        verifyShortLines();
        verifyWell(root);
        new CoopOssuaryTest(root, "easy").complete();
        new CoopOssuaryTest(root, "hell").shifts();
        new CoopOssuaryTest(root, "easy", MoonwatchDungeon.BOSS).temple();
        new CoopOssuaryTest(root, "easy", RiptideDungeon.BOSS).riptide();
        new CoopOssuaryTest(root, "easy", TidewardenDungeon.BOSS).tidewarden();
        new CoopOssuaryTest(root, "hell", OssuaryDungeon.BOSS, true).proceduralHell();
        new CoopOssuaryTest(root, "easy", OssuaryDungeon.BOSS, true).mining();
    }

    /** #521: an owner with one hero left must not lock the line, or the party could never open its boss fight. */
    private static void verifyShortLines() {
        for (var heroes : List.of(List.of(1, 4), List.of(4, 1), List.of(1, 1), List.of(2, 2), List.of(1, 1, 1))) {
            var owners = java.util.stream.LongStream.rangeClosed(1, heroes.size()).boxed().toList();
            var line = new CoopDeployment(owners, Map.of(), 0);
            for (int i = 0; i < heroes.size(); i++) line.offer(owners.get(i), FOUR.subList(0, heroes.get(i)));
            for (long owner : owners) line.confirm(owner);
            int places = heroes.size() == 3 ? 3 : heroes.stream().mapToInt(count -> Math.min(2, count)).sum();
            check(line.actors().stream().map(CoopPartyRules.Actor::rank).toList()
                    .equals(java.util.stream.IntStream.rangeClosed(1, places).boxed().toList()), heroes + " " + line.actors());
        }
        var spare = new CoopDeployment(List.of(1L, 2L, 3L), Map.of(), 0);
        for (long owner = 1; owner <= 3; owner++) spare.offer(owner, FOUR.subList(0, owner == 2 ? 4 : 1));
        try {
            spare.confirm(1);
            throw new AssertionError("The fourth place was left empty with a hero to spare");
        } catch (HostedCoopExpedition.Refused refused) {
            check("formation_incomplete".equals(refused.getMessage()), refused);
        }
    }

    private CoopOssuaryTest(Path root, int seed, String difficulty) throws Exception {
        this(root, seed, difficulty, false);
    }

    private CoopOssuaryTest(Path root, int seed, String difficulty, boolean full) throws Exception {
        this(root, seed, difficulty, full, 2);
    }

    private CoopOssuaryTest(Path root, int seed, String difficulty, boolean full, int partySize) throws Exception {
        this(root,seed,difficulty,full,partySize,OssuaryDungeon.BOSS,"ossuary_well");
    }

    private CoopOssuaryTest(Path root,int seed,String difficulty,boolean full,int partySize,String boss,String map) throws Exception {
        this.full = full;
        this.partySize = partySize;
        content = HostedAuthority.Content.load(root);
        plans = (Map<?, ?>) lunadust.content.ContentJson.read(java.nio.file.Files.readString(root.resolve("game/assets/maps/"+map+".json")));
        wellSeed = seed;
        tier = difficulty;
        scenario = boss;
        procedural = false;
        live = embark();
    }

    public static void main(String[] args) throws Exception {
        if (args.length > 2 && args[1].equals("outbreak")) outbreakStudy(Path.of(args[0]), Integer.parseInt(args[2]));
        else verifyWell(Path.of(args[0]));
    }

    private static final Map<String, String> MAPS = new java.util.LinkedHashMap<>();
    static {
        MAPS.put(OssuaryDungeon.BOSS, "ossuary_well");
        MAPS.put(MoonwatchDungeon.BOSS, "moonwatch_temple");
        MAPS.put(RiptideDungeon.BOSS, "riptide_caverns");
        MAPS.put(TidewardenDungeon.BOSS, "tidewarden_grotto");
    }
    // Crew levels 3, 5, 8 and 10, as in the solo study. Level L costs L(L-1) experience.
    private static final Map<String, Integer> CREW = Map.of("easy", 6, "medium", 20, "hard", 56, "hell", 90);
    private boolean study;

    private record Trip(int cleared, int wiped, int deaths, int patrols) {}

    private List<Long> alive() {
        return java.util.stream.LongStream.rangeClosed(1, partySize).filter(id -> live.completion(id) == null).boxed().toList();
    }

    private void finishFight(HostedCoopExpedition.Encounter fight) {
        for (int turn = 0; fight.window() != null; turn++) {
            check(turn < 900, "Unfinished co-op fight");
            fight = step(fight, false);
        }
    }

    /** The crew stands in one room and takes its encounter together. */
    private void clearTogether(List<Long> crew, boolean outbreak) {
        if (crew.isEmpty() || !"encounter".equals(rooms(crew.getFirst()).get("feature"))) return;
        long lead = crew.getFirst();
        boolean boss = scenario.equals(rooms(lead).get("foe_type_id"));
        var opened = go(lead, boss ? Map.of("type", "boss_ready")
                : Map.of("type", "approach", "member_id", member(lead), "initiative", "party"), outbreak).opened();
        for (int round = 0; opened == null; round++) {
            check(round < 6, "No agreed formation");
            for (long owner : crew) {
                if (opened != null) break;
                try {
                    opened = go(owner, Map.of("type", "formation_ready"), outbreak).opened();
                } catch (HostedCoopExpedition.Refused refused) {
                    // Three owners share four places. One of them has to field a second hero.
                    if (!"formation_incomplete".equals(refused.getMessage())) throw refused;
                    long extra = crew.get(round % crew.size());
                    go(owner, Map.of("type", "formation_extra", "account", Long.toString(extra)), outbreak);
                }
            }
        }
        finishFight(opened);
    }

    private void refuel(long owner, boolean outbreak) {
        if (((Number) view(owner).get("light")).intValue() < 50 && ((List<?>) rooms(owner).get("actions")).contains("use_oil"))
            go(owner, Map.of("type", "use_oil"), outbreak);
    }

    private HostedCoopExpedition.Movement go(long owner, Map<String, Object> command, boolean outbreak) {
        var at = now;
        var result = live.explore(owner, command, at, outbreak);
        commands.add(run -> run.explore(owner, command, at, outbreak));
        return result;
    }

    /** The region changes before the next decision of a fight. */
    private void region(boolean outbreak) {
        live.outbreak(outbreak);
        commands.add(run -> run.outbreak(outbreak));
    }

    private Trip travel(boolean outbreak) {
        live.enableDeployment();
        live.enableRaids();
        var targets = new java.util.ArrayDeque<>(live.simulationTargets());
        int patrols = 0;
        for (int step = 0; !alive().isEmpty(); step++) {
            check(step < 200, "Lost in " + scenario);
            live.outbreak(outbreak);
            clearTogether(alive(), outbreak);
            var crew = new ArrayList<>(alive());
            if (crew.isEmpty()) break;
            for (long owner : crew) refuel(owner, outbreak);
            java.util.Collections.rotate(crew, step);
            String room = (String) view(crew.getFirst()).get("room_id");
            if (room.equals(targets.getFirst())) {
                targets.removeFirst();
                if (targets.isEmpty()) {
                    for (long owner : crew) go(owner, Map.of("type", "extract"), outbreak);
                    break;
                }
            }
            String exit = live.simulationStep(crew.getFirst(), targets.getFirst());
            for (long owner : crew) {
                if (live.completion(owner) != null || !room.equals(view(owner).get("room_id"))) continue;
                Object shift = rooms(owner).get("ossuary_shift");
                var opened = go(owner, shift == null ? Map.of("type", "move", "exit_id", exit)
                        : Map.of("type", "move", "exit_id", exit, "ossuary_shift", shift), outbreak).opened();
                if (opened == null) continue;
                check(outbreak && !tier.equals("easy") && owner == crew.getFirst(), "Only the first one in can meet a patrol");
                patrols++;
                finishFight(opened);
            }
            // A patrol can drive its finder back. The rest wait for them, and the known room is quiet next time.
            for (long owner : crew) if (live.completion(owner) == null && room.equals(view(owner).get("room_id"))) {
                Object shift = rooms(owner).get("ossuary_shift");
                go(owner, shift == null ? Map.of("type", "move", "exit_id", exit)
                        : Map.of("type", "move", "exit_id", exit, "ossuary_shift", shift), outbreak);
            }
        }
        int cleared = 0, wiped = 0, deaths = 0;
        for (long owner = 1; owner <= partySize; owner++) {
            var receipt = live.completion(owner).receipt();
            if ("full_extraction".equals(receipt.get("ending"))) cleared++;
            if ("party_wipe".equals(receipt.get("ending"))) wiped++;
            deaths += ((List<?>) receipt.get("deaths")).size();
        }
        check(cleared == 0 || live.bossAt() != null, "Cleared without the boss");
        return new Trip(cleared, wiped, deaths, patrols);
    }

    private static CoopOssuaryTest crew(Path root, int seed, String tier, int size, String boss) throws Exception {
        return new CoopOssuaryTest(root, seed, tier, size, boss, MAPS.get(boss), true);
    }

    /** #519: the region changes while one player fights, one mines and one walks. */
    private void regionTurns() throws Exception {
        live.enableDeployment();
        walk(1, "east", "east");
        clearAlone(1);
        for (int owner = 1; owner <= 3; owner++) {
            if (owner > 1) walk(owner, "east", "east");
            walk(owner, "east", "east");
        }
        walk(1, "west", "east", "east");
        walk(2, "west");
        var fight = step(engage(1), false);
        var strike = dustCommand(2);
        for (int hit = 1; hit < 4; hit++) explore(2, strike);
        var order = view(1).get("turn_order");
        var calm = live.foeSpeeds(fight.id());
        var veins = rooms(2).get("dust_veins");
        var minerLight = view(2).get("light");

        go(3, Map.of("type", "move", "exit_id", "west"), true);
        check(fight.equals(live.encounter(fight.id())) && order.equals(view(1).get("turn_order")) && calm.equals(live.foeSpeeds(fight.id())),
                "The region changed a turn already shown");
        check(veins.equals(rooms(2).get("dust_veins")) && minerLight.equals(view(2).get("light")), "The region changed a vein");
        reconnect();
        fight = step(fight, false);
        var faster = calm.stream().map(speed -> speed + ExpeditionSessions.OUTBREAK_SPEED).toList();
        check(faster.equals(live.foeSpeeds(fight.id())), calm + " " + live.foeSpeeds(fight.id()));
        reconnect();
        // Ends and returns within one fight: the foes keep the one bonus, and the miner keeps the strikes.
        for (boolean outbreak : List.of(false, true, false)) {
            region(outbreak);
            fight = step(fight, false);
            check(fight.window() != null && faster.containsAll(live.foeSpeeds(fight.id())), "The bonus was counted twice: " + live.foeSpeeds(fight.id()));
            reconnect();
        }
        var ambush = explore(2, strike).opened();
        check(ambush != null, "Seed 2701 ambushes on strike four");
        while (ambush.window() != null) ambush = step(ambush, false);
        for (int hit = 5; hit <= DustVeins.STRIKES; hit++) explore(2, strike);
        reject(2, strike, "invalid_command");
        check(rooms(2).get("dust_carried").equals(DustVeins.YIELD), rooms(2).get("dust_carried"));
        while (fight.window() != null) fight = step(fight, false);
        check(!"encounter".equals(rooms(1).get("feature")), "The fight was lost");
        reconnect();
        System.out.println("REGION PASS change during a fight, a vein and a walk, one speed bonus, 2 Dust, reconnect");
    }

    /** #513, #519: two players part while outbreaks start and end. Each always has a way on and leaves alone. */
    private static void checkSplit(Path root) throws Exception {
        var budgets = Map.of("easy", 10, "medium", 30, "hard", 60, "hell", 110);
        for (String boss : MAPS.keySet()) for (String tier : ExpeditionContent.TIERS) {
            int left = 0, shifts = 0;
            for (int seed = 1; seed <= 4; seed++) {
                var run = crew(root, seed, tier, 2, boss);
                shifts += run.part(budgets.get(tier));
                for (long owner = 1; owner <= 2; owner++)
                    if ("full_extraction".equals(run.live.completion(owner).receipt().get("ending"))) left++;
            }
            check(left > 0, "Nobody got out of " + boss + " " + tier);
            check((shifts > 0) == tier.equals("hell"), boss + " " + tier + " changed its doors " + shifts + " times");
            System.out.println("SPLIT PASS " + boss + " " + tier + " extracted=" + left + "/8 door changes=" + shifts);
        }
    }

    /** Player 1 heads for the boss, player 2 looks around first. Returns how often a known room had other doors. */
    private int part(int budget) throws Exception {
        live.enableDeployment();
        live.enableRaids();
        String objective = live.simulationTargets().getFirst(), exit = live.simulationTargets().getLast();
        var doors = new java.util.HashMap<Object, Object>();
        int shifts = 0;
        var homeward = new java.util.HashSet<Long>();
        for (int step = 0; !alive().isEmpty(); step++) {
            check(step < 200, "Lost in " + scenario);
            boolean outbreak = step / 3 % 2 == 1;
            for (long owner : alive()) {
                if (live.completion(owner) != null) continue;
                Object room = view(owner).get("room_id");
                doors.put(room, view(owner).get("exits"));
                now = now.plusMillis(DungeonRotation.SHIFT_MS / 3); // In Hell the doors turn while they walk.
                check(rooms(owner).get("dust_budget").equals(budget), "The region changed the Dust budget");
                var exits = (List<?>) view(owner).get("exits");
                check(!exits.isEmpty() || ((List<?>) rooms(owner).get("actions")).contains("extract"), "No way out of " + room);
                var known = doors.put(room, exits);
                if (known != null && !known.equals(exits)) shifts++;
                var here = alive().stream().filter(other -> room.equals(view(other).get("room_id"))).toList();
                boolean boss = "encounter".equals(rooms(owner).get("feature")) && scenario.equals(rooms(owner).get("foe_type_id"));
                if (boss && !here.equals(alive())) continue; // It waits for everyone.
                clearTogether(here, outbreak);
                if (live.completion(owner) != null || !room.equals(view(owner).get("room_id"))) continue;
                refuel(owner, outbreak);
                if (room.equals(objective)) homeward.add(owner);
                if (homeward.contains(owner) && room.equals(exit)) {
                    go(owner, Map.of("type", "extract"), outbreak);
                    continue;
                }
                String way = owner == 2 && step < 10 && !boss ? live.simulationStep(owner, null) : null;
                if (way == null) way = live.simulationStep(owner, homeward.contains(owner) ? exit : objective);
                check(way != null, "No way on from " + room);
                if (!exits.contains(way)) way = (String) exits.getFirst(); // The simulator plans with the doors of the departure.
                Object shift = rooms(owner).get("ossuary_shift");
                var opened = go(owner, shift == null ? Map.of("type", "move", "exit_id", way)
                        : Map.of("type", "move", "exit_id", way, "ossuary_shift", shift), outbreak).opened();
                if (opened != null) finishFight(opened);
            }
        }
        var copy = embark();
        copy.enableDeployment();
        copy.enableRaids();
        commands.forEach(command -> command.accept(copy));
        for (long owner = 1; owner <= 2; owner++) check(live.completion(owner).equals(copy.completion(owner)), "Replay differs");
        return shifts;
    }

    static void checkOutbreak(Path root) throws Exception {
        new CoopOssuaryTest(root, 2701, "hard", true, 3).regionTurns();
        checkSplit(root);
        for (String boss : MAPS.keySet()) {
            int patrols = 0;
            for (int seed = 1; seed <= 6; seed++) {
                var first = crew(root, seed, "medium", 2, boss).travel(true);
                check(first.equals(crew(root, seed, "medium", 2, boss).travel(true)), "Co-op outbreak run is not deterministic");
                patrols += first.patrols();
            }
            check(patrols > 0, "No co-op patrol in " + boss);
            System.out.println("COOP OUTBREAK PASS " + boss + " patrols=" + patrols);
        }
    }

    private static void outbreakStudy(Path root, int runs) throws Exception {
        for (String boss : MAPS.keySet()) for (int size : List.of(2, 4)) for (String tier : ExpeditionContent.TIERS)
            for (boolean outbreak : List.of(false, true)) {
                var trips = java.util.stream.IntStream.rangeClosed(1, runs).parallel().mapToObj(seed -> {
                    try {
                        return crew(root, seed, tier, size, boss).travel(outbreak);
                    } catch (Exception | AssertionError failed) {
                        throw new IllegalStateException(boss + " seed " + seed + " " + tier + " size " + size, failed);
                    }
                }).toList();
                double all = trips.size() / 100.0;
                System.out.printf(java.util.Locale.ROOT,
                        "COOP %s players=%d %s %s runs=%d cleared=%.1f%% wiped=%.1f%% with_death=%.1f%% hero_deaths=%.1f%% patrols/run=%.2f%n",
                        boss, size, tier, outbreak ? "on " : "off", trips.size(),
                        trips.stream().mapToInt(Trip::cleared).sum() / all / size, trips.stream().mapToInt(Trip::wiped).sum() / all / size,
                        trips.stream().filter(t -> t.deaths() > 0).count() / all,
                        trips.stream().mapToInt(Trip::deaths).sum() / all / size / 4,
                        trips.stream().mapToInt(Trip::patrols).average().orElse(0));
            }
    }

    private CoopOssuaryTest(Path root, int seed, String difficulty, int size, String boss, String map, boolean study) throws Exception {
        this.study = study;
        full = true;
        partySize = size;
        content = HostedAuthority.Content.load(root);
        plans = (Map<?, ?>) lunadust.content.ContentJson.read(java.nio.file.Files.readString(root.resolve("game/assets/maps/"+map+".json")));
        wellSeed = seed;
        tier = difficulty;
        scenario = boss;
        procedural = false;
        live = embark();
    }

    private static void verifyWell(Path root) throws Exception {
        for (boolean ambush : List.of(false, true)) {
            int seed = 1;
            int salt = 0x44555354 ^ (DustVeins.PREFIX + "1").hashCode();
            while ((new lunadust.rules.CommandRandom(seed ^ salt, 1).below(100) < 25) != ambush) seed++;
            new CoopOssuaryTest(root, seed, "easy").well(ambush);
        }
        for (var tier : List.of("easy", "medium", "hard", "hell"))
            new CoopOssuaryTest(root, 1, tier, true, 8).regroup();
        for (int count = 2; count <= 8; count++) {
            int cut = new int[]{0,1,2,3,4,3,3,4,4}[count];
            for (boolean reverse : List.of(false, true)) {
                new CoopOssuaryTest(root, 1, "easy", true, count).form(1, cut, reverse);
                if (count > cut) new CoopOssuaryTest(root, 1, "easy", true, count).form(cut + 1, count, reverse);
            }
        }
        verifyRaids(root);
        new CoopOssuaryTest(root, 2701, "hard", true, 8).eightBattles();
        new CoopOssuaryTest(root, 1, "easy", true, 8).mixedCrew();
        new CoopOssuaryTest(root, 1, "hell", true, 8).hellSignals();
        new CoopOssuaryTest(root, 1, "easy", true, 4).reinforce();
        new CoopOssuaryTest(root, 1, "easy", true).earlyVictory();
        new CoopOssuaryTest(root, 1, "easy", true).shortHanded();
        new CoopOssuaryTest(root, 1, "easy", true).parallel();
        new CoopOssuaryTest(root, 1, "easy", true).rotate();
        new CoopOssuaryTest(root, 1, "easy", true).casualty();
        new CoopOssuaryTest(root, 1, "easy", true).woundedReserve();
        new CoopOssuaryTest(root, 1, "easy").parallel();
        new CoopOssuaryTest(root, 1, "easy").support();
        new CoopOssuaryTest(root, 1, "easy").votes();
        new CoopOssuaryTest(root, 1, "easy").withdrawals();
        for (int phase = 0; phase < 2; phase++) {
            new CoopOssuaryTest(root, 1, "hell").splitHell(phase);
        }
    }

    private Map<?,?> lamps(long owner) { return (Map<?,?>) rooms(owner).get("well"); }

    private Map<String, Object> door(long owner, String exit) {
        return Map.of("type", "move", "exit_id", exit, "ossuary_shift", rooms(owner).get("ossuary_shift"));
    }

    private String onlyExit(long owner) {
        var exits = (List<?>) view(owner).get("exits");
        check(exits.size() == 1, exits);
        return (String) exits.getFirst();
    }

    private void splitHell(int phase) throws Exception {
        now = now.plusMillis(phase * DungeonRotation.SHIFT_MS);
        explore(1, door(1, onlyExit(1)));
        check("gen_0_junction".equals(view(1).get("room_id")), view(1).get("room_id"));
        check("a1".equals(view(2).get("room_id")), "pulled into junction");
        for (long owner : List.of(1L, 2L)) {
            check("none".equals(rooms(owner).get("chart_mode")) && !lamps(owner).containsKey("peer_room"),
                    "Hell revealed partner room or chart");
        }
        var floor = (Map<?, ?>) rooms(1).get("room_plan");
        var first = onlyExit(1);
        var expired = door(1, first);
        now = now.plusMillis(DungeonRotation.SHIFT_MS);
        check(!first.equals(onlyExit(1)), "junction did not shift");
        reject(1, expired, "ossuary_passage_shifted");
        reject(1, door(1, first), "invalid_command");
        explore(2, door(2, onlyExit(2)));
        check(floor.get("rows").equals(((Map<?, ?>) rooms(2).get("room_plan")).get("rows")),
                "late arrival changed occupied room");
        check(rooms(1).get("room_plan").equals(rooms(2).get("room_plan")), "different junction");
        explore(1, door(1, onlyExit(1)));
        now = now.plusMillis(DungeonRotation.SHIFT_MS);
        explore(2, door(2, onlyExit(2)));
        check(!view(1).get("room_id").equals(view(2).get("room_id")), "branches did not split");
        explore(2, door(2, onlyExit(2)));
        now = now.plusMillis(DungeonRotation.SHIFT_MS);
        explore(1, door(1, onlyExit(1)));
        check("a2".equals(view(1).get("room_id")) && lamps(2).get("together").equals(true), "failed reunion");
        check(rooms(1).get("room_plan").equals(rooms(2).get("room_plan")), "reunion changed floor");
        var replay = embark();
        commands.forEach(c -> c.accept(replay));
        for (long owner : List.of(1L, 2L)) check(live.view(owner, now).equals(replay.view(owner, now)), "Hell replay");
        System.out.println("WELL HELL PASS split, shift, reunion and replay phase=" + phase);
    }

    private void walk(long owner, String... exits) {
        for (String exit : exits) explore(owner, Map.of("type", "move", "exit_id", exit));
    }

    private HostedCoopExpedition.Encounter engage(long owner) {
        return explore(owner, Map.of("type", "approach", "member_id", member(owner), "initiative", "party")).opened();
    }

    private void replayBoth() throws Exception {
        var copy = embark();
        commands.forEach(command -> command.accept(copy));
        for (long owner : List.of(1L, 2L)) check(live.view(owner, now).equals(copy.view(owner, now)), "mismatched rejoin");
    }

    private HostedCoopExpedition.Encounter step(HostedCoopExpedition.Encounter fight, boolean timeout) {
        var turn = fight.window();
        var applied = timeout ? live.expire(fight.id(), turn.decision(), turn::deadline)
                : live.decide(turn.owner(), fight.id(), turn.decision(), attack(view(turn.owner())), () -> now);
        check("applied".equals(applied.outcome()), applied.outcome());
        stilled |= applied.events().stream().anyMatch(event -> "stilled".equals(event.get("source")));
        if (timeout) {
            check("timeout".equals(applied.source()) && !applied.action().containsKey("item_id"), "invalid fallback");
            now = turn.deadline();
        }
        var next = applied.encounter().window();
        commands.add(c -> c.replay(fight.id(), turn.decision(), applied.source(), applied.action(),
                applied.decidedAt(), next == null ? null : next.deadline()));
        return applied.encounter();
    }

    private void reconnect() throws Exception {
        var copy = embark();
        copy.enableDeployment();
        commands.forEach(command -> command.accept(copy));
        for (long owner = 1; owner <= partySize; owner++)
            check(live.view(owner, now).equals(copy.view(owner, now)), "lost deployment on reconnect " + owner);
    }

    private HostedCoopExpedition.Encounter ready(long owner) {
        return explore(owner, Map.of("type", "formation_ready")).opened();
    }

    private void form(int from, int to, boolean reverse) throws Exception {
        live.enableDeployment();
        for (int owner = from; owner <= to; owner++) walk(reverse ? to + from - owner : owner, "east");
        long lead = reverse ? to : from;
        int count = to - from + 1;
        check(engage(lead) == null, "battle before consent");
        if (count == 3) {
            reject(lead, Map.of("type", "formation_ready"), "formation_incomplete");
            explore(lead, Map.of("type", "formation_extra", "account", String.valueOf(from)));
            ready(to);
            explore(from, Map.of("type", "formation_extra", "account", String.valueOf(from+1)));
        }
        var preview = (Map<?,?>) lamps(lead).get("formation");
        for (var raw : (List<?>) preview.get("members")) {
            var row = (Map<?,?>) raw;
            check(Boolean.FALSE.equals(row.get("ready")), row);
            check(((List<?>)row.get("reserve")).size() + ((List<?>)row.get("picked")).size() == 4, row);
        }
        reject(lead, Map.of("type", "formation_pick", "first", "other:knight_1", "second", "none"), "invalid_formation");
        for (int owner = from; owner < to; owner++) check(ready(owner) == null, "early");
        reconnect();
        var fight = ready(to);
        check(fight.frozenActors().size() == 4, fight);
        if (count == 3) check(fight.frozenActors().getLast().startsWith((from + 1) + ":"), fight);
        for (int i = from; i <= to; i++) {
            String prefix = i + ":";
            long slots = count == 2 || count == 3 && i == from + 1 ? 2 : 1;
            check(fight.frozenActors().stream().filter(id -> id.startsWith(prefix)).count() == slots, fight);
        }
        reconnect();
        for(int i=0; i<60 && fight.window()!=null; i++) fight = step(fight, false);
        check(fight.window()==null, fight);
        reconnect();
    }

    private void earlyVictory() throws Exception {
        live.enableDeployment();
        walk(1,"east");
        var fight = engage(1);
        walk(2,"east");
        var helper = rooms(2).get("party");
        // Find the finishing action on an independent replay, then queue help just before it.
        var probe = embark();
        probe.enableDeployment();
        commands.forEach(command -> command.accept(probe));
        for (int i=0; i<80; i++) {
            var turn = fight.window();
            var result = probe.decide(1, fight.id(), turn.decision(), attack(view(1)), () -> now);
            if (result.encounter().window() == null) {
                explore(2, Map.of("type", "support"));
                ready(1);
                ready(2);
                reconnect();
                fight = step(fight, false);
                check(fight.window() == null && fight.frozenActors().stream().allMatch(id -> id.startsWith("1:")), fight);
                check(helper.equals(rooms(2).get("party")) && !lamps(2).containsKey("formation"), "late support changed helper");
                reconnect();
                return;
            }
            fight = step(fight, false);
        }
        throw new AssertionError("missing finishing action");
    }

    private void shortHanded() throws Exception {
        live.enableDeployment();
        walk(1,"east");
        var fight = engage(1);
        for (int i=0; i<160 && controlled().size()>1; i++) fight = act(fight, Map.of("type","pass_turn"));
        check(controlled().size()==1, fight);
        walk(2,"east");
        explore(2, Map.of("type", "support"));
        reject(2, Map.of("type", "formation_ready"), "formation_incomplete");
        reject(1, Map.of("type", "formation_pick", "first", FOUR.get(0), "second", FOUR.get(1)), "invalid_formation");
        reconnect();
        explore(1, Map.of("type", "formation_cancel"));
        check(live.encounter(fight.id()).equals(fight), "invalid request consumed turn");
        reconnect();
    }

    private void reinforce() throws Exception {
        live.enableDeployment();
        walk(1, "east");
        walk(2, "east");
        engage(1);
        explore(2, Map.of("type", "formation_leave"));
        var fight = ready(1);
        check(fight.frozenActors().size() == 4, fight);
        for (int nth = 2; nth <= 4; nth++) {
            if (nth > 2) walk(nth, "east");
            explore(nth, Map.of("type", "support"));
            if (nth == 3) explore(2, Map.of("type", "formation_extra", "account", "2"));
            for (long i=1; i<=nth; i++) ready(i);
            if (nth == 2) {
                explore(nth, Map.of("type", "cancel_support"));
                fight = step(fight,true);
                check(fight.frozenActors().stream().allMatch(id -> id.startsWith("1:")), fight);
                explore(nth, Map.of("type", "support"));
                ready(1);
                ready(2);
            }
            reconnect();
            String newcomer = nth + ":";
            for (int j=0; j<5 && fight.frozenActors().stream().noneMatch(id -> id.startsWith(newcomer));j++)
                fight = act(fight, Map.of("type", "pass_turn"));
            check(fight.frozenActors().size()==4 && fight.frozenActors().stream().anyMatch(id -> id.startsWith(newcomer)), fight);
            if (nth == 3) check(fight.frozenActors().getLast().startsWith("2:"), fight);
            reconnect();
        }
        resolveBattle(fight, "a2");
        reconnect();
        System.out.println("LIVING PASS 1-8 players, reverse arrival, consent, repeated support and reconnect");
    }

    private void regroup() throws Exception {
        reject(8, Map.of("type", "change_group", "group", "1"), "group_full");
        reject(1, Map.of("type", "change_group", "group", "9"), "invalid_group");
        explore(8, Map.of("type", "toggle_lamp"));
        var initial = new java.util.HashMap<Object, Object>(rooms(8));
        initial.remove("well");
        explore(8, Map.of("type", "change_group", "group", "3"));
        var switched = new java.util.HashMap<Object, Object>(rooms(8));
        switched.remove("well");
        check(initial.equals(switched) && Boolean.FALSE.equals(lamps(8).get("lit")), "switch changed pack, roster, lamp or chart");
        explore(7, Map.of("type", "change_group", "group", "3"));
        explore(1, tier.equals("hell") ? door(1,onlyExit(1)) : Map.of("type","move","exit_id",onlyExit(1)));
        var rows = (List<?>) lamps(8).get("crew");
        check(rows.size() == 8, "missing company");
        check(((Map<?,?>)rows.getFirst()).containsKey("room") == tier.equals("easy"), "fog leaked");
        check(((Map<?,?>)rows.getLast()).get("group").equals(3), "missing group");
        if (tier.equals("hell")) {
            for (var raw : rows) {
                var row = (Map<?,?>)raw;
                if (Boolean.FALSE.equals(row.get("self"))) check(!row.containsKey("room") && !row.containsKey("alive"), row);
            }
        }
        var replay = embark();
        commands.forEach(c -> c.accept(replay));
        for (long account=1; account<=8; account++)
            check(live.view(account,now).equals(replay.view(account,now)), "crew replay mismatch");
        System.out.println("CREW PASS 8 accounts, 32 heroes, regroup, fog, lamp, pack and replay " + tier);
    }

    private Map<String,Object> dustCommand(long owner) {
        var vein = (Map<?,?>)((List<?>)rooms(owner).get("dust_veins")).getFirst();
        return Map.of("type","mine", "deposit_id",vein.get("id"), "x",vein.get("x"), "y",vein.get("y"));
    }

    private void clearAlone(long owner) {
        var fight = engage(owner);
        for (int turn=0; fight.window()!=null && turn<80; turn++) fight=step(fight,false);
        check(fight.window()==null && !"encounter".equals(rooms(owner).get("feature")), "uncleared gate");
    }

    static void verifyRaids(Path root) throws Exception {
        verifyLootVotes();
        new CoopOssuaryTest(root,1,"easy",true,8).raidBattle(true);
        for (int count : List.of(8,5,6,7,4,3,2)) new CoopOssuaryTest(root,1,"easy",true,count).raidBattle();
        new CoopOssuaryTest(root,1,"easy",true,8,MoonwatchDungeon.BOSS,"moonwatch_temple").raidBattle();
        new CoopOssuaryTest(root,1,"easy",true,8,RiptideDungeon.BOSS,"riptide_caverns").raidBattle();
        // Seed 1 stills the Tidewarden, seed 3 kills it. The reward is the same and the receipts tell them apart.
        for (int seed : List.of(1,3)) {
            var finale = new CoopOssuaryTest(root,seed,"easy",true,8,TidewardenDungeon.BOSS,"tidewarden_grotto");
            finale.raidBattle();
            check(finale.stilled == (seed==1), "seed "+seed+" ended the other way");
        }
    }

    private static final Map<String,Object> DROP = Map.of("seed", 41L, "template", "canto1:forge_v09",
            "role","knight","name_en","Bronze short spear","name_vi","Giáo ngắn Đồng Thiếc",
            "wear",new ForgeWear("V09",36,36,4,4,4,"S03").snapshot());

    private static void verifyLootVotes() {
        var entrants = Map.of(1L,true,2L,true,3L,false);
        var expired = new CoopBossLoot(DROP,entrants,DEPARTURE);
        expired.vote(1,"greed",DEPARTURE);
        try {
            expired.vote(3,"need",DEPARTURE);
            throw new AssertionError("need without a surviving compatible hero");
        } catch (HostedCoopExpedition.Refused invalid) {
            check(invalid.getMessage().equals("loot_ineligible"),invalid);
        }
        check(expired.open(DEPARTURE.plusSeconds(59)), "early timeout");
        var deadline = DEPARTURE.plusSeconds(60);
        check(expired.view(3,deadline).get("winner").equals("1"),"lost vote on disconnect");
        try {
            expired.vote(2,"need",deadline);
            throw new AssertionError("late vote");
        } catch (HostedCoopExpedition.Refused invalid) {
            check(invalid.getMessage().equals("loot_closed"),invalid);
        }
        var declined = new CoopBossLoot(DROP,entrants,DEPARTURE);
        declined.vote(1,"pass",DEPARTURE);
        declined.vote(2,"need",DEPARTURE);
        declined.leave(2,DEPARTURE);
        declined.vote(3,"pass",DEPARTURE);
        check(declined.view(1,DEPARTURE).get("winner").equals("0"),"pass granted gear");
        long seed = 0;
        while (true) {
            var random = new java.util.Random(seed);
            if (random.nextInt(100)==random.nextInt(100)) break;
            seed++;
        }
        var prize = new java.util.HashMap<>(DROP);
        prize.put("seed",seed);
        var a = new CoopBossLoot(prize,entrants,DEPARTURE);
        var b = new CoopBossLoot(prize,entrants,DEPARTURE);
        for(long account:List.of(1L,2L,3L)) {
            a.vote(account,account==3 ? "greed":"need",DEPARTURE);
            b.vote(4-account,account==1 ? "greed":"need",DEPARTURE);
        }
        var result = a.view(1,deadline);
        check(result.equals(b.view(1,deadline)) && List.of("1","2").contains(result.get("winner")),"tie replay");
        check(entrants.keySet().stream().filter(id->(boolean)a.view(id,deadline).get("won")).count()==1,"two owners");
        System.out.println("LOOT PASS tie, priority, withdrawal, eligibility, decline, timeout and reconnect");
    }

    private Map<String,String> cantoRoles() {
        var roles = new java.util.TreeMap<String,String>();
        for (int i=1;i<=partySize;i++) roles.put(Integer.toString(i), i==partySize && i>2?"support":"story");
        return roles;
    }

    private void resumeRaid() throws Exception {
        var copy = embark();
        copy.enableDeployment();
        copy.enableRaids();
        copy.enableRaidRewards(DROP);
        copy.enableCanto(cantoRoles());
        commands.forEach(cmd -> cmd.accept(copy));
        for (int i=1;i<=partySize;i++) {
            check(live.view(i,now).equals(copy.view(i,now)), "raid replay "+i);
            check(live.journeys(i).equals(copy.journeys(i)), "changed legacy on replay "+i);
            if (live.completion(i) != null)
                check(live.completion(i).equals(copy.completion(i)), "changed personal loot or progression "+i);
        }
    }

    private void raidBattle() throws Exception { raidBattle(false); }

    private void raidBattle(boolean disconnected) throws Exception {
        live.enableDeployment();
        live.enableRaids();
        live.enableRaidRewards(DROP);
        live.enableCanto(cantoRoles());
        var route=new ArrayList<String>();
        while (!"b1".equals(view(1).get("room_id"))) {
            var room = view(1).get("room_id");
            String exit = scenario.equals(OssuaryDungeon.BOSS) && "h1".equals(room)
                    || scenario.equals(TidewardenDungeon.BOSS) && "h0".equals(room) ? "south" : "east";
            route.add(exit);
            walk(1,exit);
            if (!"b1".equals(view(1).get("room_id")) && "encounter".equals(rooms(1).get("feature"))) clearAlone(1);
            check(route.size()<30,room);
        }
        reject(1,Map.of("type","boss_ready"),"boss_confirmation_required");
        for (int owner=2;owner<=partySize;owner++) walk(owner,route.toArray(String[]::new));
        explore(1,Map.of("type","boss_ready"));
        int cut=CoopDeployment.firstGroupSize(partySize);
        if(cut==3) explore(1,Map.of("type","formation_extra","account","1"));
        if(partySize-cut==3) explore(cut+1,Map.of("type","formation_extra","account",String.valueOf(cut+1)));
        for(int i=1;i<partySize;i++) check(ready(i)==null,"unconfirmed raid");
        resumeRaid();
        var first=ready(partySize);
        var second=live.linkedEncounter(first.id());
        check(first.frozenActors().size()==4 && (second!=null)==(partySize>4),"front count");
        if(second!=null) check(second.frozenActors().size()==4 && second.id()!=first.id(),"B line");
        resumeRaid();
        if (disconnected) {
            // B loses all controllers. The timer advances their turns without waiting for a vote.
            var isolated = embark();
            isolated.enableDeployment();
            isolated.enableRaids();
            isolated.enableRaidRewards(DROP);
            isolated.enableCanto(cantoRoles());
            commands.forEach(cmd -> cmd.accept(isolated));
            var start = now;
            var untouched = isolated.view(1,start);
            for (int i=0;i<180 && second.window()!=null;i++) {
                // A plays every 15 seconds while B lets the full 60-second clock expire.
                var actionAt = now.plusSeconds(15);
                if (actionAt.isBefore(second.window().deadline())) {
                    now = actionAt;
                    check(now.isBefore(first.window().deadline()), "unexpected A timeout");
                    step(first, false);
                } else step(second, true);
                first = live.encounter(first.id());
                second = live.encounter(second.id());
            }
            check(first.window()==null && second.window()==null,"disconnected B held A");
            check(now.isAfter(start.plusSeconds(60)), "B never timed out");
            check(untouched.equals(isolated.view(1,start)), "cross-raid mutation");
            resumeRaid();
            System.out.println("RAID PASS disconnected B and independent expedition");
            return;
        }
        var initial = ((List<?>)view(first.window().owner()).get("combatants")).stream().map(Map.class::cast)
                .filter(row -> row.get("id").equals("foe_"+scenario)).findFirst().orElseThrow();
        int max = ((Number)initial.get("max_hp")).intValue();
        if (scenario.equals(OssuaryDungeon.BOSS)) check(max==List.of(150,188,225,270,390,390,525,525).get(partySize-1),max);
        var openedAt = now;
        int countActions = 0;
        int phase=0;
        boolean freed=false;

        for(int action=0;action<400 && first.window()!=null;action++) {
            // Both fronts act in parallel on a five-second decision cadence.
            if (second == null || action % 2 == 0) now = now.plusSeconds(5);
            countActions++;
            region(action%3==0); // #519: an outbreak that starts or ends mid-fight changes neither boss, phase nor story.
            var fight=first;
            if(second!=null) {
                var a=(Map<?,?>)view(1).get("raid");
                var b=(Map<?,?>)view(partySize).get("raid");
                check(a.get("hp").equals(b.get("hp")) && a.get("phase").equals(b.get("phase")), "boss drift");
                if((int)a.get("phase")!=phase) {
                    phase++;
                    check((int)a.get("transitions")==phase-1,"duplicate phase");
                    resumeRaid();
                }
                if(phase==2 && scenario.equals(OssuaryDungeon.BOSS) && !freed) {
                    check(a.get("bound").toString().contains(":knight_"),a);
                    var hit=Map.<String,Object>of("type","use_skill","skill_id","raid:break","target_id",a.get("target"));
                    var w=second.window();
                    check("illegal_action".equals(live.decide(w.owner(),second.id(),w.decision(),
                            Map.of("type","use_skill","skill_id","raid:break","target_id","raid:leech_roots:1"),()->now).outcome()),"wrong root");
                    second=act(second,hit);
                    var after=(Map<?,?>)view(1).get("raid");
                    check(after.get("bound").equals("") && after.get("releases").equals(1),after);
                    check("already_resolved".equals(live.decide(w.owner(),second.id(),w.decision(),hit,()->now).outcome()),"duplicate release");
                    freed=true;
                    resumeRaid();
                    continue;
                }
                if(action%2!=0) fight=second;
            }
            var previousPeer=first;
            var next=step(fight,false);
            first=live.encounter(first.id());
            if(second!=null) {
                var old=second;
                second=live.encounter(second.id());
                if (next.window()==null) {
                    check(first.window()==null && second.window()==null,"one raid front stayed open");
                    var peer=old.id()==fight.id()?previousPeer:old;
                    check("stale".equals(live.decide(peer.window().owner(),peer.id(),peer.window().decision(),
                            Map.of("type","pass_turn"),()->now).outcome()),"second terminal event");
                }
            }
        }
        System.out.println("BALANCE "+scenario+" size="+partySize+" hp="+max+" actions="+countActions+" simulated_seconds="+java.time.Duration.between(openedAt,now).toSeconds()+" outcome="+view(1).get("type"));
        check(first.window()==null && !"encounter".equals(rooms(1).get("feature")),"raid not won "+scenario);
        check(lamps(1).containsKey("loot"),"no victory ballot "+scenario+" "+partySize);
        if(second!=null) check(phase==3 && (!scenario.equals(OssuaryDungeon.BOSS)||freed),"missed phase");
        resumeRaid();
        int winner = 0;
        for (int i=1;i<=partySize;i++) {
            if (Boolean.TRUE.equals(((Map<?,?>)lamps(i).get("loot")).get("can_need"))) {
                winner=i;
                break;
            }
            reject(i,Map.of("type","loot_vote","choice","need"),"loot_ineligible");
        }
        check(winner>0,"no knight alive");
        explore(winner,Map.of("type","loot_vote","choice","need"));
        reject(winner,Map.of("type","loot_vote","choice","greed"),"loot_closed");
        resumeRaid();
        for (int i=1;i<=partySize;i++) if (i!=winner)
            explore(i,Map.of("type","loot_vote","choice",i==winner%partySize+1 ? "greed" : "pass"));
        for (int i=1;i<=partySize;i++) {
            var loot=(Map<?,?>)lamps(i).get("loot");
            check(String.valueOf(winner).equals(loot.get("winner")) && loot.get("won").equals(i==winner),loot);
        }
        resumeRaid();
        if (partySize==2) {
            var retreat=embark();
            retreat.enableDeployment();
            retreat.enableRaids();
            retreat.enableRaidRewards(DROP);
            retreat.enableCanto(cantoRoles());
            commands.forEach(cmd -> cmd.accept(retreat));
            retreat.explore(2,Map.of("type","desperate_retreat"),now);
            var failed=retreat.completion(2).receipt();
            var entry=(Map<?,?>)failed.get("canto");
            check(Boolean.TRUE.equals(entry.get("boss_defeated")) && Boolean.FALSE.equals(entry.get("objective_done"))
                    && Boolean.FALSE.equals(entry.get("advanced")) && ((Number)failed.get("gold_awarded")).intValue()==0,failed);
            System.out.println("CANTO PASS recorded boss without objective, no advance or gold");
        }
        int deaths=0;
        for(int i=1;i<=partySize;i++){
            walk(i,"east");
            if (((List<?>)rooms(i).get("actions")).contains("interact"))
                explore(i,Map.of("type","interact","member_id",member(i)));
            walk(i,"east","east");
            if (scenario.equals(OssuaryDungeon.BOSS) || scenario.equals(TidewardenDungeon.BOSS)) walk(i,"east");
            explore(i,Map.of("type","extract"));
            var receipt=live.completion(i).receipt();
            check("full_extraction".equals(receipt.get("ending")),"raid extraction "+i);
            var entry=(Map<?,?>)receipt.get("canto");
            boolean story="story".equals(cantoRoles().get(Integer.toString(i)));
            check(entry.get("advanced").equals(story) && entry.get("first_gold").equals(story?50:0),entry);
            check(entry.get("stilled").equals(stilled) && live.journeys(i).stream().allMatch(
                    trip -> trip.stilled() == (stilled && !trip.boss().isEmpty())),entry);
            check(receipt.containsKey("boss_loot")==(i==winner),"duplicate prize "+i);
            check(((Number)receipt.get("dust_awarded")).intValue()==0,"boss paid Dust");
            check(((Number)receipt.get("gold_awarded")).intValue()>0,"missing gold");
            deaths+=((List<?>)receipt.get("deaths")).size();
            check(((List<?>)receipt.get("survivors")).size()+((List<?>)receipt.get("deaths")).size()==4,"lost hero");
        }
        resumeRaid();
        if (partySize==2) compareBonds();
        System.out.println("RAID PASS "+scenario+" crew="+partySize+" deaths="+deaths+" all extracted, single prize");
    }

    private void compareBonds() throws Exception {
        var familiar = embark();
        familiar.enableDeployment();
        familiar.enableRaids();
        familiar.enableRaidRewards(DROP);
        familiar.enableCanto(cantoRoles());
        var pairs = new java.util.TreeMap<String,List<String>>();
        var ids = List.of(1,2).stream().flatMap(i->FOUR.stream().map(id->i+":"+id)).toList();
        for (String id : ids) pairs.put(id,ids.stream().filter(other->!id.equals(other)).toList());
        familiar.enableBonds(pairs);
        commands.forEach(cmd->cmd.accept(familiar));
        var rescue = new CharacterJourney.Log();
        rescue.observe(List.of(
                Map.of("type","action_resolved","actor_id","1:priestess_5","target_id","2:rogue_2","hp_delta",5),
                Map.of("type","last_breath_ended","unit_id","2:rogue_2"),
                Map.of("type","item_used","actor_id","1:knight_1","target_id","1:knight_1"),
                Map.of("type","last_breath_ended","unit_id","1:knight_1")));
        check(rescue.saved.equals(Map.of("1:priestess_5",1)),rescue.saved);
        check(rescue.recovered.equals(Map.of("2:rogue_2",1,"1:knight_1",1)),rescue.recovered);
        int relief=0, fighters=0;
        for (int owner=1; owner<=2; owner++) {
            check("full_extraction".equals(familiar.completion(owner).receipt().get("ending")), "bonded extraction");
            var random = live.journeys(owner);
            check(random.size()==4 && random.stream().allMatch(t->t.relief()==0), random);
            for (var t:familiar.journeys(owner)) {
                var base=random.stream().filter(j->j.member().equals(t.member())).findFirst().orElseThrow();
                check(t.relief()>=0 && t.relief()<=2 && t.victories()==base.victories()
                        && t.boss().equals(base.boss()) && t.foughtTogether().equals(base.foughtTogether()),t);
                if (!t.boss().isEmpty()) fighters++;
                relief+=t.relief();
            }
        }
        check(fighters>0 && relief>0,"boss fighters="+fighters+" relief="+relief+" "+live.journeys(1));
        System.out.println("LEGACY PASS both extracted, total stress relief 0 vs "+relief+", boss survivors="+fighters);
    }

    private void mixedCrew() throws Exception {
        live.enableDeployment();
        walk(1,"east");
        clearAlone(1);
        for(long owner=1;owner<=8;owner++) {
            if(owner!=1) walk(owner,"east");
            walk(owner,"east");
        }
        walk(1,"west","east","east");
        walk(2,"east","east");
        var west=engage(1);
        var east=engage(2);
        reject(7,Map.of("type","call_support"),"support_unavailable");
        explore(1,Map.of("type","call_support"));
        explore(2,Map.of("type","call_support"));
        check(((List<?>)lamps(8).get("calls")).size()==2,"missing call");
        reconnect();
        for (long owner:List.of(3L,5L)) walk(owner,"west","east","north","east");
        int used=((List<?>)rooms(3).get("pack")).size();
        explore(3,Map.of("type","interact","member_id",member(3)));
        reject(5,Map.of("type","interact","member_id",member(5)),"interaction_unavailable");
        check(((List<?>)rooms(3).get("pack")).size()==used+1,"chest was not shared exactly once");
        walk(4,"north");
        walk(6,"south");
        walk(7,"west","east","east");
        walk(8,"east","east");
        for(long owner:List.of(7L,8L)) explore(owner,Map.of("type","support"));
        for(long owner:List.of(1L,2L,7L,8L)) ready(owner);
        var strike=dustCommand(3);
        for(int hit=0;hit<8;hit++) {
            if(hit==3) walk(4,"west");
            if(hit==5) walk(6,"east");
            explore(hit%2==0?3:5,strike);
        }
        reject(3,strike,"invalid_command");
        check(rooms(3).get("dust_carried").equals(0) && rooms(5).get("dust_carried").equals(2),"duplicate final strike");
        for(long member : List.of(3L,4L,5L,6L)) check(lamps(member).get("party_dust").equals(2),"partial crew count");
        check(west.equals(live.encounter(west.id())) && east.equals(live.encounter(east.id())), "exploration consumed a turn");
        reconnect();
        for(int i=0;i<5 && !west.frozenActors().contains("7:knight_1");i++) west=act(west,Map.of("type","pass_turn"));
        check(west.frozenActors().contains("7:knight_1") && east.equals(live.encounter(east.id())),west);
        check(((List<?>)lamps(3).get("calls")).size()==1,"wrong call ended");
        reconnect();
        for(int i=0;i<5 && !east.frozenActors().contains("8:barber_surgeon_3");i++) east=act(east,Map.of("type","pass_turn"));
        check(east.frozenActors().contains("8:barber_surgeon_3"),east);
        check(((List<?>)lamps(3).get("calls")).isEmpty(),"stale call");
        reconnect();
        System.out.println("LIVING PASS 2 battles + 2 mining + 2 exploring + 2 cross-group arrivals, shared chest and Dust");
    }

    private void hellSignals() throws Exception {
        live.enableDeployment();
        for (long owner : List.of(1L,8L)) {
            explore(owner,door(owner,onlyExit(owner)));
            explore(owner,door(owner,onlyExit(owner)));
            if (owner==1) now=now.plusMillis(DungeonRotation.SHIFT_MS);
        }
        check(!view(1).get("room_id").equals(view(8).get("room_id")),"branches did not split");
        explore(1,door(1,onlyExit(1)));
        var fight=engage(1);
        explore(1,Map.of("type","call_support"));
        for(int shift=0;shift<2;shift++) {
            var shifted = now.plusMillis(DungeonRotation.SHIFT_MS);
            while (!fight.window().deadline().isAfter(shifted)) fight=step(fight,true);
            now=shifted;
            var calls=(List<?>)lamps(8).get("calls");
            check(calls.equals(List.of(Map.of("account","1"))) && !live.view(8,now).containsKey("peer_room_id"), calls);
            for (var row:(List<?>)lamps(8).get("crew")) check(!((Map<?,?>)row).containsKey("room"),row);
            reconnect();
        }
        explore(8,door(8,onlyExit(8)));
        check(fight.room().equals(view(8).get("room_id")), "cannot reach caller");
        explore(8,Map.of("type","support"));
        ready(8);
        ready(1);
        reconnect();
        for(int i=0;i<5 && !fight.frozenActors().contains("8:barber_surgeon_3");i++) fight=act(fight,Map.of("type","pass_turn"));
        check(fight.frozenActors().contains("8:barber_surgeon_3"), "Hell support did not arrive");
        reconnect();
        System.out.println("LIVING PASS Hell rescue across two shifts, deadlines and hidden coordinates");
    }

    private void eightBattles() throws Exception {
        live.enableDeployment();
        walk(1,"east","east");
        clearAlone(1);
        for (int owner=1;owner<=8;owner++) {
            if (owner>1) walk(owner,"east","east");
            walk(owner,"east","east");
        }
        walk(1,"west","east","east");
        walk(2,"east","east","east");
        walk(3,"south","east","east");
        walk(4,"west");
        walk(5,"east");
        walk(6,"south","east");
        walk(7,"west","east","north","east");

        var battles = new ArrayList<HostedCoopExpedition.Encounter>();
        // These five first veins ambush on strike four with seed 2701, hard layout zero.
        for (int owner=1;owner<=8;owner++) {
            HostedCoopExpedition.Encounter fight;
            if (owner<=3) fight=engage(owner);
            else {
                var strike=dustCommand(owner);
                for(int hit=1;hit<4;hit++) check(explore(owner,strike).opened()==null, "premature ambush");
                fight=explore(owner,strike).opened();
            }
            check(fight!=null && fight.window().owner()==owner && fight.frozenActors().size()==4, "wrong front "+owner);
            check(fight.window().deadline().equals(now.plusSeconds(60)), "wrong deadline");
            battles.add(fight);
            now=now.plusSeconds(1);
        }
        check(battles.stream().map(HostedCoopExpedition.Encounter::room).distinct().count()==8, battles);
        check(battles.stream().flatMap(b->b.frozenActors().stream()).distinct().count()==32, "duplicated hero");
        check(live.independentFights(1).size()==7, "missing independent battles");
        reconnect();
        for (int i=0;i<8;i++) {
            var current=battles.get(i);
            battles.set(i, step(current,true));
            for(var other:battles) check(live.encounter(other.id()).equals(other), "cross-room timeout");
        }
        reconnect();
        for (int turn=0;turn<80;turn++) for(int i=7;i>=0;i--) {
            var fight=battles.get(i);
            if (fight.window()!=null) battles.set(i,step(fight,false));
        }
        check(battles.stream().allMatch(f->f.window()==null), "incomplete battle");
        for (int owner=4;owner<=8;owner++) {
            var vein=(Map<?,?>)((List<?>)rooms(owner).get("dust_veins")).getFirst();
            check(vein.get("strikes").equals(4), "lost mining progress");
        }
        reconnect();
        now=now.plusMillis(DungeonRotation.REINFORCEMENT_MS);
        for(int owner=1;owner<=3;owner++)
            check(((List<?>)rooms(owner).get("actions")).contains("approach"), "hard patrol did not return");
        System.out.println("LIVING PASS eight simultaneous fights, 32 heroes, 8 independent deadlines and hard respawn");
    }

    private void parallel() throws Exception {
        for (long owner : List.of(1L, 2L)) walk(owner, "east");
        battle();
        walk(1, "east", "west", "east", "east");
        var a = engage(1);
        check(a.room().equals("w3") && a.window().owner() == 1, a);
        check(a.window().deadline().equals(now.plusSeconds(60)), "wrong reconnect window");
        now = now.plusSeconds(4);
        walk(2, "east", "east", "east");
        var b = engage(2);
        check(b.room().equals("e2") && b.id() != a.id() && b.window().owner() == 2, b);
        if (full) {
            check(a.frozenActors().equals(FOUR.stream().map(id -> "1:" + id).toList()), a);
            check(b.frozenActors().equals(FOUR.stream().map(id -> "2:" + id).toList()), b);
        }
        var opening = a;
        try {
            live.decide(2, a.id(), a.window().decision(), Map.of("type", "pass_turn"), () -> now);
            throw new AssertionError("wrong owner accessed separate fight");
        } catch (HostedCoopExpedition.Refused refused) { check("encounter_unavailable".equals(refused.getMessage()), refused); }
        check("too_early".equals(live.expire(a.id(), 1, () -> opening.window().deadline().minusMillis(1)).outcome()), "early timeout");
        replayBoth();
        a = step(a, true);
        check(b.equals(live.encounter(b.id())), "timeout advanced peer");
        for (int turn = 0; turn < 60 && (a.window() != null || b.window() != null); turn++) {
            if (b.window() != null) b = step(b, false);
            if (a.window() != null) a = step(a, false);
        }
        check(a.window() == null && b.window() == null, "stuck in combat");
        check("w3".equals(view(1).get("room_id")) && "e2".equals(view(2).get("room_id")), "wrong room after fights");
        replayBoth();
        System.out.println("LIVING PASS simultaneous rooms, separate owners, 60s timeout and replay");
    }

    private HostedCoopExpedition.Encounter act(HostedCoopExpedition.Encounter fight, Map<String, Object> action) {
        var window = fight.window();
        var applied = live.decide(window.owner(), fight.id(), window.decision(), action, () -> now);
        check("applied".equals(applied.outcome()), applied);
        var next = applied.encounter().window();
        commands.add(c -> c.replay(fight.id(), window.decision(), applied.source(), applied.action(),
                applied.decidedAt(), next == null ? null : next.deadline()));
        return applied.encounter();
    }

    private List<String> controlled() {
        return ((List<?>) live.view(1, now).get("controlled_ids")).stream().map(String.class::cast).toList();
    }

    private void woundedReserve() throws Exception {
        walk(1, "east");
        var fight = engage(1);
        Map<?, ?> wounded = null;
        for (int i = 0; i < 48 && wounded == null; i++) {
            fight = act(fight, Map.of("type", "pass_turn"));
            for (var raw : (List<?>) view(1).get("combatants")) {
                var row = (Map<?, ?>) raw;
                if (row.get("id").toString().startsWith("1:") && !row.get("hp").equals(row.get("max_hp"))
                        && ((Number) row.get("stress")).intValue() > 0) {
                    wounded = row;
                    break;
                }
            }
        }
        check(wounded != null, "expected injury");
        String id = wounded.get("id").toString().substring(2);
        var keep = FOUR.stream().filter(other -> !other.equals(id)).limit(2).toList();
        walk(2, "east");
        explore(2, Map.of("type", "select_pair", "first", FOUR.get(1), "second", FOUR.get(3)));
        explore(2, Map.of("type", "support"));
        explore(1, Map.of("type", "accept_support", "first", keep.get(0), "second", keep.get(1)));
        for(int i=0; i<5 && fight.frozenActors().contains("1:"+id); i++)
            fight = act(fight, Map.of("type", "pass_turn"));
        check(fight.frozenActors().containsAll(List.of("2:rogue_2", "2:dustreader_4")), fight);
        replayBoth();
        resolveBattle(fight, "a2");
        var returned = ((List<?>) rooms(1).get("party")).stream().map(Map.class::cast)
                .filter(member -> id.equals(member.get("id"))).findFirst().orElseThrow();
        check(((Number)returned.get("hp")).intValue() <= ((Number)wounded.get("hp")).intValue()
                && ((Number)returned.get("stress")).intValue() >= ((Number)wounded.get("stress")).intValue(), returned);
        replayBoth();
        System.out.println("LIVING PASS injury preserved across support: " + id + " hp=" + returned.get("hp") + " stress=" + returned.get("stress"));
    }

    private void casualty() throws Exception {
        walk(1, "east");
        var fight = engage(1);
        var targets = (List<?>) view(1).get("move_target_ids");
        fight = act(fight, Map.of("type", "move_rank", "target_id", targets.getFirst()));
        for (int i = 0; i < 120 && controlled().size() == 4; i++)
            fight = act(fight, Map.of("type", "pass_turn"));
        var alive = controlled();
        check(alive.size() == 3, alive);
        String dead = FOUR.stream().filter(id -> !alive.contains("1:" + id)).findFirst().orElseThrow();
        walk(2, "east");
        explore(2, Map.of("type", "support"));
        var pair = alive.stream().map(id -> id.substring(2)).toList();
        reject(1, Map.of("type", "accept_support", "first", dead, "second", pair.getFirst()), "invalid_pair");
        explore(1, Map.of("type", "accept_support", "first", pair.get(0), "second", pair.get(1)));
        for (int i = 0; i < 5 && fight.frozenActors().size() == 4 && fight.frozenActors().contains("1:" + dead); i++)
            fight = step(fight, true);
        check(!fight.frozenActors().contains("1:" + dead), "fallen hero deployed");
        replayBoth();
        resolveBattle(fight,"a2");
        var survivors = (List<?>) rooms(1).get("party");
        check(survivors.stream().noneMatch(row -> dead.equals(((Map<?,?>) row).get("id"))), "resurrected hero");
        reject(1, Map.of("type", "select_pair", "first", dead, "second", pair.getFirst()), "invalid_pair");
        replayBoth();
        System.out.println("LIVING PASS rank change, death before support, no resurrection after replay");
    }

    private void rotate() throws Exception {
        reject(1, Map.of("type", "select_pair", "first", FOUR.get(0), "second", FOUR.get(0)), "invalid_pair");
        reject(1, Map.of("type", "select_pair", "first", FOUR.get(0), "second", "2:rogue_2"), "invalid_pair");
        walk(1, "east");
        var fight = engage(1);
        walk(2, "east");
        var reserves = List.copyOf(((List<?>) rooms(2).get("party")).subList(0, 2));
        explore(2, Map.of("type", "support"));
        replayBoth();
        reject(1, Map.of("type", "accept_support", "first", FOUR.get(0), "second", "missing"), "invalid_pair");
        explore(1, Map.of("type", "accept_support", "first", FOUR.get(0), "second", FOUR.get(1)));
        check(live.encounter(fight.id()).equals(fight), "early rotation");
        replayBoth();
        for (int i = 0; i < 5 && fight.frozenActors().stream().allMatch(id -> id.startsWith("1:")); i++)
            fight = step(fight, true);
        check(fight.frozenActors().equals(List.of("1:knight_1", "1:rogue_2", "2:barber_surgeon_3", "2:dustreader_4")), fight);
        replayBoth();
        resolveBattle(fight, "a2");
        check(((List<?>) rooms(2).get("party")).subList(0, 2).equals(reserves), "helper reserves changed");
        for (long owner : List.of(1L, 2L)) check(((List<?>) rooms(owner).get("party")).size() == 4, "roster lost");
        replayBoth();
        System.out.println("LIVING PASS four to two plus two to four, invalid selection, reserves and replay");
    }

    private void support() throws Exception {
        walk(1,"east");
        var fight = engage(1);
        walk(2,"east");
        check(fight.frozenActors().size() == 2, fight);
        explore(2, Map.of("type","support"));
        reject(2, Map.of("type","toggle_lamp"), "support_pending");
        replayBoth();
        for (int i=0; i<6 && fight.frozenActors().size()==2 && fight.window()!=null; i++) fight=step(fight,true);
        check(fight.frozenActors().size()==4, "no reinforcement");
        replayBoth();
        if (fight.window()!=null) {
            long owner=fight.window().owner();
            try {
                live.decide(owner, fight.id(), fight.window().decision(), Map.of("type","retreat"), () -> now);
                throw new AssertionError("retreated without partner consent");
            } catch (HostedCoopExpedition.Refused refused) {
                check("retreat_confirmation_required".equals(refused.getMessage()), refused);
            }
            explore(3-owner, Map.of("type","allow_retreat"));
            check(Boolean.TRUE.equals(view(owner).get("retreat_consent")), "consent missing");
            fight=step(fight,false);
        }
        resolveBattle(fight,"a2");
        replayBoth();
        System.out.println("LIVING PASS queued support, round entry, combat consent and reconnect");
    }

    private void withdrawals() throws Exception {
        explore(1, Map.of("type","withdraw_offer"));
        reject(1, Map.of("type","withdraw_accept"), "coordination_unavailable");
        explore(2, Map.of("type","withdraw_accept"));
        check(live.completion(1) != null && live.completion(2) != null, "missing paired withdrawal");
        replayBoth();
        System.out.println("LIVING PASS both parties confirm withdrawal");
    }

    private void votes() throws Exception {
        explore(1,Map.of("type","withdraw_offer"));
        explore(2,Map.of("type","withdraw_decline"));
        reject(2,Map.of("type","withdraw_accept"),"coordination_unavailable");
        for (String dir: List.of("east","east","south","east","east","east")) {
            for (long owner: List.of(1L,2L)) walk(owner, dir);
            if ("encounter".equals(rooms(1).get("feature")) && !"b1".equals(view(1).get("room_id"))) battle();
        }
        check("b1".equals(view(1).get("room_id")), "wrong boss room");
        reject(1, Map.of("type","approach","member_id",member(1)), "boss_confirmation_required");
        explore(1,Map.of("type","boss_ready"));
        reject(1, Map.of("type","approach","member_id",member(1)), "boss_confirmation_required");
        replayBoth();
        var fight = engage(2);
        check(fight.frozenActors().size()==4, "boss needs both companies");
        while (fight.window() != null) {
            var prior = fight;
            fight = step(fight, false);
            if (fight.window() == null) {
                var duplicate = live.decide(prior.window().owner(), prior.id(), prior.window().decision(),
                        Map.of("type", "pass_turn"), () -> now);
                check("already_resolved".equals(duplicate.outcome()), "repeated boss turn");
            }
        }
        check(!"encounter".equals(rooms(1).get("feature")) && !"encounter".equals(rooms(2).get("feature")), "boss still alive");
        replayBoth();
        System.out.println("LIVING PASS withdrawal decline and boss double confirmation");
    }

    private void well(boolean ambush) throws Exception {
        int fuel = (int) lamps(2).get("fuel");
        check(lamps(1).get("bottles").equals(2L) && lamps(2).get("bottles").equals(2L), "starter oil divided");
        explore(1, Map.of("type", "give_oil"));
        check(lamps(1).get("bottles").equals(1L) && lamps(2).get("bottles").equals(3L), "single bottle transfer");
        explore(2, Map.of("type", "toggle_lamp"));
        explore(1, Map.of("type", "move", "exit_id", "east"));
        check(view(1).get("room_id").equals("a2") && view(2).get("room_id").equals("a1"), "independent doors");
        check(view(2).get("light").equals(0) && lamps(2).get("fuel").equals(fuel), "unlit peer");
        check(!((List<?>) rooms(2).get("actions")).contains("use_oil"), "no refuel while covered");
        reject(1, Map.of("type","give_oil"), "partner_not_in_room");
        explore(2, Map.of("type", "move", "exit_id", "east"));
        explore(2, Map.of("type", "toggle_lamp"));
        check(view(2).get("light").equals(fuel) && (int)view(1).get("light") < fuel, "saved fuel");
        battle();
        check((int)view(2).get("light") > (int)view(1).get("light"), "shared battle preserves individual light");
        for (String dir : List.of("east","west","east","north","east")) {
            for (long owner : List.of(1L,2L)) explore(owner, Map.of("type","move","exit_id",dir));
            if ("encounter".equals(rooms(1).get("feature"))) battle();
        }
        check("p3".equals(view(1).get("room_id")), view(1));
        var vein = (Map<?, ?>) ((List<?>) rooms(1).get("dust_veins")).getFirst();
        var strike = Map.<String,Object>of("type","mine","deposit_id",vein.get("id"),"x",vein.get("x"),"y",vein.get("y"));
        reject(1, Map.of("type","mine","deposit_id",vein.get("id"),"x",0,"y",0), "out_of_reach");
        for (int i=0;i<8;i++) {
            long actor = 1 + i % 2;
            int own = (int)view(actor).get("light"), peer = (int)view(3-actor).get("light");
            var result = explore(actor,strike);
            if (i == 3) check((result.opened() != null) == ambush, "ambush on fourth hit only");
            if (result.opened() != null) resolveBattle(result.opened(), "p3");
            else check((int)view(actor).get("light") == Math.max(0,own-2) && (int)view(3-actor).get("light")==peer,"only miner spends light");
            check(rooms(1).get("dust_veins").equals(rooms(2).get("dust_veins")), "shared strikes");
        }
        check(rooms(1).get("dust_carried").equals(0) && rooms(2).get("dust_carried").equals(2), "one carrier");
        reject(1, strike, "invalid_command");
        var mined = rooms(1).get("dust_veins");
        explore(1, Map.of("type", "move", "exit_id", "west"));
        reject(1, strike, "out_of_reach");
        explore(1, Map.of("type", "move", "exit_id", "east"));
        check(mined.equals(rooms(1).get("dust_veins")) && lamps(1).get("together").equals(true),
                "returning to the vein reset the room");
        reject(1, strike, "invalid_command");
        var replay = embark();
        commands.forEach(c -> c.accept(replay));
        for(long account : List.of(1L,2L)) check(live.view(account,now).equals(replay.view(account,now)), "replay");
        explore(2,Map.of("type","desperate_retreat"));
        check(live.completion(2).receipt().get("dust_awarded").equals(0),"desertion paid Dust");
        check(lamps(1).get("party_dust").equals(0),"deserter still carrying group Dust");
        reject(1,strike,"invalid_command");
        System.out.println("WELL PASS split, oil, light, battle, 4+4, 2 Dust, replay, ambush=" + ambush + " seed=" + wellSeed);
    }

    private HostedCoopExpedition embark() throws Exception {
        var leader = company(1, List.of("knight", "rogue"), List.of("knight_1", "rogue_2"));
        var peer = company(2, List.of("barber_surgeon", "dustreader"), List.of("barber_surgeon_3", "dustreader_4"));
        if (full) {
            var roles = List.of("knight", "rogue", "barber_surgeon", "dustreader");
            leader = company(1, roles, FOUR);
            peer = company(2, roles, FOUR);
        }
        if (plans != null) {
            var players = new ArrayList<>(List.of(leader, peer));
            for (int i = 3; i <= partySize; i++)
                players.add(company(i, List.of("knight", "rogue", "barber_surgeon", "dustreader"), FOUR));
            var run = new HostedCoopExpedition("well-pair",players,scenario,tier,wellSeed,null,true,false,
                    CantoExpeditions.STILLED,DEPARTURE.toEpochMilli(),0,false);
            run.enableSplitWell(plans);
            run.enableLivingFights();
            if (full) {
                var pairs = new java.util.TreeMap<String, List<String>>();
                for (int i=1; i<=partySize; i++) pairs.put(Integer.toString(i), i%2==1 ? FOUR.subList(0,2) : FOUR.subList(2,4));
                run.setPreferred(pairs);
            }
            return run;
        }
        if (procedural) {
            return new HostedCoopExpedition("procedural-pair", leader, peer, scenario, tier, 0, null, false, false,
                    ProceduralDungeon.VERSION, DEPARTURE.toEpochMilli(), 0);
        }
        if (!scenario.equals(OssuaryDungeon.BOSS)) {
            return new HostedCoopExpedition("canto-pair", leader, peer, scenario, tier, 11, null, false, false,
                    DungeonRotation.authoredVersion(scenario), DEPARTURE.toEpochMilli(), 0);
        }
        return new HostedCoopExpedition("ossuary-pair", leader, peer, scenario, tier,
                tier.equals("easy") ? 11 : 0, null, false, false, OssuaryDungeon.VERSION, DEPARTURE.toEpochMilli());
    }

    private HostedCoopExpedition.Company company(long account, List<String> roles, List<String> roster) {
        var authority = new HostedAuthority(content, () -> 11);
        if (study || tier.equals("hell") || !scenario.equals(OssuaryDungeon.BOSS) || partySize > 2 && !tier.equals("easy")) {
            var members = java.util.stream.IntStream.range(0, roster.size()).mapToObj(i ->
                    new LocalSettlement.Character(roster.get(i), roles.get(i), 1, lunadust.rules.StressMind.initial(0), 0).stored()).toList();
            authority.restoreCoop(Map.of("session", "training-" + account, "roster", members,
                    "receipt", Map.of("survivors", roster, "dust_awarded", 0), "experience", study ? CREW.get(tier) : tier.equals("hell") ? 42 : 30));
        }
        return new HostedCoopExpedition.Company(account, authority, roster);
    }

    private void shifts() throws Exception {
        move("east", "a2");
        battle();
        check(rooms(1).get("ossuary_shift").equals(1L) && rooms(2).get("ossuary_shift").equals(1L), "same epoch");
        explore(2, Map.of("type", "move", "exit_id", "north", "ossuary_shift", 1));
        check(view(1).get("room_id").equals("p2") && view(2).get("room_id").equals("p2"), "same annex");
        now = now.plusMillis(OssuaryDungeon.REINFORCEMENT_MS);
        reject(1, Map.of("type", "move", "exit_id", "west", "ossuary_shift", 1), "ossuary_passage_shifted");
        explore(1, Map.of("type", "move", "exit_id", "west", "ossuary_shift", 3));
        check(view(1).get("room_id").equals("a2") && view(2).get("room_id").equals("a2"), "protected annex return");
        check(Boolean.TRUE.equals(rooms(1).get("ossuary_reinforcements"))
                && Boolean.TRUE.equals(rooms(2).get("ossuary_reinforcements")), "both see reinforcements");
        battle();
        var restarted = embark();
        commands.forEach(command -> command.accept(restarted));
        now = now.plusMillis(OssuaryDungeon.REINFORCEMENT_MS);
        for (long account : List.of(1L, 2L)) {
            check(restarted.view(account, now).equals(live.view(account, now)), "cold replay of shifting route and waves");
            check(Boolean.TRUE.equals(rooms(account).get("ossuary_reinforcements")), "recurring wave after second combat");
        }
        System.out.println("OSSUARY HELL CO-OP PASS shared shifts, safe annex return, stale moves, repeating waves and replay");
    }

    private void mining() throws Exception {
        var seedTurns = Map.of("canto1:mineral_iron_ore", 1L);
        live.enableMining(seedTurns);
        move("east", "a2");
        move("north", "p1");
        var deposit = (Map<?, ?>) ((List<?>) rooms(1).get("mineral_deposits")).getFirst();
        var command = Map.<String, Object>of("type", "mine", "deposit_id", deposit.get("id"));
        reject(2, command, "pack_full");
        for (long account : List.of(1L, 2L)) explore(account, Map.of("type", "discard", "slot", 15));
        var award = explore(2, command);
        reject(1, command, "invalid_command");
        int units = ((Number) deposit.get("quantity")).intValue();
        if (units % 2 != 0) check(award.nextMineralShare().equals(Map.of(deposit.get("mineral"), 2L)), award);
        for (long account : List.of(1L, 2L)) {
            var pack = (List<?>) rooms(account).get("pack");
            var minerals = pack.stream().map(Map.class::cast).filter(item -> "mineral".equals(item.get("kind"))).toList();
            check(minerals.size() == 1 && ((Number) minerals.getFirst().get("quantity")).intValue()
                    == (units + (account == 1 ? 1 : 0)) / 2, pack);
        }
        var replayed = embark();
        replayed.enableMining(seedTurns);
        commands.forEach(commandToReplay -> commandToReplay.accept(replayed));
        for (long account : List.of(1L, 2L)) {
            check(live.view(account, now).equals(replayed.view(account, now)), "Mining replay for " + account);
        }
        move("west", "a2");
        move("east", "h1");
        move("north", "c1");
        explore(1, Map.of("type", "extract"));
        explore(2, Map.of("type", "extract"));
        var cold = embark();
        cold.enableMining(seedTurns);
        commands.forEach(commandToReplay -> commandToReplay.accept(cold));
        for (long account : List.of(1L, 2L)) {
            var completion = live.completion(account);
            check(completion != null, account);
            var pack = (List<?>) completion.receipt().get("returned_pack");
            check(pack.stream().map(Map.class::cast).anyMatch(item -> "mineral".equals(item.get("kind"))), completion);
            var sources = live.mineralSources(account, completion.receipt());
            check(sources.equals(List.of(new HostedCoopExpedition.MineralSource((String) deposit.get("mineral"),
                    (String) deposit.get("id"), (units + (account == 1 ? 1 : 0)) / 2))), sources);
            check(sources.equals(cold.mineralSources(account, cold.completion(account).receipt())), "pinned extraction lineage");
        }
        System.out.println("OSSUARY CO-OP MINING PASS shared deposit, no second award, reconnect replay and both receipts");
    }

    private void proceduralHell() throws Exception {
        check(rooms(1).get("room_plan").equals(rooms(2).get("room_plan")), "same starting geometry");
        move("east", "gen_0_junction");
        Map<?, ?> before = (Map<?, ?>) rooms(1).get("room_plan");
        check(view(1).get("exits").equals(List.of("east")), view(1));
        var expired = Map.of("type", "move", "exit_id", "east", "ossuary_shift", rooms(1).get("ossuary_shift"));
        now = now.plusMillis(DungeonRotation.SHIFT_MS);
        check(view(1).get("exits").equals(List.of("north")), view(1));
        check(before.get("rows").equals(((Map<?, ?>) rooms(1).get("room_plan")).get("rows")), "occupied floor changed");
        reject(1, expired, "ossuary_passage_shifted");
        move("north", "gen_0_north");
        check(rooms(1).get("room_plan").equals(rooms(2).get("room_plan")), "same newly entered passage");
        var restarted = embark();
        commands.forEach(command -> command.accept(restarted));
        check(restarted.view(1, now).equals(live.view(1, now)) && restarted.view(2, now).equals(live.view(2, now)), "replayed geometry");
        System.out.println("PROCEDURAL CO-OP PASS shared geometry, live lane change, occupied floor and replay");
    }

    private void tidewarden() throws Exception {
        move("east", "a2");
        move("east", "a3");
        move("east", "h0");
        var routes = List.of(Map.entry("west", "w"), Map.entry("east", "e"), Map.entry("north", "n"));
        for (var route : routes) {
            reject(1, Map.of("type", "move", "exit_id", "south"), "ossuary_route_locked");
            move(route.getKey(), route.getValue() + "1");
            move("east", route.getValue() + "2");
            move("east", "h0");
        }
        check(rooms(1).get("tidewarden_anchors").equals(3) && rooms(2).get("tidewarden_anchors").equals(3), "shared moorings");
        move("south", "g1");
        move("east", "g2");
        move("south", "c2");
        check(((List<?>) rooms(1).get("actions")).contains("extract") && ((List<?>) rooms(2).get("actions")).contains("extract"),
                "both companies can use the camp exit");
        move("west", "g2");
        for (String room : List.of("g3", "b1", "v1")) move("east", room);
        work();
        reject(1, Map.of("type", "move", "exit_id", "east"), "ossuary_route_locked");
        explore(2, Map.of("type", "interact", "member_id", member(2)));
        check(Boolean.TRUE.equals(rooms(1).get("ossuary_evidence")) && Boolean.TRUE.equals(rooms(2).get("ossuary_evidence")), "shared shard");
        for (String room : List.of("r1", "h_return", "r2")) move("east", room);
        work();
        check(now.equals(DEPARTURE.plusSeconds(66 * 60)), now);
        explore(2, Map.of("type", "extract"));
        var restarted = embark();
        commands.forEach(command -> command.accept(restarted));
        for (long account : List.of(1L, 2L)) {
            check("full_extraction".equals(live.completion(account).receipt().get("ending")), "complete " + account);
            check(restarted.view(account, now).equals(live.view(account, now)), "recovered grotto " + account);
        }
        System.out.println("TIDEWARDEN CO-OP PASS shared moorings, camp return, boss, shard and extraction");
    }

    private void riptide() throws Exception {
        for (String room : List.of("a2", "a3", "a4")) move("east", room);
        move("south", "l1");
        for (String room : List.of("l2", "l3", "g1", "g2", "g3", "g4", "b1", "v1")) move("east", room);
        work();
        reject(1, Map.of("type", "move", "exit_id", "east"), "ossuary_route_locked");
        explore(2, Map.of("type", "interact", "member_id", member(2)));
        check(Boolean.TRUE.equals(rooms(1).get("ossuary_evidence")) && Boolean.TRUE.equals(rooms(2).get("ossuary_evidence")), "shared shell");
        move("east", "r1");
        move("east", "r2");
        work();
        check(now.equals(DEPARTURE.plusSeconds(65 * 60)), now);
        explore(2, Map.of("type", "extract"));
        var restarted = embark();
        commands.forEach(command -> command.accept(restarted));
        for (long account : List.of(1L, 2L)) {
            check("full_extraction".equals(live.completion(account).receipt().get("ending")), "complete " + account);
            check(restarted.view(account, now).equals(live.view(account, now)), "recovered riptide " + account);
        }
        System.out.println("RIPTIDE CO-OP PASS shared lower route, Matriarch, specimen, extraction and replay");
    }

    private void temple() throws Exception {
        for (String room : List.of("a2", "a3", "d1", "d2", "d3", "d4", "g1", "g2", "g3", "o1", "o2", "b1", "v1")) move("east", room);
        work();
        reject(1, Map.of("type", "move", "exit_id", "east"), "ossuary_route_locked");
        explore(2, Map.of("type", "interact", "member_id", member(2)));
        check(Boolean.TRUE.equals(rooms(1).get("ossuary_evidence")) && Boolean.TRUE.equals(rooms(2).get("ossuary_evidence")), "shared rubbing");
        move("east", "r1");
        move("east", "r2");
        work();
        check(now.equals(DEPARTURE.plusSeconds(66 * 60)), now);
        explore(2, Map.of("type", "extract"));
        var restarted = embark();
        commands.forEach(command -> command.accept(restarted));
        for (long account : List.of(1L, 2L)) {
            check("full_extraction".equals(live.completion(account).receipt().get("ending")), "complete " + account);
            check(restarted.view(account, now).equals(live.view(account, now)), "recovered temple " + account);
        }
        System.out.println("MOONWATCH CO-OP PASS shared stations, battle, rubbing, extraction and replay");
    }

    private void complete() throws Exception {
        move("east", "a2");
        move("east", "h1");
        move("north", "c1");
        move("west", "h1");
        reject(2, Map.of("type", "move", "exit_id", "south"), "ossuary_route_locked");
        move("east", "e1");
        move("east", "e2");
        move("east", "e3");
        move("east", "h1");
        check(rooms(1).get("ossuary_seals").equals(1) && rooms(2).get("ossuary_seals").equals(1), "one seal shared");
        reject(1, Map.of("type", "move", "exit_id", "south"), "ossuary_route_locked");
        move("west", "w1");
        move("east", "w2");
        move("east", "w3");
        move("east", "h1");
        check(rooms(1).get("ossuary_seals").equals(2) && rooms(2).get("ossuary_seals").equals(2), "both seals shared");
        move("south", "l1");
        move("east", "l2");
        move("east", "l3");
        move("south", "c2");
        move("west", "l3");
        move("east", "b1");
        move("east", "b2");
        work();
        explore(2, Map.of("type", "interact", "member_id", member(2)));
        check(Boolean.TRUE.equals(rooms(1).get("ossuary_evidence")) && Boolean.TRUE.equals(rooms(2).get("ossuary_evidence")), "shared evidence");
        move("east", "x1");
        move("east", "h1_flood");
        move("east", "x2");
        reject(2, Map.of("type", "extract"), "ossuary_route_locked");
        work();
        check(now.equals(DEPARTURE.plusSeconds(62 * 60)), now);
        explore(2, Map.of("type", "extract"));
        var restarted = embark();
        commands.forEach(command -> command.accept(restarted));
        for (long account : List.of(1L, 2L)) {
            var finish = live.completion(account);
            check(finish != null && "full_extraction".equals(finish.receipt().get("ending")), finish);
            check(restarted.view(account, now).equals(live.view(account, now)), "cold replay for player " + account);
        }
        System.out.println("OSSUARY CO-OP PASS both players operated stations, shared two seals, Root-Mother and evidence, extracted and matched cold replay");
    }

    private void move(String direction, String to) {
        if ("encounter".equals(rooms(1).get("feature"))) battle();
        work();
        var shift = rooms(1).get("ossuary_shift");
        explore(nextWorker, shift == null ? Map.of("type", "move", "exit_id", direction)
                : Map.of("type", "move", "exit_id", direction, "ossuary_shift", shift));
        check(to.equals(view(1).get("room_id")) && to.equals(view(2).get("room_id")), to + ": " + view(1) + view(2));
    }

    private void work() {
        while (rooms(1).get("ossuary_station") instanceof Map<?, ?> station) {
            check(station.equals(rooms(2).get("ossuary_station")), station);
            var command = Map.of("type", "interact", "member_id", member(nextWorker), "supply_id", station.get("input"));
            if (Boolean.TRUE.equals(station.get("started"))) {
                reject(nextWorker, command, "ossuary_operation_in_progress");
                now = now.plusMillis(((Number) station.get("remaining_ms")).longValue());
            }
            explore(nextWorker, command);
            nextWorker = 3 - nextWorker;
        }
        check(!rooms(2).containsKey("ossuary_station"), rooms(2));
    }

    private void battle() {
        var room = view(1).get("room_id");
        var opened = explore(1, Map.of("type", "approach", "member_id", member(1), "initiative", "party")).opened();
        check(opened != null && opened.frozenActors().size() == 4, opened);
        if (full) check(opened.frozenActors().equals(List.of("1:knight_1", "1:rogue_2", "2:barber_surgeon_3", "2:dustreader_4")), opened);
        resolveBattle(opened,room);
    }

    private void resolveBattle(HostedCoopExpedition.Encounter opened,Object room) {
        var window = opened.window();
        int turns = 0;
        while (window != null) {
            check(turns++ < 150, "Too many turns in " + room);
            var current = window;
            var action = attack(view(current.owner()));
            var applied = live.decide(current.owner(), opened.id(), current.decision(), action, () -> now);
            check(applied.outcome().equals("applied"), applied);
            window = applied.encounter().window();
            var deadline = window == null ? null : window.deadline();
            commands.add(run -> run.replay(opened.id(), current.decision(), applied.source(), applied.action(), applied.decidedAt(), deadline));
        }
        check(room.equals(view(1).get("room_id")) && room.equals(view(2).get("room_id"))
                && !"encounter".equals(rooms(1).get("feature")), "Battle won in " + room + ": " + view(1));
    }

    private static Map<String, Object> attack(Map<?, ?> view) {
        for (Object raw : (List<?>) view.get("items")) {
            var item = (Map<?, ?>) raw;
            for (Object candidate : (List<?>) view.get("combatants")) {
                var fighter = (Map<?, ?>) candidate;
                if (((List<?>) item.get("target_ids")).contains(fighter.get("id")) && ((Number) fighter.get("hp")).intValue() <= 5) {
                    return Map.of("type", "use_item", "item_id", item.get("item_id"), "target_id", fighter.get("id"));
                }
            }
        }
        for (Object raw : (List<?>) view.get("actions")) {
            var action = (Map<?, ?>) raw;
            for (Object target : (List<?>) action.get("target_ids")) {
                if (target.toString().startsWith("foe_")) {
                    return Map.of("type", "use_skill", "skill_id", action.get("skill_id"), "target_id", target);
                }
            }
        }
        return Map.of("type", "pass_turn");
    }

    private HostedCoopExpedition.Movement explore(long account, Map<String, Object> command) {
        var at = now;
        var result = live.explore(account, command, at);
        commands.add(run -> run.explore(account, command, at));
        return result;
    }

    private void reject(long account, Map<String, Object> command, String reason) {
        try {
            live.explore(account, command, now);
            throw new AssertionError("Accepted " + command);
        } catch (HostedCoopExpedition.Refused refused) {
            check(reason.equals(refused.getMessage()), refused);
        }
    }

    private Map<?, ?> view(long account) { return (Map<?, ?>) live.view(account, now).get("view"); }
    private Map<?, ?> rooms(long account) { return (Map<?, ?>) view(account).get("expedition"); }
    private Object member(long account) { return ((Map<?, ?>) ((List<?>) rooms(account).get("party")).getFirst()).get("id"); }

    private static void check(boolean test, Object message) {
        if (!test) throw new AssertionError(message);
    }
}
