package lunadust.runtime;

import lunadust.content.ContentCatalog;
import lunadust.content.ContentJson;
import lunadust.wire.WireContract;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

public final class SessionAuthorityTest {
    public static void main(String[] args) throws Exception {
        var content = ContentCatalog.load(Path.of(args[0]));
        var wire = new WireContract(Path.of(args[1]));
        var pinned = new AtomicReference<>(new WorldModifier("baseline", 1, 4));
        var authority = new SessionAuthority(content, wire, pinned::get, () -> 1, ignored -> {});
        var start = request(authority, "r0", "key0", 0,
                Map.of("type", "start_run", "scenario_id", "slice"));
        var result = authority.reply(start);
        check(wire.validResponse(result) && result.get("type").equals("command_result"), "Start failed");
        check(light(result) == 100 && !ContentJson.write(result).contains("\"seed\""), "Bad public start");
        var retry = new LinkedHashMap<>(start);
        retry.put("request_id", "retry");
        var repeated = authority.reply(retry);
        check(repeated.get("request_id").equals("retry") && repeated.get("revision").equals(result.get("revision"))
                && repeated.get("events").equals(result.get("events")), "Idempotent retry changed effects");
        retry.put("command", Map.of("type", "move", "exit_id", "east"));
        check(error(authority.reply(retry)).equals("idempotency_conflict"), "Key reuse was accepted");

        pinned.set(new WorldModifier("updated", 2, 11));
        var step = authority.reply(request(authority, "r1", "key1", 1, Map.of("type", "move", "exit_id", "east")));
        check(wire.validResponse(step) && light(step) == 96, "Active run did not keep its pinned modifier");
        var stale = authority.reply(request(authority, "stale", "stale", 1, Map.of("type", "move", "exit_id", "east")));
        check(error(stale).equals("stale_revision"), "A stale command was accepted");
        var invalid = authority.reply(request(authority, "bad", "bad", 2, Map.of("type", "move", "exit_id", "north")));
        check(error(invalid).equals("invalid_command"), "An unavailable exit was accepted");
        var entered = authority.reply(request(authority, "r2", "key2", 2, Map.of("type", "move", "exit_id", "east")));
        check(wire.validResponse(entered) && light(entered) == 92, "Invalid command advanced light");
        System.out.println("PASS live authority validates wire, idempotency, revision and pinned light");
    }

    private static Map<String, Object> request(SessionAuthority authority, String id, String key,
                                               int revision, Map<String, String> action) {
        return Map.of("type", "command_request", "request_id", id, "session_id", "test",
                "versions", authority.versions(), "idempotency_key", key, "expected_revision", revision, "command", action);
    }

    private static int light(Map<String, Object> response) {
        return (Integer) ((Map<?, ?>) response.get("view")).get("light");
    }

    private static String error(Map<String, Object> response) {
        return (String) ((Map<?, ?>) response.get("error")).get("code");
    }

    private static void check(boolean result, String message) {
        if (!result) {
            throw new AssertionError(message);
        }
    }
}
