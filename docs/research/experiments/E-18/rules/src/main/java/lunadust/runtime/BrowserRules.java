package lunadust.runtime;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.function.IntSupplier;

import lunadust.content.ContentCatalog;
import lunadust.content.ContentJson;
import lunadust.wire.WireContract;
import org.teavm.jso.JSExport;

/**
 * Spike entry point: the unchanged local rules (server/rules, server/runtime) compiled by TeaVM. The host writes the
 * package files into TeaVM's in-memory file system, starts the same session graph as RuntimeServer and exchanges
 * v2 envelopes as JSON strings. The local save is the same settlements-v1.json file, read back for browser storage.
 */
public final class BrowserRules {
    private static final Path ROOT = Path.of("/pkg");
    private static final Path SAVE = Path.of("/save/settlements-v1.json");
    private static ExpeditionSessions sessions;

    private BrowserRules() {
    }

    public static void main(String[] args) {
    }

    @JSExport
    public static void putFile(String path, String text) {
        try {
            Path file = Path.of(path);
            if (!Files.isDirectory(file.getParent())) Files.createDirectories(file.getParent());
            Files.writeString(file, text);
        } catch (Exception failure) {
            throw new IllegalStateException(failure);
        }
    }

    @JSExport
    public static String readFile(String path) {
        try {
            Path file = Path.of(path);
            return Files.exists(file) ? lunadust.content.ContentText.read(file) : "";
        } catch (Exception failure) {
            throw new IllegalStateException(failure);
        }
    }

    /**
     * Builds the same graph as RuntimeServer and returns the content hash for the version handshake. A seed of 0 or
     * more is RuntimeServer's LUNADUST_TEST_SEED mode; a negative seed is the player mode, where seeds come from the
     * cursors stored beside the save.
     */
    @JSExport
    public static String start(int seed) {
        try {
            var catalogue = ContentCatalog.load(ROOT.resolve("content/core/catalog.json"));
            Path modifier = ROOT.resolve("content/core/modifier.json");
            WorldModifier.load(modifier);
            var wire = new WireContract(ROOT.resolve("contracts/wire/schema.json"));
            var rankedContent = RankedEncounterContent.load(ROOT);
            var ranked = new RankedSessions(rankedContent, wire, () -> seed, ignored -> { });
            if (!Files.isDirectory(SAVE.getParent())) Files.createDirectories(SAVE.getParent());
            var canto = CantoExpeditions.load(ROOT);
            boolean player = seed < 0 && canto != null;
            IntSupplier seeds = player && canto.version() >= 4
                    ? CantoDungeon.localSeeds(SAVE.resolveSibling("canto-dungeon-v4-seeds")) : () -> seed;
            sessions = new ExpeditionSessions(ExpeditionContent.load(ROOT, rankedContent), ranked, wire,
                    () -> WorldModifier.load(modifier), seeds, ignored -> { }, new LocalSettlement(SAVE), canto);
            if (player && canto.version() >= OssuaryDungeon.VERSION) {
                sessions.useOssuarySeeds(tier -> CantoDungeon.localSeeds(SAVE.resolveSibling("ossuary-" + tier + "-seeds")).getAsInt());
            }
            if (player && canto.version() >= DungeonRotation.VERSION) {
                sessions.useLayoutHistory(scenario -> CantoDungeon.reserveOrdinal(
                        SAVE.resolveSibling("layout-v9-" + scenario.replace(':', '_'))), SAVE.getParent().toString());
            }
            return catalogue.hash;
        } catch (Exception failure) {
            throw new IllegalStateException(failure);
        }
    }

    @JSExport
    public static String reply(String envelope) {
        Object message = ContentJson.read(envelope);
        Map<String, Object> response = sessions.reply(message);
        return ContentJson.write(response);
    }

    /** Runs the JVM replay check (same code as `rules.jar --expedition-replay`) on a trace written to the file system. */
    @JSExport
    public static String replay(String tracePath) {
        try {
            ExpeditionSessions.replay(ROOT, Path.of(tracePath));
            return "match";
        } catch (Exception failure) {
            return "mismatch: " + failure.getMessage();
        }
    }
}
