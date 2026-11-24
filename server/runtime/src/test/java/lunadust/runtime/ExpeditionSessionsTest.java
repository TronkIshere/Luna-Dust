package lunadust.runtime;

import lunadust.wire.WireContract;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

public final class ExpeditionSessionsTest {
    private static final Map<String, Object> START = Map.of("type", "start_run", "scenario_id", "expedition",
            "party_roles", List.of("knight", "rogue", "barber_surgeon", "dustreader"));

    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        var wire = new WireContract(root.resolve("contracts/v2/schema.json"));
        var definitions = RankedEncounterContent.load(root);
        var ranked = new RankedSessions(definitions, wire, () -> 11, ignored -> {});
        var pinned = new AtomicReference<>(new WorldModifier("baseline", 1, 4));
        var traces = new ArrayList<Map<String, Object>>();
        var sessions = new ExpeditionSessions(ExpeditionContent.load(root, definitions), ranked,
                wire, pinned::get, () -> 11, traces::add);

        var opened = sessions.reply(command("one", 0, "start", START));
        require(wire.validResponse(opened) && opened.equals(sessions.reply(command("one", 0, "start", START))),
                "A repeated Embark returns the original snapshot");
        var initial = asMap(opened.get("view"));
        var detail = asMap(initial.get("expedition"));
        require("room-0".equals(initial.get("room_id")) && size(detail.get("pack")) == 16
                && size(detail.get("map")) < 15 && !initial.containsKey("seed") && !detail.containsKey("rng_state"),
                "Embark only exposes known rooms and a full pack");
        String member = String.valueOf(asMap(((List<?>) detail.get("party")).getFirst()).get("id"));
        var move = Map.<String, Object>of("type", "move", "exit_id", route(initial));
        pinned.set(new WorldModifier("other", 2, 11));
        var moved = sessions.reply(command("one", 1, "move", move));
        var room = asMap(moved.get("view"));
        require(wire.validResponse(moved) && "room-1".equals(room.get("room_id"))
                && ((Number) room.get("light")).intValue() == ((Number) initial.get("light")).intValue() - 4,
                "The next room uses the Embark-pinned light modifier");
        error(sessions.reply(command("one", 1, "stale", move)), "stale_revision", null);
        error(sessions.reply(command("one", 1, "move", Map.of("type", "use_oil"))), "idempotency_conflict", null);
        require(moved.equals(sessions.reply(command("one", 1, "move", move))), "Retried move is idempotent");
        var interact = Map.<String, Object>of("type", "interact", "member_id", member);
        var rejected = sessions.reply(command("one", 2, "interact", interact));
        error(rejected, "invalid_command", "pack_full");
        require(wire.validResponse(rejected) && asMap(rejected.get("error")).get("retryable").equals(true),
                "A full pack sends a public retryable error");
        var discarded = sessions.reply(command("one", 2, "interact", Map.of("type", "discard", "slot", 15)));
        require(((Number) discarded.get("revision")).intValue() == 3
                && size(asMap(asMap(discarded.get("view")).get("expedition")).get("pack")) == 15,
                "A rejected command consumed neither a revision nor the command key");

        pinned.set(new WorldModifier("baseline", 1, 4));
        for (String id : List.of("retreat-a", "retreat-b")) {
            sessions.reply(command(id, 0, "start", START));
            var retreat = sessions.reply(command(id, 1, "retreat", Map.of("type", "desperate_retreat")));
            var result = asMap(retreat.get("view"));
            require(wire.validResponse(retreat) && "desperate_retreat".equals(result.get("ending"))
                    && "none".equals(result.get("reward")), "Desperate Retreat projects the exact ending");
        }
        require(traces.size() == 2 && traces.getFirst().equals(traces.getLast()),
                "Same seed and commands reproduce the entire ordered trace");
        System.out.println("PASS expedition authority projection, pinned light, pack boundary and deterministic retry");
    }

    private static String route(Map<?, ?> view) {
        var cells = (List<?>) asMap(view.get("expedition")).get("map");
        var entry = cells.stream().map(ExpeditionSessionsTest::asMap)
                .filter(cell -> "room-0".equals(cell.get("room_id"))).findFirst().orElseThrow();
        var next = cells.stream().map(ExpeditionSessionsTest::asMap)
                .filter(cell -> "room-1".equals(cell.get("room_id"))).findFirst().orElseThrow();
        int dx = ((Number) next.get("x")).intValue() - ((Number) entry.get("x")).intValue();
        int dy = ((Number) next.get("y")).intValue() - ((Number) entry.get("y")).intValue();
        if (dx != 0) return dx > 0 ? "east" : "west";
        return dy > 0 ? "south" : "north";
    }

    private static Map<String, Object> command(String session, long revision, String key, Map<String, Object> action) {
        return Map.of("type", "command_request", "request_id", key, "session_id", session, "versions", RankedSessions.VERSIONS,
                "expected_revision", revision, "idempotency_key", key, "command", action);
    }

    private static void error(Map<?, ?> response, String code, String reason) {
        var error = asMap(response.get("error"));
        require(code.equals(error.get("code")) && java.util.Objects.equals(reason, error.get("reason")),
                "Expected " + code + "/" + reason + ", got " + response);
    }

    private static int size(Object value) { return ((List<?>) value).size(); }
    private static Map<?, ?> asMap(Object value) { return (Map<?, ?>) value; }
    private static void require(boolean result, String message) {
        if (!result) throw new AssertionError(message);
    }
}
