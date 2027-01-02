package lunadust.runtime;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import lunadust.content.ContentJson;
import lunadust.wire.WireContract;

public final class OssuaryDungeonTest {
    private static final List<String> ROLES = List.of("knight", "rogue", "barber_surgeon", "dustreader");
    private final ExpeditionSessions sessions;
    private final AtomicLong time = new AtomicLong();
    private final List<Map<String, Object>> traces = new ArrayList<>();
    private final WireContract wire;
    private final int version;
    private final List<String> roster;
    private Map<?, ?> view;
    private int revision;
    private int requests;
    private Integer pinnedVariant;
    private boolean mining;

    private OssuaryDungeonTest(Path root, int seed) throws Exception {
        this(root, seed, 7);
    }

    private OssuaryDungeonTest(Path root, int seed, int version) throws Exception {
        this(root, seed, version, 1);
    }

    private OssuaryDungeonTest(Path root, int seed, int version, int level) throws Exception {
        this.version = version;
        var stable = java.util.stream.IntStream.range(0, ROLES.size()).mapToObj(i -> new LocalSettlement.Character(
                ROLES.get(i) + "_" + (i + 1), ROLES.get(i), i + 1, lunadust.rules.StressMind.initial(0), 0, level, 0)).toList();
        roster = level == 1 ? List.of() : stable.stream().map(LocalSettlement.Character::id).toList();
        wire = new WireContract(root.resolve("contracts/wire/schema.json"));
        var rules = RankedEncounterContent.load(root);
        var ranked = new RankedSessions(rules, wire, () -> seed, ignored -> {});
        var modifier = WorldModifier.load(root.resolve("content/core/modifier.json"));
        sessions = new ExpeditionSessions(ExpeditionContent.load(root, rules), ranked, wire, () -> modifier,
                () -> seed, traces::add, roster.isEmpty() ? new LocalSettlement(null)
                        : LocalSettlement.replaying(stable.stream().map(LocalSettlement.Character::stored).toList()),
                CantoExpeditions.load(root, version), time::get);
    }

    public static void main(String[] args) throws Exception {
        var root = Path.of(args[0]);
        if (args.length > 1 && args[1].equals("dust")) {
            checkDustVeins(root);
            return;
        }
        if (args.length > 2 && args[1].equals("outbreak")) {
            outbreakStudy(root, Integer.parseInt(args[2]));
            return;
        }
        int seed = args.length > 1 ? Integer.parseInt(args[1]) : 11;
        new OssuaryDungeonTest(root, seed).complete(root, false);
        new OssuaryDungeonTest(root, seed).complete(root, true);
        new OssuaryDungeonTest(root, seed, 5).complete(root, false);
        new OssuaryDungeonTest(root, seed, 6).complete(root, false);
        CoopOssuaryTest.verify(root);
        new OssuaryDungeonTest(root, seed, OssuaryDungeon.VERSION).complete(root, false);
        new OssuaryDungeonTest(root, 0, OssuaryDungeon.VERSION).complete(root, true, "medium");
        new OssuaryDungeonTest(root, 0, OssuaryDungeon.VERSION, 7).complete(root, true, "hard");
        new OssuaryDungeonTest(root, 0, OssuaryDungeon.VERSION, 7).complete(root, true, "hell");
        layouts(root);
        for (String tier : ExpeditionContent.TIERS) {
            new OssuaryDungeonTest(root, 0, OssuaryDungeon.VERSION).checkReinforcements(tier);
        }
        new OssuaryDungeonTest(root, 0, OssuaryDungeon.VERSION).shifts(root);
        new OssuaryDungeonTest(root, seed).missedCurrent();
        new OssuaryDungeonTest(root, seed).early();
        new OssuaryDungeonTest(root, seed).secondCamp();
        new OssuaryDungeonTest(root, seed).sideRooms();
        for (String tier : ExpeditionContent.TIERS) {
            new OssuaryDungeonTest(root, seed).chart(tier);
        }
        new OssuaryDungeonTest(root, 11, DungeonRotation.VERSION, 6).moonwatch(root);
        new OssuaryDungeonTest(root, 11, DungeonRotation.VERSION).moonwatchCamp();
        new OssuaryDungeonTest(root, 0, DungeonRotation.VERSION).moonwatchHell(root);
        new OssuaryDungeonTest(root, 11, RiptideDungeon.VERSION, 6).riptide(root, false);
        new OssuaryDungeonTest(root, 11, RiptideDungeon.VERSION, 6).riptide(root, true);
        new OssuaryDungeonTest(root, 0, RiptideDungeon.VERSION, 7).riptideHell(root);
        new OssuaryDungeonTest(root, 11, TidewardenDungeon.VERSION, 6).tidewarden(root, List.of("north", "west", "east"));
        new OssuaryDungeonTest(root, 11, TidewardenDungeon.VERSION, 6).tidewarden(root, List.of("east", "north", "west"));
        new OssuaryDungeonTest(root, 0, TidewardenDungeon.VERSION, 7).tidewardenHell(root);
        new OssuaryDungeonTest(root, 11, TidewardenDungeon.VERSION).tidewardenCamp();
        new OssuaryDungeonTest(root, seed, ProceduralDungeon.VERSION).mining(true);
        new OssuaryDungeonTest(root, seed, ProceduralDungeon.VERSION).mining(false);
        checkDustVeins(root);
        checkTiers(root);
        checkStilled(root);
        checkOutbreak(root);
        CoopOssuaryTest.checkOutbreak(root);
        var generated = new OssuaryDungeonTest(root, 0, ProceduralDungeon.VERSION, 7);
        generated.pinnedVariant = 0;
        generated.complete(root, true, "medium");
        System.out.println("OSSUARY PASS two wing orders, 62 minutes, victory, evidence, both camp exits and deterministic replay");
    }

    private void chart(String tier) {
        send(Map.of("type", "start_run", "scenario_id", OssuaryDungeon.BOSS, "tier", tier,
                roster.isEmpty() ? "party_roles" : "party_ids", roster.isEmpty() ? ROLES : roster));
        var data = expedition();
        if (version >= ProceduralDungeon.VERSION) {
            check(((List<?>) view.get("exits")).isEmpty(), "Generated hall must stay locked until the entry station is complete");
            reject(moveCommand("east"), "ossuary_route_locked");
        }
        var cells = (List<?>) data.get("map");
        switch (tier) {
            case "easy" -> check("provided".equals(data.get("chart_mode")) && cells.size() == 25
                    && cells.stream().anyMatch(cell -> "x2".equals(((Map<?, ?>) cell).get("room_id")))
                    && !((List<?>) data.get("chart_links")).isEmpty(), data);
            case "hell" -> check("none".equals(data.get("chart_mode")) && cells.isEmpty()
                    && !data.containsKey("chart_links"), data);
            default -> check("sketch".equals(data.get("chart_mode")) && cells.size() == 1
                    && "a1".equals(((Map<?, ?>) cells.getFirst()).get("room_id")) && !data.containsKey("chart_links"), data);
        }
        move("east", "a2");
        check("easy".equals(tier) || ((List<?>) expedition().get("map")).size() == cells.size(), view);
    }

    private void start() { start(OssuaryDungeon.BOSS); }

    private void start(String route) {
        send(Map.of("type", "start_run", "scenario_id", route, "party_roles", ROLES));
        check(room().equals("a1"), view);
        reject(Map.of("type", "move", "exit_id", "east"), "ossuary_route_locked");
        move("east", "a2");
        move("east", "h1");
        check(((Number) expedition().get("ossuary_seals")).intValue() == 0, view);
        reject(Map.of("type", "move", "exit_id", "south"), "ossuary_route_locked");
    }

    private void wings(boolean eastFirst) {
        wing(eastFirst ? "e" : "w");
        check(((Number) expedition().get("ossuary_seals")).intValue() == 1, view);
        reject(moveCommand(door("south")), "ossuary_route_locked");
        wing(eastFirst ? "w" : "e");
        check(((Number) expedition().get("ossuary_seals")).intValue() == 2, view);
    }

    private void wing(String wing) {
        move(wing.equals("w") ? "west" : "east", wing + "1");
        move("east", wing + "2");
        move("east", wing + "3");
        move("east", "h1");
    }

    private void complete(Path root, boolean eastFirst) throws Exception {
        complete(root, eastFirst, "easy");
    }

    private void complete(Path root, boolean eastFirst, String tier) throws Exception {
        if (tier.equals("easy")) start(eastFirst ? OssuaryDungeon.WELL : OssuaryDungeon.BOSS);
        else {
            chart(tier);
            move("east", "h1");
        }
        wings(eastFirst);
        move("south", "l1");
        move("east", "l2");
        move("east", "l3");
        move("east", "b1");
        fight();
        move("east", "b2");
        operations();
        reject(moveCommand("east"), "ossuary_route_locked");
        send(Map.of("type", "interact", "member_id", member()));
        move("east", "x1");
        check(version == 5 || Boolean.TRUE.equals(expedition().get("ossuary_evidence")), view);
        move("east", "h1_flood");
        move("east", "x2");
        reject(Map.of("type", "extract"), "ossuary_route_locked");
        operations();
        check(time.get() == 62 * 60_000L, time);
        send(Map.of("type", "extract"));
        check("full_extraction".equals(view.get("ending")) && traces.size() == 1, view);
        replay(root);
    }

    private void replay(Path root) throws Exception {
        Path replay = Files.createTempFile("luna-ossuary-", ".json");
        try {
            Files.writeString(replay, ContentJson.write(traces.getFirst()));
            ExpeditionSessions.replay(root, replay);
        } finally {
            Files.deleteIfExists(replay);
        }
    }

    private static void layouts(Path root) throws Exception {
        var canto = CantoExpeditions.load(root, OssuaryDungeon.VERSION);
        var easy = canto.route(OssuaryDungeon.BOSS, "easy", 0).layout();
        var medium = new java.util.HashSet<>();
        for (int seed = 0; seed < OssuaryDungeon.VARIANTS; seed++) {
            check(easy.equals(canto.route(OssuaryDungeon.BOSS, "easy", seed).layout()), "Easy layout changed");
            var layout = canto.route(OssuaryDungeon.BOSS, "medium", seed).layout();
            check(medium.add(layout), "Repeated variant");
            check(layout.equals(canto.route(OssuaryDungeon.BOSS, "hard", seed).layout()), "Hard seed isn't stable");
            check(layout.rooms().values().stream().map(room -> room.cell()).distinct().count() == layout.rooms().size(), "Overlapping chart cells");
            check(layout.rooms().values().stream().filter(room -> room.exits().containsValue("gallery")).count() == 1, "Gallery entry");
        }
    }

    private void refresh() {
        var result = sessions.reply(Map.of("type", "query_request", "request_id", "poll", "session_id", "test",
                "versions", RankedSessions.VERSIONS, "query", Map.of("type", "get_view")));
        check(wire.validResponse(result) && ((Number) result.get("revision")).intValue() == revision, result);
        view = (Map<?, ?>) result.get("view");
    }

    private void checkReinforcements(String tier) {
        chart(tier);
        fight();
        long clearedAt = time.get();
        time.set(clearedAt + OssuaryDungeon.REINFORCEMENT_MS - 1);
        refresh();
        check(!"encounter".equals(expedition().get("feature")), view);
        time.incrementAndGet();
        refresh();
        boolean recurring = tier.equals("hard") || tier.equals("hell");
        check(recurring == Boolean.TRUE.equals(expedition().get("ossuary_reinforcements")), view);
        check(recurring == "encounter".equals(expedition().get("feature")), view);
        if (recurring) {
            fight();
            time.addAndGet(OssuaryDungeon.REINFORCEMENT_MS);
            refresh();
            check(Boolean.TRUE.equals(expedition().get("ossuary_reinforcements")), view);
        }
    }

    private void shifts(Path root) throws Exception {
        chart("hell");
        fight();
        long shift = ((Number) expedition().get("ossuary_shift")).longValue();
        send(moveCommand("north"));
        check(room().equals("p2"), view);
        time.addAndGet(2 * OssuaryDungeon.SHIFT_MS);
        refresh();
        check(((Number) expedition().get("ossuary_shift")).longValue() == shift + 2, view);
        reject(Map.of("type", "move", "exit_id", "west", "ossuary_shift", shift), "ossuary_passage_shifted");
        send(moveCommand("west"));
        check(room().equals("a2"), view);
        fight();
        send(moveCommand("north"));
        check(room().equals("p6"), view);
        send(Map.of("type", "desperate_retreat"));
        replay(root);
    }

    private void tidewarden(Path root, List<String> order) throws Exception {
        tidewardenStart();
        var wings = Map.of("north", "n", "west", "w", "east", "e");
        for (int count = 0; count < order.size(); count++) {
            check(((Number) expedition().get("tidewarden_anchors")).intValue() == count, view);
            reject(Map.of("type", "move", "exit_id", "south"), "ossuary_route_locked");
            String direction = order.get(count);
            String wing = wings.get(direction);
            move(direction, wing + "1");
            move("east", wing + "2");
            move("east", "h0");
            reject(Map.of("type", "move", "exit_id", direction), "ossuary_route_locked");
        }
        check(((Number) expedition().get("tidewarden_anchors")).intValue() == 3, view);
        check(time.get() == 38 * 60_000L, time);
        move("south", "g1");
        for (String room : List.of("g2", "g3", "b1", "v1")) move("east", room);
        operations();
        reject(Map.of("type", "move", "exit_id", "east"), "ossuary_route_locked");
        send(Map.of("type", "interact", "member_id", member()));
        move("east", "r1");
        move("east", "h_return");
        move("east", "r2");
        reject(Map.of("type", "extract"), "ossuary_route_locked");
        operations();
        check(time.get() == 66 * 60_000L, time);
        send(Map.of("type", "extract"));
        check("full_extraction".equals(view.get("ending")), view);
        replay(root);
        System.out.println("TIDEWARDEN PASS " + order + ", three moorings, boss, shard and 66 minutes of operations");
    }

    private void tidewardenStart() {
        send(Map.of("type", "start_run", "scenario_id", TidewardenDungeon.BOSS, "tier", "easy",
                roster.isEmpty() ? "party_roles" : "party_ids", roster.isEmpty() ? ROLES : roster));
        check(((List<?>) expedition().get("map")).size() == 24, view);
        for (String room : List.of("a2", "a3", "h0")) move("east", room);
    }

    private void tidewardenCamp() {
        send(Map.of("type", "start_run", "scenario_id", TidewardenDungeon.BOSS, "tier", "easy", "party_roles", ROLES));
        move("east", "a2");
        move("east", "a3");
        move("south", "c1");
        send(Map.of("type", "extract"));
        check("partial_extraction".equals(view.get("ending")), view);
    }

    private void tidewardenHell(Path root) throws Exception {
        send(Map.of("type", "start_run", "scenario_id", TidewardenDungeon.BOSS, "tier", "hell", "party_ids", roster));
        move("east", "a2");
        fight();
        var oldDoor = moveCommand("east");
        send(oldDoor);
        check("p2".equals(room()), view);
        time.addAndGet(DungeonRotation.REINFORCEMENT_MS);
        refresh();
        reject(oldDoor, "ossuary_passage_shifted");
        send(moveCommand("west"));
        check("a2".equals(room()) && Boolean.TRUE.equals(expedition().get("ossuary_reinforcements")), view);
        send(Map.of("type", "desperate_retreat"));
        replay(root);
        System.out.println("TIDEWARDEN HELL PASS shared shift cadence, protected annex return and reinforcements");
    }

    private void riptide(Path root, boolean lower) throws Exception {
        send(Map.of("type", "start_run", "scenario_id", RiptideDungeon.BOSS, "party_ids", roster, "tier", "easy"));
        check(((List<?>) expedition().get("map")).size() == 23, view);
        for (String room : List.of("a2", "a3", "a4")) move("east", room);
        reject(Map.of("type", "move", "exit_id", "south"), "ossuary_route_locked");
        var tierRoute = lower ? "l" : "h";
        move(lower ? "south" : "east", tierRoute + "1");
        move("east", tierRoute + "2");
        move("east", tierRoute + "3");
        move("east", "g1");
        for (String room : List.of("g2", "g3", "g4", "b1", "v1")) move("east", room);
        operations();
        reject(Map.of("type", "move", "exit_id", "east"), "ossuary_route_locked");
        send(Map.of("type", "interact", "member_id", member()));
        move("east", "r1");
        move("east", "r2");
        reject(Map.of("type", "extract"), "ossuary_route_locked");
        operations();
        check(time.get() == 65 * 60_000L, time);
        send(Map.of("type", "extract"));
        check("full_extraction".equals(view.get("ending")), view);
        replay(root);
        System.out.println("RIPTIDE PASS " + (lower ? "lower channel" : "high ledge")
                + ", Matriarch, specimen, surface extraction and 65 minutes of operations");
    }

    private void riptideHell(Path root) throws Exception {
        send(Map.of("type", "start_run", "scenario_id", RiptideDungeon.BOSS, "tier", "hell", "party_ids", roster));
        move("east", "a2");
        fight();
        var oldDoor = moveCommand("east");
        send(oldDoor);
        check("p2".equals(room()), view);
        time.addAndGet(DungeonRotation.REINFORCEMENT_MS);
        refresh();
        reject(oldDoor, "ossuary_passage_shifted");
        send(moveCommand("west"));
        check("a2".equals(room()) && Boolean.TRUE.equals(expedition().get("ossuary_reinforcements")), view);
        send(Map.of("type", "desperate_retreat"));
        replay(root);
        System.out.println("RIPTIDE HELL PASS shared shift cadence, protected annex return and reinforcements");
    }

    private void moonwatch(Path root) throws Exception {
        send(Map.of("type", "start_run", "scenario_id", MoonwatchDungeon.BOSS, "party_ids", roster, "tier", "easy"));
        check(((List<?>) expedition().get("map")).size() == 23, view);
        reject(Map.of("type", "move", "exit_id", "east"), "ossuary_route_locked");
        for (String room : List.of("a2", "a3", "d1", "d2", "d3", "d4", "g1", "g2", "g3", "o1", "o2", "b1", "v1")) {
            move("east", room);
        }
        operations();
        reject(Map.of("type", "move", "exit_id", "east"), "ossuary_route_locked");
        send(Map.of("type", "interact", "member_id", member()));
        move("east", "r1");
        move("east", "r2");
        reject(Map.of("type", "extract"), "ossuary_route_locked");
        operations();
        check(time.get() == 66 * 60_000L, time);
        send(Map.of("type", "extract"));
        check("full_extraction".equals(view.get("ending")), view);
        replay(root);
        System.out.println("MOONWATCH PASS temple main route, boss, rubbing, surface and 66 minutes of operations");
    }

    private void moonwatchHell(Path root) throws Exception {
        send(Map.of("type", "start_run", "scenario_id", MoonwatchDungeon.BOSS, "tier", "hell", "party_roles", ROLES));
        move("east", "a2");
        fight();
        var oldDoor = moveCommand("east");
        send(oldDoor);
        check("p2".equals(room()), view);
        time.addAndGet(DungeonRotation.REINFORCEMENT_MS);
        refresh();
        reject(oldDoor, "ossuary_passage_shifted");
        send(moveCommand("east"));
        check("a2".equals(room()) && Boolean.TRUE.equals(expedition().get("ossuary_reinforcements")), view);
        send(Map.of("type", "desperate_retreat"));
        replay(root);
        System.out.println("MOONWATCH HELL PASS shifts, protected annex return, reinforcements and replay");
    }

    private void moonwatchCamp() {
        send(Map.of("type", "start_run", "scenario_id", MoonwatchDungeon.BOSS, "party_roles", ROLES));
        for (String room : List.of("a2", "a3", "d1", "d2")) move("east", room);
        move("south", "c1");
        send(Map.of("type", "extract"));
        check("partial_extraction".equals(view.get("ending")), view);
    }

    private void early() {
        start();
        move("north", "c1");
        send(Map.of("type", "extract"));
        check("partial_extraction".equals(view.get("ending")), view);
    }

    private void mining(boolean extract) {
        pinnedVariant = 0;
        mining = true;
        send(Map.of("type", "start_run", "scenario_id", OssuaryDungeon.BOSS, "tier", "easy", "party_roles", ROLES));
        move("east", "a2");
        move("north", "p1");
        var deposits = (List<?>) expedition().get("mineral_deposits");
        check(deposits != null && deposits.size() == 2, expedition());
        var iron = (Map<?, ?>) deposits.getFirst();
        var command = Map.of("type", "mine", "deposit_id", iron.get("id"));
        if (((List<?>) expedition().get("pack")).size() == lunadust.rules.Exploration.MAX_PACK_SLOTS) {
            reject(command, "pack_full");
            send(Map.of("type", "discard", "slot", 15));
        }
        send(command);
        reject(command, "invalid_command");
        if (extract) {
            move("west", "a2");
            move("east", "h1");
            move("north", "c1");
        }
        send(Map.of("type", extract ? "extract" : "desperate_retreat"));
        var receipt = (Map<?, ?>) view.get("settlement");
        var pack = (List<?>) receipt.get("returned_pack");
        var secured = pack.stream().map(Map.class::cast).filter(item -> "mineral".equals(item.get("kind"))).toList();
        check(secured.size() == (extract ? 1 : 0), receipt);
        if (extract) check(secured.getFirst().get("quantity").equals(iron.get("quantity")), receipt);
        var hub = sessions.reply(Map.of("type", "query_request", "request_id", "mining-stash", "session_id", "sanctuary",
                "versions", RankedSessions.VERSIONS, "query", Map.of("type", "get_sanctuary")));
        check(wire.validResponse(hub) && hub.get("view") instanceof Map<?, ?> home
                && home.containsKey("mineral_stash") == extract, hub);
        System.out.println("OSSUARY MINING PASS " + (extract ? "secured at camp and shown in stash" : "lost on desperate retreat"));
    }

    private static void checkDustVeins(Path root) throws Exception {
        var routes = CantoExpeditions.load(root, CantoExpeditions.STILLED);
        var budgets = Map.of("easy", 10, "medium", 30, "hard", 60, "hell", 110);
        var sessions = new RankedSessions(routes.ranked(),new WireContract(root.resolve("contracts/wire/schema.json")),
                () -> 11, ignored -> {});
        var features = new lunadust.rules.CharacterCombat(Map.of(),Map.of());
        var percentages = List.of(100,125,150,180,260,260,350,350);
        for (String boss : List.of(OssuaryDungeon.BOSS, MoonwatchDungeon.BOSS, RiptideDungeon.BOSS, TidewardenDungeon.BOSS)) {
            for (var tier : budgets.entrySet()) {
                var route = routes.route(boss, tier.getKey(), 11, 0);
                var solo = sessions.prepareBattle(route.formations().get(boss),features).enemies().stream()
                        .filter(unit -> unit.id().equals("foe_"+boss)).findFirst().orElseThrow();
                for (int i=0;i<percentages.size();i++) {
                    var scaled = CoopBossRaid.scale(solo,boss,i+1);
                    check(scaled.hp() == Math.round(solo.hp()*percentages.get(i)/100.0)
                            && scaled.stats().maxHp() == scaled.hp(), "incorrect raid HP "+boss+" "+tier+" "+(i+1));
                }
                var layout = route.layout();
                var veins = new DustVeins(layout, tier.getKey());
                var unique = new java.util.HashSet<>();
                var exits = layout.exitsByRoom();
                var reachable = new java.util.HashSet<String>();
                var pending = new java.util.ArrayDeque<String>();
                pending.add(layout.entry());
                while (!pending.isEmpty()) {
                    String room = pending.removeFirst();
                    if (reachable.add(room)) pending.addAll(exits.get(room).values());
                }
                int[] carried = new int[8];
                for (String room : reachable) {
                    for (var vein : veins.view(room,null)) {
                        Object id = vein.get("id");
                        check(unique.add(id),vein);
                        for (int hit=0;hit<DustVeins.STRIKES-1;hit++)
                            check(veins.accept(veins.strike(room,id))==0,"premature payout");
                        var winner = veins.strike(room,id);
                        var concurrent = veins.strike(room,id);
                        int carrier = unique.size()%carried.length;
                        carried[carrier] += veins.accept(winner);
                        try {
                            veins.accept(concurrent);
                            throw new AssertionError("stale strike paid twice");
                        } catch (IllegalStateException expected) {
                            check(veins.strike(room,id)==null,"exhausted vein reopened");
                        }
                    }
                }
                check(java.util.Arrays.stream(carried).sum()==tier.getValue(),"group Dust cap");
                System.out.println("DRAIN "+boss+" "+tier.getKey()+" veins="+unique.size()+" LD="+tier.getValue());
                check(unique.size() * DustVeins.YIELD == tier.getValue() && veins.budget == tier.getValue(),
                        boss + " " + tier + " reachable veins=" + unique.size());
            }
        }
        System.out.println("DUST BUDGET PASS all four routes, all four tiers and distinct reachable veins");
        for (boolean ambush : List.of(false, true)) {
            int seed = 1;
            int salt = 0x44555354 ^ (DustVeins.PREFIX + "1").hashCode();
            while ((new lunadust.rules.CommandRandom(seed ^ salt, 1).below(100) < 25) != ambush) seed++;
            new OssuaryDungeonTest(root, seed, CantoExpeditions.STILLED, 3).dustVein(ambush);
        }
    }

    private record Trip(String ending, int deaths, int ambushes, Map<String, Object> trace) {}

    private boolean over() { return "complete".equals(view.get("type")); }

    private void battle() {
        for (int turn = 0; "combat".equals(view.get("type")); turn++) {
            check(turn < 500, "Unfinished fight");
            for (Object foe : (List<?>) view.get("combatants")) {
                if (("foe_" + MoonwatchDungeon.BOSS).equals(((Map<?, ?>) foe).get("id"))) bossHp = ((Number) ((Map<?, ?>) foe).get("max_hp")).intValue();
            }
            send(ExpeditionSimulator.fight(ExpeditionSimulator.Agent.COMPETENT, view, sessions, "test", revision));
        }
    }

    private void clear() {
        if (!over() && "encounter".equals(expedition().get("feature"))) {
            send(Map.of("type", "approach", "member_id", member(), "initiative", "party"));
            battle();
        }
        if (!over() && ((Number) view.get("light")).intValue() < 50 && ((List<?>) expedition().get("actions")).contains("use_oil"))
            send(Map.of("type", "use_oil"));
    }

    /** Plays to the objective and the exit. {@code explore}: first enters the nearest unseen rooms until 14 are known. */
    private Trip tour(String route, boolean explore, String tier, boolean outbreak) {
        pinnedVariant = 0;
        mining = true;
        sessions.outbreak(outbreak);
        send(Map.of("type", "start_run", "scenario_id", route, "tier", tier, "party_ids", roster));
        var seen = new java.util.HashSet<>(List.of(room()));
        var targets = new java.util.ArrayDeque<>(sessions.simulationTargets("test"));
        int ambushes = 0;
        for (int step = 0; ; step++) {
            check(step < 200, "Lost in " + route);
            clear();
            if (over()) break;
            String from = room();
            if (from.equals(targets.peekFirst())) {
                targets.removeFirst();
                if (targets.isEmpty()) {
                    send(Map.of("type", "extract"));
                    break;
                }
            }
            String exit = explore && targets.size() == 2 && seen.size() < 14 ? sessions.simulationStep("test", null) : null;
            if (exit == null) exit = sessions.simulationStep("test", targets.getFirst());
            int light = ((Number) view.get("light")).intValue();
            send(moveCommand(exit));
            if (over()) break; // Hunger can end a run on the road.
            if ("combat".equals(view.get("type"))) {
                check(outbreak && !tier.equals("easy"), "A patrol without an outbreak, or on Easy");
                ambushes++;
                battle();
                if (over()) break;
                if (room().equals(from)) continue; // Driven back. The room is known now, so the next try is quiet.
                check(seen.add(room()), "A patrol in a room the party already knew");
            } else {
                seen.add(room());
                check(((Number) view.get("light")).intValue() == Math.max(0, light - (outbreak ? 5 : 4)), view);
            }
        }
        if ("full_extraction".equals(view.get("ending"))) check(sessions.bossAt("test") != null, "The boss kill has no time");
        var receipt = (Map<?, ?>) view.get("settlement");
        return new Trip((String) view.get("ending"), ((List<?>) receipt.get("deaths")).size(), ambushes, traces.getLast());
    }

    private static final List<String> BOSSES = List.of(OssuaryDungeon.BOSS, MoonwatchDungeon.BOSS, RiptideDungeon.BOSS, TidewardenDungeon.BOSS);

    /** #521: the foes grow with the tier from layout 14 on. A run recorded on layout 13 meets the foes it had. */
    private static void checkTiers(Path root) throws Exception {
        var before = CantoExpeditions.load(root, CantoExpeditions.EXPLORE_AND_FIGHT);
        var after = CantoExpeditions.load(root, CantoExpeditions.BOSS_TIERS);
        for (String boss : BOSSES) {
            double last = 0;
            for (String tier : ExpeditionContent.TIERS) {
                int foes = 0;
                for (int seed = 1; seed <= 400; seed++) {
                    var old = before.route(boss, tier, seed, 0).formations();
                    var now = after.route(boss, tier, seed, 0).formations();
                    var patrol = now.get(OssuaryDungeon.PATROL);
                    check(old.get(OssuaryDungeon.PATROL).equals(patrol.subList(0, 1)) && old.get(boss).equals(now.get(boss)), now);
                    check(patrol.size() <= 3 && now.equals(after.route(boss, tier, seed, 0).formations()), now);
                    foes += patrol.size();
                }
                check(foes / 400.0 >= last, boss + " " + tier + " has smaller patrols than the tier below");
                last = foes / 400.0;
            }
        }
        for (String tier : ExpeditionContent.TIERS) {
            int authored = bossHp(root, CantoExpeditions.EXPLORE_AND_FIGHT, tier);
            check(authored == bossHp(root, CantoExpeditions.EXPLORE_AND_FIGHT, "easy"), "Layout 13 keeps the authored boss");
            int percent = 100 + 10 * ExpeditionContent.TIERS.indexOf(tier);
            check(bossHp(root, CantoExpeditions.BOSS_TIERS, tier) == (authored * percent + 50) / 100, "Boss HP at " + tier);
        }
        System.out.println("TIERS PASS patrol sizes, boss HP and the foes of older runs");
    }

    /** #519: a solo crew that stills the Tidewarden finishes the run like one that killed it. */
    private static void checkStilled(Path root) throws Exception {
        for (int seed = 1; ; seed++) {
            check(seed <= 40, "No stilled Tidewarden in 40 runs");
            var test = new OssuaryDungeonTest(root, seed, CantoExpeditions.STILLED, 5);
            var trip = test.tour(TidewardenDungeon.BOSS, false, "medium", false);
            var winners = test.sessions.journeys("test").stream().filter(hero -> !hero.boss().isEmpty()).toList();
            if (winners.isEmpty() || !winners.getFirst().stilled()) continue;
            check(winners.stream().allMatch(CharacterJourney::stilled) && trip.ending().equals("full_extraction"), trip);
            var older = new OssuaryDungeonTest(root, seed, CantoExpeditions.BOSS_TIERS, 5);
            older.tour(TidewardenDungeon.BOSS, false, "medium", false);
            check(older.sessions.journeys("test").stream().noneMatch(CharacterJourney::stilled), "Layout 14 has no stilled ending");
            System.out.println("STILLED PASS solo run, same exit, layout 14 unchanged, seed " + seed);
            return;
        }
    }

    /** The Moonwatch boss as the party first sees it. */
    private static int bossHp(Path root, int version, String tier) throws Exception {
        for (int seed = 1; ; seed++) {
            var test = new OssuaryDungeonTest(root, seed, version, 6);
            if (test.tour(MoonwatchDungeon.BOSS, false, tier, false).trace() != null && test.bossHp > 0) return test.bossHp;
        }
    }

    private int bossHp;

    /** Same seed and same region state give the same run. tour() itself checks the light and the patrol rules. */
    private static void checkOutbreak(Path root) throws Exception {
        for (String route : BOSSES) {
            int patrols = 0;
            for (int seed = 1; seed <= 8; seed++) for (boolean outbreak : List.of(false, true)) {
                var first = new OssuaryDungeonTest(root, seed, CantoExpeditions.STILLED, 5).tour(route, true, "medium", outbreak);
                var again = new OssuaryDungeonTest(root, seed, CantoExpeditions.STILLED, 5).tour(route, true, "medium", outbreak);
                check(first.equals(again), "Outbreak run is not deterministic, seed " + seed + " " + route);
                patrols += first.ambushes();
                new OssuaryDungeonTest(root, seed, CantoExpeditions.STILLED, 3).tour(route, true, "easy", outbreak);
            }
            check(patrols > 0, "No patrol in eight outbreak runs of " + route);
            System.out.println("OUTBREAK PASS " + route + " light, new-room patrols and determinism, patrols=" + patrols);
        }
    }

    private static void outbreakStudy(Path root, int runs) throws Exception {
        var levels = Map.of("easy", 3, "medium", 5, "hard", 8, "hell", 10);
        for (String route : BOSSES) for (boolean explore : List.of(false, true)) for (String tier : ExpeditionContent.TIERS)
            for (boolean outbreak : List.of(false, true)) {
                var trips = java.util.stream.IntStream.rangeClosed(1, runs).parallel().mapToObj(seed -> {
                    try {
                        return new OssuaryDungeonTest(root, seed, CantoExpeditions.STILLED, levels.get(tier))
                                .tour(route, explore, tier, outbreak);
                    } catch (Exception failed) {
                        throw new IllegalStateException("seed " + seed + " " + tier, failed);
                    }
                }).toList();
                double all = trips.size() / 100.0;
                System.out.printf(java.util.Locale.ROOT, "OUTBREAK %s %s %s %s runs=%d full=%.1f%% wipe=%.1f%% with_death=%.1f%% patrols/run=%.2f%n",
                        route, explore ? "explore" : "direct", tier, outbreak ? "on " : "off", trips.size(),
                        trips.stream().filter(t -> t.ending().equals("full_extraction")).count() / all,
                        trips.stream().filter(t -> t.ending().equals("party_wipe")).count() / all,
                        trips.stream().filter(t -> t.deaths() > 0).count() / all,
                        trips.stream().mapToInt(Trip::ambushes).average().orElse(0));
            }
    }

    private void dustVein(boolean ambush) {
        pinnedVariant = 0;
        mining = true;
        send(Map.of("type", "start_run", "scenario_id", OssuaryDungeon.BOSS, "tier", "easy", "party_ids", roster));
        var mine = Map.of("type", "mine", "deposit_id", DustVeins.PREFIX + "1");
        reject(mine, "invalid_command");
        move("east", "a2");
        move("east", "h1");
        move("west", "w1");
        move("east", "w2");
        move("north", "p2");
        move("east", "p3");
        check("treasure".equals(expedition().get("feature")), view);
        check(expedition().get("dust_budget").equals(10) && strikes() == 0, view);
        for (int hit = 1; hit <= DustVeins.STRIKES; hit++) {
            int light = ((Number) view.get("light")).intValue();
            send(mine);
            check(((Number) view.get("light")).intValue() == Math.max(0, light - 2), "Each strike spends two light");
            if (hit == 4 && ambush) {
                check("combat".equals(view.get("type")), view);
                for (int turn = 0; "combat".equals(view.get("type")); turn++) {
                    check(turn < 300, "Unfinished mining ambush");
                    send(ExpeditionSimulator.fight(ExpeditionSimulator.Agent.COMPETENT, view, sessions, "test", revision));
                }
            }
            check(strikes() == hit && expedition().get("dust_carried").equals(hit == DustVeins.STRIKES ? 2 : 0), view);
        }
        reject(mine, "invalid_command");
        check("treasure".equals(expedition().get("feature")), "Mining preserves the original room loot");
        if (ambush) {
            send(Map.of("type", "desperate_retreat"));
            check(((Map<?, ?>) view.get("settlement")).get("dust_awarded").equals(0), view);
        } else {
            move("west", "p2");
            move("west", "w2");
            move("east", "w3");
            move("east", "h1");
            move("south", "l1");
            move("east", "l2");
            move("east", "l3");
            move("east", "b1");
            int before = revision;
            long startMs = time.get();
            fight();
            long elapsedMs = time.get()-startMs;
            int turns = revision-before-1;
            move("east", "b2");
            move("east", "x1");
            move("east", "h1_flood");
            move("east", "x2");
            send(Map.of("type", "extract"));
            var receipt = (Map<?, ?>) view.get("settlement");
            System.out.println("BALANCE solo size=1 actions="+turns+" simulated_seconds="+(elapsedMs/1000)+" deaths="+((List<?>)receipt.get("deaths")).size());
            check("full_extraction".equals(view.get("ending")) && receipt.get("dust_awarded").equals(2)
                    && ((Number) receipt.get("gold_awarded")).longValue() >= 100, view);
        }
        System.out.println("DUST VEIN PASS " + (ambush ? "ambush, resume and no retreat payout" : "eight strikes and full extraction reward"));
    }

    private int strikes() {
        var veins = (List<?>) expedition().get("dust_veins");
        return ((Number) ((Map<?, ?>) veins.getFirst()).get("strikes")).intValue();
    }

    private void sideRooms() {
        start();
        move("west", "w1");
        move("east", "w2");
        send(Map.of("type", "move", "exit_id", "north"));
        check(room().equals("p2"), view);
        move("east", "p3");
        move("west", "p2");
        send(Map.of("type", "move", "exit_id", "west"));
        check(room().equals("w2"), view);
        reject(Map.of("type", "move", "exit_id", "east"), "ossuary_route_locked");
        move("east", "w3");
        move("east", "h1");
        check(((Number) expedition().get("ossuary_seals")).intValue() == 1, view);
    }

    private void secondCamp() {
        start();
        wings(false);
        move("south", "l1");
        move("east", "l2");
        move("east", "l3");
        move("south", "c2");
        send(Map.of("type", "extract"));
        check("partial_extraction".equals(view.get("ending")), view);
    }

    private void move(String direction, String next) {
        if ("encounter".equals(expedition().get("feature"))) fight();
        operations();
        send(moveCommand(door(direction)));
        while (!room().equals(next) && (room().equals("gallery") || room().startsWith("gen_"))) {
            send(moveCommand((String) ((List<?>) view.get("exits")).getFirst()));
        }
        check(room().equals(next), view);
    }

    private String door(String direction) {
        if (!(expedition().get("ossuary_shift") instanceof Number shift)) return direction;
        int phase = shift.intValue();
        if (room().equals("h1")) {
            var sockets = List.of("west", "east", "north", "south");
            return sockets.get(Math.floorMod(sockets.indexOf(direction) - phase, sockets.size()));
        }
        if (room().equals("l3") && phase % 2 == 1) return direction.equals("east") ? "south" : "east";
        return direction;
    }

    private Map<String, Object> moveCommand(String direction) {
        Object shift = expedition().get("ossuary_shift");
        return shift == null ? Map.of("type", "move", "exit_id", direction)
                : Map.of("type", "move", "exit_id", direction, "ossuary_shift", shift);
    }

    private void fight() {
        String encounter = room();
        send(Map.of("type", "approach", "member_id", member(), "initiative", "party"));
        for (int turn = 0; "combat".equals(view.get("type")); turn++) {
            check(turn < 500, "Unfinished fight at " + encounter);
            if (mining && encounter.equals("b1")) time.addAndGet(5000);
            send(ExpeditionSimulator.fight(ExpeditionSimulator.Agent.COMPETENT, view, sessions, "test", revision));
        }
        check("exploration".equals(view.get("type")) && room().equals(encounter)
                && !"encounter".equals(expedition().get("feature")), view);
    }

    private void operations() {
        while (expedition().get("ossuary_station") instanceof Map<?, ?> station) {
            check(Boolean.FALSE.equals(station.get("started")), station);
            send(stationCommand(station));
            int count = station.containsKey("total") ? ((Number) station.get("total")).intValue() : 1;
            for (int beat = 0; beat < count; beat++) {
                var current = (Map<?, ?>) expedition().get("ossuary_station");
                check(Boolean.TRUE.equals(current.get("started")), view);
                var work = stationCommand(current);
                long duration = ((Number) current.get("remaining_ms")).longValue();
                time.addAndGet(duration - 1);
                reject(work, "ossuary_operation_in_progress");
                time.incrementAndGet();
                if (expedition().containsKey("ossuary_reinforcements")) {
                    refresh();
                    if (Boolean.TRUE.equals(expedition().get("ossuary_reinforcements"))) {
                        fight();
                        work = stationCommand((Map<?, ?>) expedition().get("ossuary_station"));
                    }
                }
                send(work);
            }
        }
    }

    private Map<String, Object> stationCommand(Map<?, ?> station) {
        return Map.of("type", "interact", "member_id", member(), "supply_id",
                station.containsKey("input") ? station.get("input") : OssuaryDungeon.OPERATION);
    }

    private void missedCurrent() {
        start();
        move("west", "w1");
        move("east", "w2");
        var first = stationCommand((Map<?, ?>) expedition().get("ossuary_station"));
        send(first);
        reject(Map.of("type", "move", "exit_id", "north"), "ossuary_route_locked");
        time.addAndGet(OssuaryDungeon.BEAT_MS);
        send(first);
        var progressed = (Map<?, ?>) expedition().get("ossuary_station");
        check(((Number) progressed.get("beats")).intValue() == 1, progressed);
        var second = stationCommand(progressed);
        var wrong = request(first);
        check("error".equals(wrong.get("type")), wrong);
        time.addAndGet(OssuaryDungeon.BEAT_MS + OssuaryDungeon.WINDOW_MS + 1);
        send(second);
        check(((Number) ((Map<?, ?>) expedition().get("ossuary_station")).get("beats")).intValue() == 1, view);
        reject(second, "ossuary_operation_in_progress");
        time.addAndGet(OssuaryDungeon.BEAT_MS);
        send(second);
        check(((Number) ((Map<?, ?>) expedition().get("ossuary_station")).get("beats")).intValue() == 2, view);
    }

    private String room() { return String.valueOf(view.get("room_id")); }
    private Map<?, ?> expedition() { return (Map<?, ?>) view.get("expedition"); }
    private Object member() { return ((Map<?, ?>) ((List<?>) expedition().get("party")).getFirst()).get("id"); }

    private Map<String, Object> request(Map<?, ?> command) {
        var id = "step-" + requests++;
        var response = sessions.reply(Map.of("type", "command_request", "request_id", id, "session_id", "test",
                 "versions", RankedSessions.VERSIONS, "expected_revision", revision, "idempotency_key", id, "command", command),
                false, null, pinnedVariant, mining);
        check(wire.validResponse(response), response);
        return response;
    }

    private void send(Map<?, ?> command) {
        var response = request(command);
        check("command_result".equals(response.get("type")), command + " at " + (view == null ? "" : room()) + ": " + response);
        view = (Map<?, ?>) response.get("view");
        revision++;
    }

    private void reject(Map<?, ?> command, String reason) {
        var response = request(command);
        check(response.get("error") instanceof Map<?, ?> error && reason.equals(error.get("reason")), response);
    }

    private static void check(boolean condition, Object detail) {
        if (!condition) throw new AssertionError(detail);
    }
}
