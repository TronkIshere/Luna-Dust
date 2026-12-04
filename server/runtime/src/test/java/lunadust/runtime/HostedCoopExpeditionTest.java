package lunadust.runtime;

import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import lunadust.rules.DungeonGenerator;
import lunadust.rules.ExpeditionConsequences;
import lunadust.rules.Exploration;

public final class HostedCoopExpeditionTest {
    private static final long FIRST = 11;
    private static final long SECOND = 12;
    private static final int SEED = 417;
    private static final List<String> ROSTER = List.of("knight_1", "rogue_2");
    private static final Instant OPENING = Instant.parse("2026-11-27T15:00:00Z");
    private record Send(long account, Map<String, Object> action) {}
    private record Route(String room, List<String> exits) {}

    public static void main(String[] args) throws Exception {
        var content = HostedAuthority.Content.load(Path.of(args[0]));
        var expedition = hosted(content);
        var replay = new ArrayList<Send>();
        for (String exit : pathToEncounter(content)) {
            for (long account : List.of(FIRST, SECOND)) send(expedition, new Send(account, Map.of("type", "move", "exit_id", exit)), replay);
        }
        var battle = send(expedition, new Send(FIRST, Map.of("type", "approach", "member_id", ROSTER.getFirst(), "initiative", "party")), replay).opened();
        check(battle != null && battle.frozenActors().size() == 4 && battle.window() != null, "production authority freezes four actors at the shared trigger");
        var window = battle.window();
        var owner = window.owner();
        var spectator = owner == FIRST ? SECOND : FIRST;
        check(window.deadline().equals(OPENING.plusSeconds(30)), "first deadline is pinned to the accepted trigger");
        check(((List<?>) expedition.view(spectator).get("controlled_ids")).stream().allMatch(id -> id.toString().startsWith(spectator + ":")),
                "each participant sees only their controlled IDs");
        var wrong = expedition.decide(spectator, battle.id(), window.decision(), Map.of("type", "pass_turn"), () -> OPENING.plusSeconds(1));
        check(wrong.outcome().equals("wrong_account") && expedition.view(owner).get("decision_id").equals(window.decision()),
                "a peer's manual command cannot advance another account's decision");
        var timed = expedition.expire(battle.id(), window.decision(), window::deadline);
        check(timed.outcome().equals("applied") && timed.source().equals("timeout") && timed.encounter().window() != null,
                "the timeout applies exactly at the server deadline");
        var next = timed.encounter().window();
        check(next.decision() == window.decision() + 1 && next.deadline().equals(window.deadline().plusSeconds(30)),
                "successive decisions receive a new 30-second window");
        var duplicate = expedition.expire(battle.id(), window.decision(), next::deadline);
        check(duplicate.outcome().equals("already_resolved") && duplicate.action().equals(timed.action()), "repeat expiry returns the recorded action");

        var rejoined = hosted(content);
        for (var entry : replay) rejoined.explore(entry.account(), entry.action(), OPENING);
        rejoined.replay(battle.id(), window.decision(), timed.source(), timed.action(), timed.decidedAt(), next.deadline());
        check(rejoined.view(FIRST).equals(expedition.view(FIRST)) && rejoined.view(SECOND).equals(expedition.view(SECOND)),
                "cold replay rebuilds both views and the exact live deadline from recorded actions");
        var late = rejoined.decide(next.owner(), battle.id(), next.decision(), Map.of("type", "pass_turn"), next::deadline);
        check(late.outcome().equals("applied") && late.source().equals("timeout"), "a manual request arriving at the deadline applies the fallback");
        var keptGear = "account:11:knight_1.weapon";
        var full = new java.util.HashMap<String, Object>(Map.of("secured_loot", List.of("watch_relic", keptGear),
                "forfeited_loot", List.of(), "returned_pack", List.of(Map.of("id", keptGear, "kind", "found_loot"),
                        Map.of("id", "ration", "kind", "supply"))));
        FallenGear.removeCargoFromOrdinaryLoot(full, java.util.Set.of(keptGear));
        check(full.get("secured_loot").equals(List.of("watch_relic"))
                        && full.get("returned_pack").equals(List.of(Map.of("id", "ration", "kind", "supply"))),
                "a full extraction retains ordinary loot and supplies without duplicating recovered gear into either");
        full.put("survivors", List.of());
        full.put("dust_awarded", 24);
        var company = new HostedAuthority(content, () -> SEED);
        company.restoreCoop(Map.of("session", "full-extraction-fixture", "receipt", full, "roster", List.of(), "experience", 0));
        company.restoreRecoveredGear(SECOND, Map.of("id", keptGear, "template", "knight_sword", "kind", "WEAPON"));
        var inventory = company.tradeCompany(SECOND).inventory();
        check(inventory.gear().containsKey(keptGear) && !inventory.supplies().containsKey(keptGear)
                        && inventory.supplies().get("watch_relic") == 1,
                "company replay after full extraction grants the transferred instance to gear exactly once");
        verifyDeferredReceipt();
        var fullExit = Exploration.Ending.FULL_EXTRACTION;
        check(ExpeditionReward.gold(fullExit, false, 2, false) == 116
                && ExpeditionReward.gold(fullExit, true, 1, false) == 158, "Extraction and quest rewards pay gold");
        check(ExpeditionReward.gold(Exploration.Ending.PARTIAL_EXTRACTION, false, 0, false) == 0
                && ExpeditionReward.gold(Exploration.Ending.PARTY_WIPE, false, 3, true) == 0,
                "Empty partial extraction and wipe pay no gold");
        verifyDust(content);
    }

    private static void verifyDust(HostedAuthority.Content content) throws Exception {
        var run = hosted(content);
        var layout = content.expedition().generator().generate(SEED, true, true);
        String exit = layout.exitsByRoom().get(layout.entry()).entrySet().stream()
                .filter(entry -> entry.getValue().equals("room-1")).findFirst().orElseThrow().getKey();
        for (long account : List.of(FIRST, SECOND)) run.explore(account, Map.of("type", "move", "exit_id", exit), OPENING);
        var mine = Map.of("type", "mine", "deposit_id", DustVeins.PREFIX + "1");
        for (int i = 0; i < DustVeins.STRIKES; i++) run.explore(i % 2 == 0 ? FIRST : SECOND, mine, OPENING);
        var first = (Map<?, ?>) ((Map<?, ?>) run.view(FIRST, OPENING).get("view")).get("expedition");
        var second = (Map<?, ?>) ((Map<?, ?>) run.view(SECOND, OPENING).get("view")).get("expedition");
        check(first.get("dust_budget").equals(10) && first.get("dust_carried").equals(0)
                        && second.get("dust_carried").equals(2) && first.get("dust_veins").equals(second.get("dust_veins")),
                "Co-op shares the finite vein and credits its two Dust to the final miner");
        try {
            run.explore(FIRST, mine, OPENING);
            throw new AssertionError("A companion cannot collect a completed vein twice");
        } catch (HostedCoopExpedition.Refused expected) {
            check(expected.getMessage().equals("invalid_command"), "A completed co-op vein rejects further strikes");
        }
    }

    private static void verifyDeferredReceipt() {
        var blade = new ExpeditionConsequences.Gear("blade", "knight_sword", ExpeditionConsequences.GearKind.WEAPON);
        var coat = new ExpeditionConsequences.Gear("coat", "knight_mail", ExpeditionConsequences.GearKind.ARMOR);
        var dead = new ExpeditionConsequences.Member("knight_1", "Knight", "knight", "Knight's record", List.of(blade, coat));
        var alive = new ExpeditionConsequences.Member("rogue_2", "Rogue", "rogue", "Rogue's record", List.of());
        var run = ExpeditionConsequences.embark("deferred-fixture", List.of(dead, alive));
        run = ExpeditionConsequences.recordDeath(run, dead.id(), "combat", "room-2", "battle-1");
        run = ExpeditionConsequences.recordVictory(run, "battle-1");
        run = ExpeditionConsequences.recover(run, "room-2", alive.id(), blade.id(), List.of()).run();
        var receipt = Map.<String, Object>of("burns", List.of(
                Map.of("source", "fallen", "member_id", dead.id(), "item_id", blade.id()),
                Map.of("source", "fallen", "member_id", dead.id(), "item_id", coat.id())));
        var snapshot = new ExpeditionSessions.Snapshot(null, null, Map.of(), 0, run, receipt);
        var deferred = FallenGear.deferredIds(snapshot);
        check(deferred.equals(java.util.Set.of(coat.id())), "an already recovered but discarded item has no second recovery window");
        var settlement = new LocalSettlement(null);
        try {
            var completeReceipt = new java.util.HashMap<>(receipt);
            completeReceipt.put("dust_awarded", 0);
            settlement.settle("deferred-fixture", completeReceipt, null, 0, deferred);
            var history = (Map<?, ?>) ((List<?>) settlement.sanctuary(java.util.Set.of()).get("settlements")).getFirst();
            check(((List<?>) history.get("burns")).equals(List.of(Map.of("source", "fallen", "member_id", dead.id(), "item_id", blade.id()))),
                    "Sanctuary history reports the discarded burn and leaves the untouched corpse gear pending");
        } catch (java.io.IOException unexpected) {
            throw new AssertionError(unexpected);
        }
    }

    private static HostedCoopExpedition hosted(HostedAuthority.Content content) throws Exception {
        var first = new HostedCoopExpedition.Company(FIRST, new HostedAuthority(content, () -> SEED), ROSTER);
        var second = new HostedCoopExpedition.Company(SECOND, new HostedAuthority(content, () -> SEED), ROSTER);
        return new HostedCoopExpedition("co-op-fixture", first, second, "expedition", "easy", SEED, null);
    }

    private static HostedCoopExpedition.Movement send(HostedCoopExpedition expedition, Send move, List<Send> replay) {
        var receipt = expedition.explore(move.account(), move.action(), OPENING);
        replay.add(move);
        return receipt;
    }

    private static List<String> pathToEncounter(HostedAuthority.Content content) {
        var layout = content.expedition().generator().generate(SEED, true, true);
        var features = content.expedition().features(layout, SEED);
        var frontier = new ArrayDeque<Route>();
        var seen = new HashSet<String>();
        frontier.add(new Route(layout.entry(), List.of()));
        while (!frontier.isEmpty()) {
            var current = frontier.removeFirst();
            if (!seen.add(current.room())) continue;
            if (features.get(current.room()) instanceof Exploration.Encounter) return current.exits();
            if (features.get(current.room()) instanceof Exploration.Trap) continue;
            layout.rooms().get(current.room()).exits().entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(edge -> {
                if (layout.rooms().get(edge.getValue()).kind() == DungeonGenerator.Kind.HIDDEN) return;
                var next = new ArrayList<>(current.exits());
                next.add(edge.getKey().exitId());
                frontier.addLast(new Route(edge.getValue(), List.copyOf(next)));
            });
        }
        throw new AssertionError("Fixture layout did not contain a reachable encounter");
    }

    private static void check(boolean condition, String caption) {
        if (!condition) throw new AssertionError(caption);
        System.out.println("PASS " + caption);
    }
}
