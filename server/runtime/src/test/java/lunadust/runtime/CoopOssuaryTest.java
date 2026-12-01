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
        new CoopOssuaryTest(root, "easy").complete();
        new CoopOssuaryTest(root, "hell").shifts();
        new CoopOssuaryTest(root, "easy", MoonwatchDungeon.BOSS).temple();
        new CoopOssuaryTest(root, "easy", RiptideDungeon.BOSS).riptide();
        new CoopOssuaryTest(root, "easy", TidewardenDungeon.BOSS).tidewarden();
        new CoopOssuaryTest(root, "hell", OssuaryDungeon.BOSS, true).proceduralHell();
        new CoopOssuaryTest(root, "easy", OssuaryDungeon.BOSS, true).mining();
    }

    private HostedCoopExpedition embark() throws Exception {
        var leader = company(1, List.of("knight", "rogue"), List.of("knight_1", "rogue_2"));
        var peer = company(2, List.of("barber_surgeon", "dustreader"), List.of("barber_surgeon_3", "dustreader_4"));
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
        if (tier.equals("hell") || !scenario.equals(OssuaryDungeon.BOSS)) {
            var members = java.util.stream.IntStream.range(0, roster.size()).mapToObj(i ->
                    new LocalSettlement.Character(roster.get(i), roles.get(i), 1, lunadust.rules.StressMind.initial(0), 0).stored()).toList();
            authority.restoreCoop(Map.of("session", "training-" + account, "roster", members,
                    "receipt", Map.of("survivors", roster, "dust_awarded", 0), "experience", tier.equals("hell") ? 42 : 30));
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
