package lunadust.runtime;

import lunadust.content.ContentJson;
import lunadust.rules.RankedBattle;
import lunadust.rules.StressMind;
import lunadust.wire.WireContract;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** #235: difficulty tiers, experience by tier, level-based willingness, fear lines and the weekly recruit pool. */
public final class TierTest {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        var wire = new WireContract(root.resolve("contracts/wire/schema.json"));
        var definitions = RankedEncounterContent.load(root);
        var content = ExpeditionContent.load(root, definitions);
        var ranked = new RankedSessions(definitions, wire, () -> 11, ignored -> {});

        experience();
        willingness(content);
        scaling(content, ranked);
        embark(root, content, ranked, wire);
        recruits(content, ranked, wire);
        System.out.println("PASS difficulty tiers, experience, willingness, fear lines and weekly recruits");
    }

    private static void experience() {
        var recruit = new LocalSettlement.Character("knight_1", "knight", 7, StressMind.initial(0), 0);
        require(recruit.level() == 1 && recruit.xp() == 0, "A recruit starts at level 1");
        require(recruit.gain(1).level() == 1 && recruit.gain(1).xp() == 1, "Easy grants 1 experience");
        var medium = recruit.gain(2);
        require(medium.level() == 2 && medium.xp() == 0, "Level 1 needs 2 experience");
        var hard = medium.gain(3);
        require(hard.level() == 2 && hard.xp() == 3, "Level 2 needs 4 experience");
        var veteran = recruit;
        for (int i = 0; i < 40; i++) veteran = veteran.gain(3);
        require(veteran.level() == LocalSettlement.MAX_LEVEL && veteran.xp() == 0
                && LocalSettlement.Character.toNext(veteran.level()) == 0, "Experience stops at the level 10 cap");
        int total = 0;
        for (int level = 1; level < LocalSettlement.MAX_LEVEL; level++) total += LocalSettlement.Character.toNext(level);
        require(total == 90, "Levels 1 to 10 take 90 experience");
        var stored = LocalSettlement.Character.parse(ContentJson.read(ContentJson.write(hard.stored())));
        require(stored.equals(hard), "Level and experience survive a save");
        var legacy = new java.util.TreeMap<String, Object>(recruit.stored());
        legacy.remove("level");
        legacy.remove("xp");
        require(LocalSettlement.Character.parse(ContentJson.read(ContentJson.write(legacy))).level() == 1,
                "A save from before #235 opens at level 1");
        for (var invalid : List.of(Map.of("level", 0L), Map.of("level", 11L), Map.of("xp", -1L), Map.of("level", 2L, "xp", 4L))) {
            var row = new java.util.TreeMap<String, Object>(recruit.stored());
            row.putAll(invalid);
            expectIllegal(() -> LocalSettlement.Character.parse(ContentJson.read(ContentJson.write(row))),
                    "A stored level or experience out of range is rejected: " + invalid);
        }
    }

    private static void willingness(ExpeditionContent content) {
        var expected = Map.of(
                1, List.of("WILLING", "AFRAID", "REFUSES", "REFUSES"),
                3, List.of("WILLING", "AFRAID", "REFUSES", "REFUSES"),
                4, List.of("WILLING", "WILLING", "WILLING", "AFRAID"),
                6, List.of("WILLING", "WILLING", "WILLING", "AFRAID"),
                7, List.of("REFUSES", "WILLING", "WILLING", "WILLING"),
                9, List.of("REFUSES", "WILLING", "WILLING", "WILLING"),
                10, List.of("REFUSES", "REFUSES", "WILLING", "WILLING"));
        expected.forEach((level, answers) -> {
            for (int i = 0; i < ExpeditionContent.TIERS.size(); i++) {
                var tier = content.tier(ExpeditionContent.TIERS.get(i));
                require(tier.willingness(level).name().equals(answers.get(i)),
                        "Level " + level + " on " + tier.id() + " is " + answers.get(i));
            }
        });
        require(content.tier("hard").refusal(1).equals("member_afraid") && content.tier("easy").refusal(7).equals("member_proud")
                && content.tier("medium").refusal(10).equals("member_proud"), "Refusals name fear or pride");
        require(content.tier(null).id().equals("easy"), "An omitted tier is Easy");
        require(List.of(1, 2, 3, 3).equals(ExpeditionContent.TIERS.stream().map(id -> content.tier(id).xp()).toList()),
                "Experience is +1, +2, +3 by difficulty");
    }

    private static void scaling(ExpeditionContent content, RankedSessions ranked) {
        var easy = content.enemies("watch_post", content.tier("easy"));
        var hell = content.enemies("watch_post", content.tier("hell"));
        require(easy.equals(content.encounters().get("watch_post")) && hell.size() > easy.size() && hell.containsAll(easy),
                "Higher tiers add enemy types to the same region roster");
        var party = ranked.prepare(List.of("knight"), 3).features();
        var base = ranked.prepareBattle(easy, party).enemies().getFirst();
        var tier = content.tier("hard");
        var scaled = ranked.prepareBattle(content.enemies("watch_post", tier), party, tier.enemyLevel(), tier.damageBonus(),
                tier.hpBonus())
                .enemies().getFirst();
        require(scaled.hp() == base.hp() + 2 * (tier.enemyLevel() - 1) + tier.hpBonus()
                && scaled.weaponMax() == base.weaponMax() + tier.damageBonus(), "A tier raises enemy level, HP and damage");
        var leveled = ranked.prepare(List.of("knight"), List.of("knight_1"), List.of(5), List.of(4)).units().getFirst();
        var fresh = ranked.prepare(List.of("knight"), List.of("knight_1"), List.of(5), List.of(1)).units().getFirst();
        require(leveled.stats().level() == 4 && leveled.stats().maxHp() > fresh.stats().maxHp(),
                "Character level reaches combat");
        for (int i = 1; i < ExpeditionContent.TIERS.size(); i++) {
            var lower = content.tier(ExpeditionContent.TIERS.get(i - 1));
            var higher = content.tier(ExpeditionContent.TIERS.get(i));
            require(higher.damageBonus() >= lower.damageBonus() && higher.hpBonus() + 2 * higher.enemyLevel()
                    > lower.hpBonus() + 2 * lower.enemyLevel(), "Enemy HP and damage rise with each tier");
        }

        // Random formations (owner, #239): 1 to 4 enemies, within 4 ranks, repeats get their own IDs, elite fights run larger.
        var counts = new int[5];
        double normal = 0;
        double elite = 0;
        for (int seed = 1; seed <= 400; seed++) {
            var drawn = content.formation("watch_post", content.tier("medium"), new lunadust.rules.CommandRandom(seed, 1));
            require(drawn.equals(content.formation("watch_post", content.tier("medium"), new lunadust.rules.CommandRandom(seed, 1))),
                    "A formation is deterministic for its seed");
            require(!drawn.isEmpty() && drawn.size() <= 4 && content.enemies("watch_post", content.tier("medium")).containsAll(drawn)
                    && drawn.stream().mapToInt(id -> content.sizes().get(id)).sum() <= 4, "A formation fits 1-4 enemies in 4 ranks");
            counts[drawn.size()]++;
            normal += drawn.size();
            elite += content.formation("bone_watch", content.tier("medium"), new lunadust.rules.CommandRandom(seed, 1)).size();
            var units = ranked.prepareBattle(drawn, party).enemies().stream().map(RankedBattle.Unit::id).toList();
            require(units.stream().distinct().count() == units.size(), "Repeated enemy types get distinct combat IDs");
        }
        require(counts[1] > 0 && counts[2] > 0 && counts[3] > 0 && counts[4] > 0, "Every size from 1 to 4 occurs");
        require(elite > normal, "Elite fights draw more enemies");
    }

    private static void embark(Path root, ExpeditionContent content, RankedSessions ranked, WireContract wire) throws Exception {
        var traces = new ArrayList<Map<String, Object>>();
        var company = LocalSettlement.replaying(List.of(member("knight_1", "knight", 1), member("rogue_2", "rogue", 7),
                member("dustreader_3", "dustreader", 10)));
        var sessions = new ExpeditionSessions(content, ranked, wire, () -> new WorldModifier("test", 1, 4), () -> 11,
                traces::add, company);
        refuse(sessions, "a", List.of("knight_1"), "hard", "member_afraid");
        refuse(sessions, "b", List.of("knight_1"), "hell", "member_afraid");
        refuse(sessions, "c", List.of("rogue_2"), "easy", "member_proud");
        refuse(sessions, "d", List.of("rogue_2"), null, "member_proud");
        refuse(sessions, "e", List.of("dustreader_3"), "medium", "member_proud");
        refuse(sessions, "f", List.of("knight_1", "dustreader_3"), "hard", "member_afraid");

        var started = sessions.reply(request("fear", 0, Map.of("type", "start_run", "scenario_id", "expedition",
                "party_ids", List.of("knight_1", "rogue_2"), "tier", "medium")));
        var events = rows(started.get("events"));
        require(wire.validResponse(started) && "command_result".equals(started.get("type"))
                && events.stream().filter(event -> "fear_spoken".equals(event.get("type"))).map(event -> event.get("member_id"))
                .toList().equals(List.of("knight_1")), "Only the frightened member speaks on Medium, and the party embarks");
        var retreat = sessions.reply(request("fear", 1, Map.of("type", "desperate_retreat")));
        require("command_result".equals(retreat.get("type")), "The Medium run can end");
        var hub = map(sessions.reply(Map.of("type", "query_request", "request_id", "hub", "session_id", "sanctuary",
                "versions", RankedSessions.VERSIONS, "query", Map.of("type", "get_sanctuary"))).get("view"));
        var knight = rows(hub.get("roster")).stream().filter(row -> "knight_1".equals(row.get("id"))).findFirst().orElseThrow();
        require(((Number) knight.get("level")).intValue() == 2 && ((Number) knight.get("xp")).intValue() == 0
                && "willing".equals(map(knight.get("willingness")).get("easy")),
                "A Medium survivor gains 2 experience and the Sanctuary projects the new level");
        require(rows(hub.get("tiers")).size() == 4, "The Sanctuary lists every tier with its experience");

        var log = Files.createTempFile("tier-trace", ".json");
        try {
            Files.writeString(log, ContentJson.write(traces.getLast()));
            ExpeditionSessions.replay(root, log);
        } finally {
            Files.deleteIfExists(log);
        }
    }

    private static void recruits(ExpeditionContent content, RankedSessions ranked, WireContract wire) throws Exception {
        var sessions = new ExpeditionSessions(content, ranked, wire, () -> new WorldModifier("test", 1, 4), () -> 11,
                ignored -> {}, new LocalSettlement(null));
        var hub = hub(sessions);
        var offers = rows(hub.get("recruits"));
        require(offers.size() == LocalSettlement.RECRUITS_PER_WEEK && offers.stream().allMatch(offer ->
                LocalSettlement.CLASSES.contains(offer.get("role"))), "Each Week offers four Wayfarers of the prototype classes");
        var dismissed = hubCommand(sessions, Map.of("type", "dismiss", "recruit_id", offers.getFirst().get("id")));
        require("command_result".equals(dismissed.get("type")) && rows(map(dismissed.get("view")).get("recruits")).size() == 3
                && rows(map(dismissed.get("view")).get("roster")).size() == 4, "Dismissing an offer sends the recruit away");
        require("recruit_unavailable".equals(reason(hubCommand(sessions, Map.of("type", "recruit",
                "recruit_id", offers.getFirst().get("id"))))), "A dismissed recruit cannot be hired");
        for (int i = 1; i < 4; i++) {
            require("command_result".equals(hubCommand(sessions, Map.of("type", "recruit", "recruit_id", offers.get(i).get("id")))
                    .get("type")), "Hire " + i);
        }
        require(rows(hub(sessions).get("roster")).size() == 7 && rows(hub(sessions).get("recruits")).isEmpty(),
                "Hired and dismissed offers leave the Week's pool");
        // A full roster refuses the next Week's hire; reach it through an in-memory company of eight.
        var full = new ArrayList<Object>();
        for (int i = 0; i < LocalSettlement.ROSTER_LIMIT; i++) full.add(member("knight_" + (i + 1), "knight", 1));
        var crowded = new ExpeditionSessions(content, ranked, wire, () -> new WorldModifier("test", 1, 4), () -> 11,
                ignored -> {}, LocalSettlement.replaying(full));
        var pool = rows(hub(crowded).get("recruits"));
        require(!pool.isEmpty() && "roster_full".equals(reason(hubCommand(crowded, Map.of("type", "recruit",
                "recruit_id", pool.getFirst().get("id"))))), "A full roster refuses another hire");
        require("recruit_unavailable".equals(reason(hubCommand(crowded, Map.of("type", "dismiss", "recruit_id", "wayfarer-9-9")))),
                "Dismissing an unknown offer is refused");
    }

    private static Map<String, Object> member(String id, String role, int level) {
        var row = new java.util.TreeMap<String, Object>(new LocalSettlement.Character(id, role, id.hashCode() & 0xFFFF,
                StressMind.initial(0), 0, level, 0).stored());
        return Map.copyOf(row);
    }

    private static void refuse(ExpeditionSessions sessions, String session, List<String> party, String tier, String reason) {
        var command = new java.util.HashMap<String, Object>(Map.of("type", "start_run", "scenario_id", "expedition",
                "party_ids", party));
        if (tier != null) command.put("tier", tier);
        var response = sessions.reply(request(session, 0, Map.copyOf(command)));
        require(reason.equals(reason(response)), party + " on " + tier + " is refused with " + reason + ": " + response);
    }

    private static Map<?, ?> hub(ExpeditionSessions sessions) {
        return map(sessions.reply(Map.of("type", "query_request", "request_id", "hub", "session_id", "sanctuary",
                "versions", RankedSessions.VERSIONS, "query", Map.of("type", "get_sanctuary"))).get("view"));
    }

    private static int hubRequests;

    private static Map<String, Object> hubCommand(ExpeditionSessions sessions, Map<String, Object> command) {
        var revision = sessions.reply(Map.of("type", "query_request", "request_id", "hub", "session_id", "sanctuary",
                "versions", RankedSessions.VERSIONS, "query", Map.of("type", "get_sanctuary"))).get("revision");
        String key = "hub-" + hubRequests++;
        return sessions.reply(Map.of("type", "command_request", "session_id", "sanctuary", "request_id", key,
                "idempotency_key", key, "expected_revision", revision, "versions", RankedSessions.VERSIONS, "command", command));
    }

    private static Map<String, Object> request(String session, long revision, Map<String, Object> command) {
        String key = session + "-" + revision;
        return Map.of("type", "command_request", "session_id", session, "request_id", key, "idempotency_key", key,
                "expected_revision", revision, "versions", RankedSessions.VERSIONS, "command", command);
    }

    private static String reason(Map<?, ?> response) {
        return "error".equals(response.get("type")) ? (String) map(response.get("error")).get("reason") : null;
    }

    private static Map<?, ?> map(Object value) { return (Map<?, ?>) value; }

    private static List<Map<?, ?>> rows(Object value) { return ((List<?>) value).stream().map(TierTest::map).toList(); }

    private static void expectIllegal(Runnable action, String message) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError(message);
    }

    private static void require(boolean result, String message) {
        if (!result) throw new AssertionError(message);
    }
}
