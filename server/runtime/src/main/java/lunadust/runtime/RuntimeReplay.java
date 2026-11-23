package lunadust.runtime;

import lunadust.content.ContentCatalog;
import lunadust.content.ContentJson;
import lunadust.wire.WireContract;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

final class RuntimeReplay {
    private RuntimeReplay() {}

    static void verify(Path packageRoot, Path trace) throws IOException {
        var input = (Map<?, ?>) ContentJson.read(Files.readString(trace));
        var content = ContentCatalog.load(packageRoot.resolve("content/slice.json"));
        var wire = new WireContract(packageRoot.resolve("contracts/v1/schema.json"));
        var modifier = WorldModifier.parse(input.get("modifier"));
        int seed = Math.toIntExact((Long) input.get("seed"));
        var completed = new ArrayList<Map<String, Object>>();
        var authority = new SessionAuthority(content, wire, () -> modifier, () -> seed, completed::add);

        long revision = 0;
        for (Object command : (List<?>) input.get("commands")) {
            var result = authority.reply(Map.of("type", "command_request", "request_id", "replay-" + revision,
                    "session_id", "replay", "versions", authority.versions(), "expected_revision", revision,
                    "idempotency_key", "command-" + revision, "command", command));
            if (!wire.validResponse(result) || !"command_result".equals(result.get("type"))) {
                throw new IllegalStateException("Replay command failed at revision " + revision);
            }
            revision++;
        }
        if (completed.size() != 1 || !ContentJson.write(input).equals(ContentJson.write(completed.getFirst()))) {
            throw new IllegalStateException("Replay differs in commands, events, state or modifier");
        }
        System.out.println("REPLAY MATCH " + input.get("outcome") + " " + input.get("state_hash"));
    }
}
