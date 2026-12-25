package lunadust.server.expeditions;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import lunadust.server.worldstate.WorldCycles;
import lunadust.content.ContentJson;
import lunadust.runtime.HostedAuthority;
import lunadust.runtime.DungeonRotation;
import lunadust.runtime.TradeInventory;
import lunadust.server.forge.Forge;
import lunadust.server.persistence.SequencedCommands;
import lunadust.server.persistence.StoredResponse;
import lunadust.server.telemetry.Telemetry;
import lunadust.server.trade.TradeJournal;
import lunadust.server.web.ApiException;
import lunadust.server.sanctuary.QuestDeparture;
import lunadust.server.worldstate.WorldState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

/**
 * Server-side expedition authority (#90, ADR-01 A, ADR-05). Each account gets the same authority the local runtime
 * runs. Every command request and its response are appended to the command log under the account's {@code seq}
 * ({@link SequencedCommands}); the in-memory authority is a cache rebuilt by replaying that log. RNG seeds are derived
 * from a per-account secret, the seq and the draw index, so replay reproduces them and they are never stored or sent.
 */
@Service
public class Expeditions {

    private static final Logger LOG = LoggerFactory.getLogger(Expeditions.class);
    private static final String LOG_TYPE = "expedition";
    public static final String COOP_SESSION_PREFIX = "coop-run-";

    private final java.security.SecureRandom rewardRandom = new java.security.SecureRandom();
    private final SequencedCommands commands;
    private final Settlements settlements;
    private final Telemetry telemetry;
    private final Forge forge;
    private final JdbcClient jdbc;
    private final QuestDeparture departure;
    private final WorldCycles cycles;
    private final CantoPacks cantos;
    private final WorldState world;
    private final TradeJournal trades;
    private final FallenRecoveryStore recovery;
    private final Map<Integer, HostedAuthority.Content> contents = new java.util.TreeMap<>();
    private final int deployedVersion;
    static final String PACK = "core";
    // shortcut: the one playable expedition is the Ruins slice; Embark takes a region once Canto I regions are playable.
    static final String REGION = "ruins";
    // shortcut: one in-process cache per node; a second node would need the seq check below to force a rebuild (P7).
    private final Map<Long, Host> hosts = new ConcurrentHashMap<>();
    private final Map<Long, Object> locks = new ConcurrentHashMap<>();

    private static final class Host {
        final HostedAuthority authority;
        final Seeds seeds;
        long lastSeq;
        long tradeTail;
        int version;

        Host(HostedAuthority.Content content, int version, byte[] secret, long account) {
            seeds = new Seeds(secret);
            authority = new HostedAuthority(content, seeds::next);
            authority.bindAccount(account);
            this.version = version;
        }
    }

    /** seed(i) = first 4 bytes of HMAC-SHA256(secret, seq || i). */
    private static final class Seeds {
        private final Mac mac;
        private long seq;
        private int draw;

        Seeds(byte[] secret) {
            try {
                mac = Mac.getInstance("HmacSHA256");
                mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            } catch (GeneralSecurityException e) {
                throw new IllegalStateException(e);
            }
        }

        void at(long seq) {
            this.seq = seq;
            this.draw = 0;
        }

        int next() {
            return ByteBuffer.wrap(mac.doFinal(ByteBuffer.allocate(12).putLong(seq).putInt(draw++).array())).getInt();
        }
    }

    /**
     * Loads the deployed pack (content root) and every archived version under {@code <archive>/core/<any>}, so logs
     * written under an earlier version replay with that version's content (ADR-04 part 2).
     */
    public Expeditions(SequencedCommands commands, Settlements settlements, Telemetry telemetry, JdbcClient jdbc, CantoPacks cantos, WorldState world, QuestDeparture departure, WorldCycles cycles,
                       TradeJournal trades, FallenRecoveryStore recovery, Forge forge,
                       @Value("${luna.content-root}") String contentRoot,
                       @Value("${luna.content-archive:}") String archive) throws IOException {
        this.commands = commands;
        this.settlements = settlements;
        this.telemetry = telemetry;
        this.forge = forge;
        this.recovery = recovery;
        this.jdbc = jdbc;
        this.departure = departure;
        this.cycles = cycles;
        this.cantos = cantos;
        this.world = world;
        this.trades = trades;
        Path root = Path.of(contentRoot);
        deployedVersion = manifestVersion(root);
        contents.put(deployedVersion, HostedAuthority.Content.load(root));
        if (!archive.isBlank() && java.nio.file.Files.isDirectory(Path.of(archive, PACK))) {
            try (var versions = java.nio.file.Files.list(Path.of(archive, PACK))) {
                for (Path version : versions.toList()) {
                    contents.putIfAbsent(manifestVersion(version), HostedAuthority.Content.load(version));
                }
            }
        }
    }

    private static int manifestVersion(Path root) throws IOException {
        Map<?, ?> manifest = (Map<?, ?>) ContentJson.read(java.nio.file.Files.readString(root.resolve("content/manifest.json")));
        if (!PACK.equals(manifest.get("pack")) || !(manifest.get("version") instanceof Number version) || version.intValue() < 1) {
            throw new IOException("content/manifest.json must declare pack core and a positive version: " + root);
        }
        return version.intValue();
    }

    /** The server-held active version: the highest activation, or the deployed version if none was activated. */
    public int activeVersion() {
        int activated = jdbc.sql("SELECT coalesce(max(version), 0) FROM pack_activations WHERE pack = ?").param(PACK)
                .query(Integer.class).single();
        return activated == 0 ? deployedVersion : activated;
    }

    /**
     * Rejects a client that declares an installed pack older than the active one. A client that declares nothing is a
     * compatibility check skipped, not a security boundary (the server stays authoritative either way).
     */
    public void requireClient(String installed) {
        if (installed == null || installed.isBlank()) {
            return;
        }
        Map<String, Integer> client = new java.util.HashMap<>();
        for (String entry : installed.split(",")) {
            String[] pair = entry.trim().split("=");
            if (pair.length == 2 && pair[1].matches("[0-9]{1,6}")) {
                client.put(pair[0], Integer.parseInt(pair[1]));
            }
        }
        Map<String, Object> required = new java.util.TreeMap<>();
        activePacks().forEach((pack, version) -> {
            if (client.getOrDefault(pack, 0) < version) {
                required.put(pack, Integer.toString(version));
            }
        });
        if (!required.isEmpty()) {
            // One response names every pack the client lacks: core and any active Canto pack (#104).
            throw new ApiException(HttpStatus.UPGRADE_REQUIRED, "update_required", false,
                    "This game version is out of date. Update to continue.", Map.of("required", required));
        }
    }

    /** A Canto route, while its pack is active, requires a manifest declaration. */
    public void requireCantoClient(String installed) {
        boolean missing = installed == null || installed.isBlank();
        requireClient(missing && cantos.active().containsKey("canto1") ? "canto1=0" : installed);
    }

    /** Every active pack and its version: core (always on) plus the Canto packs an admin switched on. */
    public Map<String, Integer> activePacks() {
        Map<String, Integer> active = new java.util.TreeMap<>(cantos.active());
        active.put(PACK, activeVersion());
        return active;
    }

    /** Activates a deployed or archived version; versions only move forward. Audited by AdminAudit. */
    public void activate(String pack, int version, long actor) {
        if (!PACK.equals(pack)) {
            cantos.activate(pack, version, actor, activeVersion());  // unknown pack -> pack_not_found
            return;
        }
        if (!PACK.equals(pack) || !contents.containsKey(version)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "pack_version_not_found", "This pack version is not deployed.");
        }
        if (version < activeVersion()) {
            throw new ApiException(HttpStatus.CONFLICT, "version_not_newer", "Pack versions only move forward.");
        }
        jdbc.sql("INSERT INTO pack_activations (pack, version, activated_by) VALUES (?, ?, ?) ON CONFLICT DO NOTHING")
                .params(pack, version, actor).update();
    }

    /** Switches a Canto pack off (#104). The core pack cannot be switched off. Audited by AdminAudit. */
    public void deactivate(String pack, long actor) {
        if (PACK.equals(pack)) {
            throw new ApiException(HttpStatus.CONFLICT, "core_pack_required", "The core pack cannot be switched off.");
        }
        cantos.deactivate(pack, actor);
    }

    private void use(Host host, int version) {
        host.authority.use(contentFor(version));
        host.version = version;
    }

    /** Applies one v2 command envelope at {@code seq}. A replayed seq returns the stored response. */
    public StoredResponse command(long account, long seq, String sessionId, String body, UUID paper) {
        Map<?, ?> request = parse(body);
        if (!"command_request".equals(request.get("type")) || !Objects.equals(sessionId, request.get("session_id"))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request",
                    "The body must be a command_request whose session_id matches the path.");
        }
        try {
            synchronized (lock(account)) {
                int[] version = {0};
                long[] acceptedAt = {0};
                boolean[] outbreak = {false};
                var layout = new java.util.HashMap<String, Object>();
                boolean start = request.get("command") instanceof Map<?, ?> action && "start_run".equals(action.get("type"));
                if (paper != null && !start) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "A board paper is valid only for embark.");
                }
                boolean dustDrop = false; // The persisted field still marks hosted economy during replay.
                Map<?, ?> modifier = world.activeModifier(REGION);  // what an Embark in this command pins (#111)
                return commands.apply(LOG_TYPE, Long.toString(account), seq, () -> {
                    if (cooperativeActive(account)) {
                        throw new ApiException(HttpStatus.CONFLICT, "coop_expedition_active", "Continue the active co-op expedition first.");
                    }
                    if (huntActive(account)) {
                        throw new ApiException(HttpStatus.CONFLICT, "hunt_active", "Finish the active hunt first.");
                    }
                    if (sessionId.startsWith(COOP_SESSION_PREFIX) && request.get("command") instanceof Map<?, ?> command
                            && "start_run".equals(command.get("type"))) {
                        throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "The session name is reserved for paired expeditions.");
                    }
                    if (paper != null) {
                        var cmd=(Map<?,?>)request.get("command");
                        if (departure.solo(account,paper,cmd.get("scenario_id")) &&
                                (!(cmd.get("party_ids") instanceof java.util.List<?> ids) || ids.size()!=4))
                            throw lunadust.server.sanctuary.QuestContracts.unavailable();
                    }
                    Host host = host(account, seq - 1);
                    int active = activeVersion();
                    if (host.version != active && !host.authority.hasActiveRun()) {
                        use(host, active);  // migrate the company between expeditions; a running one stays pinned
                    }
                    version[0] = host.version;
                    host.seeds.at(seq);
                    acceptedAt[0] = expeditionClock();
                    boolean knownSession = host.authority.hasSession(sessionId);
                    Integer variant = null;
                    int layoutVersion = DungeonRotation.VERSION;
                    String historyKey = null;
                    if (start && ((Map<?, ?>) request.get("command")).get("scenario_id") instanceof String scenario) {
                        var tier = ((Map<?, ?>) request.get("command")).get("tier");
                        String difficulty = tier instanceof String name ? name : "easy";
                        layoutVersion = DungeonRotation.currentVersion(scenario);
                        if (DungeonRotation.tracksHistory(difficulty)) historyKey = DungeonRotation.historyKey(scenario, layoutVersion);
                        long ordinal = historyKey == null ? 0 : jdbc.sql("""
                                SELECT count(*) FROM command_log WHERE resource_type = ? AND resource_id = ?
                                   AND command->>'layout_history_key' = ?
                                """).params(LOG_TYPE, Long.toString(account), historyKey).query(Long.class).single();
                        variant = DungeonRotation.pick(scenario, difficulty, "account:" + account, ordinal, rewardRandom.nextInt(), layoutVersion);
                    }
                    outbreak[0] = cycles.stirs(account, sessionId);  // logged below: a replay must see the same region
                    host.authority.outbreak(outbreak[0]);
                    Map<String, Object> reply = host.authority.reply(request, modifier, true, dustDrop, acceptedAt[0], variant, layoutVersion, true, true, true);
                    if (paper!=null && !knownSession && "command_result".equals(reply.get("type"))) {
                        var cmd=(Map<?,?>)request.get("command");
                        departure.bind(paper,java.util.List.of(account),sessionId,cmd.get("tier") instanceof String t?t:"easy");
                    }
                    if ("command_result".equals(reply.get("type")) && request.get("command") instanceof Map<?,?> cmd) {
                        if (start && !knownSession && cmd.get("scenario_id") instanceof String route)
                            cycles.pin(route, java.util.List.of(account), sessionId, null);
                        if ("mine".equals(cmd.get("type"))) cycles.mined(account, sessionId, cmd, reply);
                    }
                    if (!knownSession && variant != null && "command_result".equals(reply.get("type"))) {
                        layout.put("layout_variant", variant);
                        layout.put("layout_version", layoutVersion);
                        if (historyKey != null) layout.put("layout_history_key", historyKey);
                    }
                    host.lastSeq = seq;
                    settlements.chargeRest(account, request, reply);
                    settlements.project(account, reply, null, java.util.List.of(),
                            reply.get("view") instanceof Map<?,?> v && v.containsKey("settlement")
                                    ? host.authority.journeys(sessionId) : java.util.List.of(), host.authority.bossAt(sessionId));
                    if (reply.get("view") instanceof Map<?, ?> view && view.containsKey("settlement")) {
                        var fallen = host.authority.recoveryOrigin(sessionId);
                        if (fallen != null) recovery.open(account, sessionId, null, host.version, fallen);
                    }
                    long dust = settlements.mirrorDust(account, seq, reply);
                    telemetry.observe(account, host.version, request, reply, dust, host.authority::roles);
                    return new StoredResponse(200, ContentJson.write(reply));
                }, () -> "{\"pack_version\":" + version[0] + ",\"recovery_v1\":true"
                        + ",\"dust_drop_v1\":" + dustDrop + ",\"mining_v1\":true,\"forge_v1\":true,\"priestess_v1\":true,\"accepted_at_ms\":" + acceptedAt[0]
                        + (outbreak[0] ? ",\"outbreak\":true" : "")
                        + (layout.containsKey("layout_variant") ? ",\"layout_variant\":" + layout.get("layout_variant")
                                + ",\"layout_version\":" + layout.get("layout_version") : "")
                        + (layout.containsKey("layout_history_key") ? ",\"layout_history_key\":" + ContentJson.write(layout.get("layout_history_key")) : "")
                        + (modifier == null ? "" : ",\"modifier\":" + ContentJson.write(modifier)) + ",\"request\":" + body + "}");
            }
        } catch (RuntimeException e) {
            hosts.remove(account);  // the transaction did not commit, so the cache may be ahead of the log
            throw e;
        }
    }

    /** A read-only v2 query envelope (for example get_view or get_sanctuary) against the current state. */
    public String query(long account, String body) {
        Map<?, ?> request = parse(body);
        if (!"query_request".equals(request.get("type"))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "The body must be a query_request.");
        }
        synchronized (lock(account)) {
            Long now = request.get("query") instanceof Map<?, ?> query && "get_view".equals(query.get("type"))
                    ? expeditionClock() : null;
            var reply = host(account, lastSeq(account)).authority.reply(request, world.activeModifier(REGION), false, false,
                    now, null, DungeonRotation.VERSION, false, false, true);
            if (reply.get("view") instanceof Map<?, ?> view && "sanctuary".equals(view.get("type"))) {
                var projection = new java.util.HashMap<String, Object>();
                view.forEach((key, value) -> projection.put((String) key, value));
                projection.remove("mineral_stash");
                var materials = forge.mineralStash(account);
                if (!materials.isEmpty()) projection.put("mineral_stash", materials);
                var decorated = new java.util.HashMap<>(reply);
                decorated.put("view", projection);
                return ContentJson.write(decorated);
            }
            return ContentJson.write(reply);
        }
    }

    private long expeditionClock() {
        return jdbc.sql("SELECT clock_timestamp()").query(java.time.OffsetDateTime.class).single().toInstant().toEpochMilli();
    }

    Map<String, Object> presentation(long account, String id, long revision, String skill, String target) {
        synchronized (lock(account)) {
            var data = host(account, lastSeq(account)).authority.presentation(id, revision, skill, target);
            if (data.isEmpty()) throw new ApiException(HttpStatus.NOT_FOUND, "presentation_unavailable",
                    "Presentation is unavailable for this expedition and revision.");
            return data;
        }
    }

    public long lastSeq(long account) {
        return jdbc.sql("SELECT coalesce(max(last_seq), 0) FROM sequenced_resources WHERE resource_type = ? AND resource_id = ?")
                .params(LOG_TYPE, Long.toString(account)).query(Long.class).single();
    }

    /** Drops the cached authority; the next call rebuilds it from the log (used for restarts and tests). */
    public void evict(long account) {
        hosts.remove(account);
    }

    private Object lock(long account) {
        return locks.computeIfAbsent(account, k -> new Object());
    }

    private Host host(long account, long expectedSeq) {
        long tradeTail = trades.tail(account, expectedSeq);
        Host cached = hosts.get(account);
        if (cached != null && cached.lastSeq == expectedSeq && cached.tradeTail == tradeTail) {
            return cached;
        }
        Host rebuilt = replay(account, expectedSeq, tradeTail);
        hosts.put(account, rebuilt);
        return rebuilt;
    }

    /** Transaction-local company state. The caller holds the account row lock and publishes no cached mutations. */
    public HostedAuthority detachedCompany(long account, long expectedSeq) {
        return replay(account, expectedSeq, trades.tail(account, expectedSeq)).authority;
    }

    public long cooperativeEffect(long account, long sequence) { return trades.tail(account, sequence); }

    public boolean cooperativeActive(long account) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM coop_expedition_members WHERE account_id = ? AND released_at IS NULL)")
                .param(account).query(Boolean.class).single();
    }

    public boolean huntActive(long account) {
        return jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM bounty_hunts WHERE (hunter = ? OR wanted = ?) AND state = 'active'
                AND deadline_at > clock_timestamp())""").params(account, account).query(Boolean.class).single();
    }

    public List<String> cooperativeRoutes() { return contentFor(activeVersion()).cooperativeRoutes(); }

    public int cooperativeVersion() { return activeVersion(); }

    public Object cooperativeModifier() { return world.activeModifier(REGION); }

    /** Called under all account sequence locks so a new paired ID cannot alias legacy solo history. */
    public String newCooperativeSession(java.util.List<Long> members) {
        String session = COOP_SESSION_PREFIX + java.util.UUID.randomUUID();
        boolean used = jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM command_log WHERE resource_type = :type AND resource_id IN (:members)
                        AND coalesce(command->'request', command)->>'session_id' = :session)
                   OR EXISTS (SELECT 1 FROM coop_expeditions WHERE pinned_inputs->>'session_id' = :session)""")
                .param("type", LOG_TYPE).param("members", members.stream().map(Object::toString).toList())
                .param("session", session).query(Boolean.class).single();
        if (used) throw new IllegalStateException("A new paired expedition ID is already in use");
        return session;
    }

    public HostedAuthority cooperativeCompany(long account, long sequence, long effect, int version) {
        Host host = replay(account, sequence, effect);
        if (host.version != version && !host.authority.hasActiveRun()) use(host, version);
        return host.authority;
    }

    private Host replay(long account, long expectedSeq, long tradeTail) {
        record Entry(long seq, String request, String response) {}
        List<Entry> log = jdbc.sql("""
                SELECT seq, command::text, (response->'body')::text FROM command_log
                WHERE resource_type = ? AND resource_id = ? AND seq <= ? ORDER BY seq""")
                .params(LOG_TYPE, Long.toString(account), expectedSeq)
                .query((rs, n) -> new Entry(rs.getLong(1), rs.getString(2), rs.getString(3))).list();
        var events = new ArrayDeque<>(trades.through(account, expectedSeq, tradeTail));
        Host rebuilt = null;
        for (Entry entry : log) {
            Map<?, ?> logged = (Map<?, ?>) ContentJson.read(entry.request());
            // Entries written before #97 hold the bare envelope and ran on version 1.
            int version = logged.get("pack_version") instanceof Number v ? v.intValue() : 1;
            Object request = logged.containsKey("request") ? logged.get("request") : logged;
            if (rebuilt == null) {
                rebuilt = new Host(contentFor(version), version, secret(account), account);
            } else if (rebuilt.version != version) {
                use(rebuilt, version);
            }
            while (!events.isEmpty() && events.peekFirst().afterSequence() < entry.seq()) {
                restoreEffect(account, rebuilt, events.removeFirst());
            }
            rebuilt.seeds.at(entry.seq());
            rebuilt.authority.outbreak(Boolean.TRUE.equals(logged.get("outbreak")));
            Map<String, Object> reply = rebuilt.authority.reply(request, logged.get("modifier"), Boolean.TRUE.equals(logged.get("recovery_v1")),
                    (Boolean) logged.get("dust_drop_v1"),
                    logged.get("accepted_at_ms") instanceof Number clock ? clock.longValue() : null,
                    logged.get("layout_variant") instanceof Number variant ? variant.intValue() : null,
                    logged.get("layout_version") instanceof Number layout ? layout.intValue() : DungeonRotation.VERSION,
                    Boolean.TRUE.equals(logged.get("mining_v1")), Boolean.TRUE.equals(logged.get("forge_v1")),
                    Boolean.TRUE.equals(logged.get("priestess_v1")));
            if (!ContentJson.read(ContentJson.write(reply)).equals(ContentJson.read(entry.response()))) {
                LOG.error("Expedition replay diverged for account {} at seq {}", account, entry.seq());
                throw new IllegalStateException("expedition replay diverged at seq " + entry.seq());
            }
            rebuilt.lastSeq = entry.seq();
        }
        if (rebuilt == null) {
            int active = activeVersion();
            rebuilt = new Host(contentFor(active), active, secret(account), account);
        }
        while (!events.isEmpty()) restoreEffect(account, rebuilt, events.removeFirst());
        rebuilt.tradeTail = tradeTail;
        return rebuilt;
    }

    private static void restoreEffect(long account, Host host, TradeJournal.Event event) {
        Map<?, ?> effect = (Map<?, ?>) ContentJson.read(event.effect());
        switch (event.type()) {
            case "coop" -> host.authority.restoreCoop(effect);
            case "recovery" -> host.authority.restoreRecoveredGear(account, effect);
            case "bounty" -> host.authority.restoreTrade(host.authority.tradeCompany(account).inventory(), ((Number) effect.get("dust_delta")).longValue());
            case "trade", "item_lock", "purchase", "forge" -> host.authority.restoreTrade(TradeInventory.read(effect.get("inventory")),
                    ((Number) effect.get("dust_delta")).longValue());
            default -> throw new IllegalStateException("Unknown company effect " + event.type());
        }
    }

    private HostedAuthority.Content contentFor(int version) {
        HostedAuthority.Content found = contents.get(version);
        if (found == null) {
            throw new IllegalStateException("content version " + version + " is not deployed");
        }
        return found;
    }

    private byte[] secret(long account) {
        byte[] fresh = new byte[32];
        new SecureRandom().nextBytes(fresh);
        jdbc.sql("INSERT INTO expedition_authority (account_id, secret) VALUES (?, ?) ON CONFLICT DO NOTHING")
                .params(account, fresh).update();
        return jdbc.sql("SELECT secret FROM expedition_authority WHERE account_id = ?").param(account)
                .query(byte[].class).single();
    }

    private static Map<?, ?> parse(String body) {
        try {
            if (ContentJson.read(body) instanceof Map<?, ?> map) {
                return map;
            }
        } catch (RuntimeException ignored) {
            // fall through to the documented error
        }
        throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "Malformed request body.");
    }
}
