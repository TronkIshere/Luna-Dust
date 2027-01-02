package lunadust.runtime;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.IntSupplier;

import lunadust.content.ContentCatalog;
import lunadust.content.ContentJson;
import lunadust.content.ContentText;
import lunadust.wire.WireContract;
import org.teavm.jso.JSExport;

/**
 * The browser's local rules runtime (ADR-14): server/rules and server/runtime compiled by TeaVM, run in a Worker.
 * It builds the same session graph as RuntimeServer and exchanges wire v2 envelopes as JSON strings. The package
 * lives in TeaVM's in-memory file system under /pkg; the save directory /save is copied to and from IndexedDB by the
 * Worker as one snapshot ({@link #saveFiles()}, {@link #loadSave(String)}).
 */
public final class BrowserRules {
    private static final Path ROOT = Path.of("/pkg");
    private static final Path SAVE_DIR = Path.of("/save");
    private static final Path SAVE = SAVE_DIR.resolve("settlements-v1.json");
    private static ExpeditionSessions sessions;
    /** The Ossuary clock in ms for the next request; the page sets it so a replayed run sees its recorded times. */
    private static long clock;
    /** The review layout (`-Dlunadust.review.cantoLayout` on desktop); 0 is the shipped default. */
    private static int layout;

    private BrowserRules() {
    }

    public static void main(String[] args) {
    }

    @JSExport
    public static void putFile(String path, String text) {
        try {
            Path file = Path.of(path);
            if (!Files.isDirectory(file.getParent())) Files.createDirectories(file.getParent());
            Files.write(file, text.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (Exception failure) {
            throw new IllegalStateException(failure);
        }
    }

    /** Replaces the save directory with a snapshot from {@link #saveFiles()}: a JSON object of file name to text. */
    @JSExport
    public static void loadSave(String snapshot) {
        try {
            clearSave();
            if (!(ContentJson.read(snapshot) instanceof Map<?, ?> files)) throw new IllegalArgumentException("Snapshot is not an object");
            for (var entry : files.entrySet()) {
                if (!(entry.getKey() instanceof String name) || !(entry.getValue() instanceof String text)
                        || name.isEmpty() || name.contains("/") || name.contains("\\") || name.startsWith(".")) {
                    throw new IllegalArgumentException("Invalid save file entry");
                }
                putFile(SAVE_DIR.resolve(name).toString(), text);
            }
        } catch (Exception failure) {
            throw new IllegalStateException(failure);
        }
    }

    /** The save directory as a JSON object of file name to text, with lock files left out. */
    @JSExport
    public static String saveFiles() {
        try {
            var files = new TreeMap<String, Object>();
            if (Files.isDirectory(SAVE_DIR)) {
                try (var listing = Files.list(SAVE_DIR)) {
                    for (Path file : (Iterable<Path>) listing::iterator) {
                        String name = file.getFileName().toString();
                        if (Files.isRegularFile(file) && !name.endsWith(".lock") && !name.endsWith(".tmp")) {
                            files.put(name, ContentText.read(file));
                        }
                    }
                }
            }
            return ContentJson.write(files);
        } catch (Exception failure) {
            throw new IllegalStateException(failure);
        }
    }

    private static void clearSave() throws java.io.IOException {
        if (!Files.isDirectory(SAVE_DIR)) {
            Files.createDirectories(SAVE_DIR);
            return;
        }
        try (var listing = Files.list(SAVE_DIR)) {
            for (Path file : (Iterable<Path>) listing::iterator) Files.deleteIfExists(file);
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
            if (!Files.isDirectory(SAVE_DIR)) Files.createDirectories(SAVE_DIR);
            var canto = layout > 0 ? CantoExpeditions.load(ROOT, layout) : CantoExpeditions.load(ROOT);
            boolean player = seed < 0 && canto != null;
            IntSupplier seeds = player && canto.version() >= 4
                    ? CantoDungeon.localSeeds(SAVE_DIR.resolve("canto-dungeon-v4-seeds")) : () -> seed;
            sessions = new ExpeditionSessions(ExpeditionContent.load(ROOT, rankedContent), ranked, wire,
                    () -> WorldModifier.load(modifier), seeds, ignored -> { }, new LocalSettlement(SAVE), canto,
                    () -> clock);
            if (player && canto.version() >= OssuaryDungeon.VERSION) {
                sessions.useOssuarySeeds(tier -> CantoDungeon.localSeeds(SAVE_DIR.resolve("ossuary-" + tier + "-seeds")).getAsInt());
            }
            if (player && canto.version() >= DungeonRotation.VERSION) {
                sessions.useLayoutHistory(scenario -> CantoDungeon.reserveOrdinal(
                        SAVE_DIR.resolve("layout-v9-" + scenario.replace(':', '_'))), SAVE_DIR.toString());
            }
            return catalogue.hash;
        } catch (Exception failure) {
            throw new IllegalStateException(failure);
        }
    }

    /** Selects a review layout for the next {@link #start}, as the desktop review flag; tests only. */
    @JSExport
    public static void setCantoLayout(int version) {
        layout = version;
    }

    /** Sets the time the timed Ossuary stations read for the following requests (ms, any fixed origin). */
    @JSExport
    public static void setClock(double ms) {
        clock = (long) ms;
    }

    @JSExport
    public static String reply(String envelope) {
        Object message = ContentJson.read(envelope);
        Map<String, Object> response = sessions.reply(message);
        return ContentJson.write(response);
    }

    /**
     * The presentation metadata of a session at a revision (the desktop runtime's presentation endpoint): equipment,
     * dossiers and world flags in exploration. Empty when the session is not at that revision. Reads only.
     */
    @JSExport
    public static String presentation(String session, double revision) {
        return ContentJson.write(sessions.presentation(session, (long) revision, null, null));
    }

    @JSExport
    public static String targetInfo(String session, double revision, String skill, String target) {
        return ContentJson.write(sessions.presentation(session, (long) revision, skill, target));
    }

    /** Runs the JVM replay check (the same code as {@code rules.jar --expedition-replay}) on a trace file. */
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
