package lunadust.runtime;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.IntSupplier;
import lunadust.wire.WireContract;

/**
 * Public entry for the online service (#90): one player's expedition authority, the same composition the local
 * runtime serves (ADR-05). State is in memory; the host persists requests and rebuilds by replaying them.
 */
public final class HostedAuthority {

    /** Content and contract loaded once and shared by every player's authority. */
    public record Content(ExpeditionContent expedition, RankedEncounterContent ranked, WireContract wire, Path modifier) {
        public static Content load(Path root) throws IOException {
            RankedEncounterContent ranked = RankedEncounterContent.load(root);
            return new Content(ExpeditionContent.load(root, ranked), ranked,
                    new WireContract(root.resolve("contracts/v2/schema.json")), root.resolve("content/v1/modifier.json"));  // repository layout, as the service ships it
        }
    }

    private final ExpeditionSessions sessions;
    private final IntSupplier seeds;

    public HostedAuthority(Content content, IntSupplier seeds) {
        this.seeds = seeds;
        RankedSessions ranked = new RankedSessions(content.ranked(), content.wire(), seeds, trace -> { });
        sessions = new ExpeditionSessions(content.expedition(), ranked, content.wire(),
                () -> WorldModifier.load(content.modifier()), seeds, trace -> { }, new LocalSettlement(null));
    }

    /** True while an expedition is running; its content version is pinned until it ends. */
    public boolean hasActiveRun() {
        return sessions.hasActiveRun();
    }

    /** Moves the company to another content version between expeditions. Fails while an expedition is active. */
    public void use(Content next) {
        sessions.use(next.expedition(), new RankedSessions(next.ranked(), next.wire(), seeds, trace -> { }));
    }

    /** The classes that embarked on {@code session} (telemetry, #112); empty for an unknown session. */
    public List<String> roles(String session) {
        return sessions.roles(session);
    }

    /** A v2 request envelope in, the authoritative v2 response envelope out (including rule rejections). */
    public Map<String, Object> reply(Object request) {
        return sessions.reply(request);
    }
}
