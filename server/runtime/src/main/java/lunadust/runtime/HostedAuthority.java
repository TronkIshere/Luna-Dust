package lunadust.runtime;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntSupplier;
import lunadust.wire.WireContract;

/**
 * Public entry for the online service (#90): one player's expedition authority, the same composition the local
 * runtime serves (ADR-05). State is in memory; the host persists requests and rebuilds by replaying them.
 */
public final class HostedAuthority {

    /** Content and contract loaded once and shared by every player's authority. */
    public record Content(ExpeditionContent expedition, RankedEncounterContent ranked, WireContract wire, Path modifier, CantoExpeditions cooperativeCanto) {
        public List<String> cooperativeRoutes() {
            return cooperativeCanto == null ? List.of("expedition") : CantoExpeditions.ROUTES;
        }

        public static Content load(Path root) throws IOException {
            RankedEncounterContent ranked = RankedEncounterContent.load(root);
            return new Content(ExpeditionContent.load(root, ranked), ranked,
                    new WireContract(root.resolve("contracts/wire/schema.json")), root.resolve("content/core/modifier.json"), CantoExpeditions.load(root, 4));
        }
    }

    private final ExpeditionSessions sessions;
    private final LocalSettlement settlement;
    private final IntSupplier seeds;
    private CantoExpeditions cooperativeCanto;
    private Long acceptedAt;
    private WorldModifier worldModifier;  // the World Director activation for this reply; null = the pack's modifier file

    public HostedAuthority(Content content, IntSupplier seeds) {
        this.seeds = seeds;
        cooperativeCanto = content.cooperativeCanto();
        RankedSessions ranked = new RankedSessions(content.ranked(), content.wire(), seeds, trace -> { });
        settlement = new LocalSettlement(null);
        sessions = new ExpeditionSessions(content.expedition(), ranked, content.wire(),
                () -> worldModifier != null ? worldModifier : WorldModifier.load(content.modifier()), seeds, trace -> { }, settlement, null,
                () -> acceptedAt != null ? acceptedAt : System.currentTimeMillis());
        sessions.useCantoRoster(cooperativeCanto);
    }

    /** True while an expedition is running; its content version is pinned until it ends. */
    public boolean hasActiveRun() {
        return sessions.hasActiveRun();
    }

    public boolean hasSession(String id) { return sessions.hasSession(id); }

    CantoExpeditions cooperativeCanto() { return cooperativeCanto; }

    ExpeditionSessions cooperativeSessions() { return sessions; }

    public Map<String, Object> presentation(String id, long revision, String skill, String target) {
        return sessions.presentation(id, revision, skill, target);
    }

    public record TradeCompany(TradeInventory inventory, long dust, int packSlots, boolean inExpedition) {}

    public TradeCompany tradeCompany(long account) {
        return sessions.tradeCompany(account);
    }

    public boolean canDepart(List<String> roster) {
        return sessions.canDepart(roster);
    }

    public String rosterRole(String member) {
        return settlement.tradeBasis().roster().stream().filter(row -> row.id().equals(member))
                .map(LocalSettlement.Character::role).findFirst().orElse(null);
    }

    public void bindAccount(long account) { sessions.bindAccount(account); }

    public List<Map<String, String>> forgeRoster() {
        return settlement.tradeBasis().roster().stream()
                .map(member -> Map.of("id", member.id(), "role", member.role())).toList();
    }

    public void restoreTrade(TradeInventory inventory, long dustDelta) {
        if (sessions.hasActiveRun()) throw new IllegalStateException("A trade journal entry cannot change a running expedition");
        settlement.restoreTrade(inventory, dustDelta);
    }

    public void restoreRecoveredGear(long account, Map<?, ?> effect) {
        var inventory = tradeCompany(account).inventory();
        var gear = new java.util.TreeMap<>(inventory.gear());
        String instance = (String) effect.get("id");
        var recovered = new TradeInventory.Item((String) effect.get("template"),
                lunadust.rules.ExpeditionConsequences.GearKind.valueOf((String) effect.get("kind")), null,
                instance.contains(":forge:"), null, ForgeWear.read(effect.get("wear")));
        if (gear.putIfAbsent((String) effect.get("id"), recovered) != null) {
            throw new IllegalStateException("A recovery effect cannot duplicate a gear instance");
        }
        restoreTrade(new TradeInventory(gear, inventory.supplies(), inventory.issuedRoster(), inventory.observedSettlements()), 0);
    }

    @SuppressWarnings("unchecked")
    public void restoreCoop(Map<?, ?> effect) {
        if (sessions.hasActiveRun()) throw new IllegalStateException("Co-op settlement cannot change a running solo expedition");
        var minds = new java.util.TreeMap<String, lunadust.rules.StressMind.State>();
        for (Object row : (List<?>) effect.get("roster")) {
            var member = LocalSettlement.Character.parse(row);
            minds.put(member.id(), member.mind());
        }
        try {
            var deferred = effect.get("deferred_gear_ids") instanceof List<?> ids
                    ? ids.stream().map(String.class::cast).collect(java.util.stream.Collectors.toUnmodifiableSet()) : Set.<String>of();
            settlement.settle((String) effect.get("session"), (Map<String, Object>) effect.get("receipt"), minds,
                    Math.toIntExact(((Number) effect.get("experience")).longValue()), deferred);
        } catch (IOException failed) {
            throw new IllegalStateException("Co-op settlement replay failed", failed);
        }
    }

    /** Moves the company to another content version between expeditions. Fails while an expedition is active. */
    public void use(Content next) {
        cooperativeCanto = next.cooperativeCanto();
        sessions.use(next.expedition(), new RankedSessions(next.ranked(), next.wire(), seeds, trace -> { }));
        sessions.useCantoRoster(cooperativeCanto);
    }

    /** When this run's boss fell, or null. */
    public java.time.Instant bossAt(String session) { return sessions.bossAt(session); }

    public List<CharacterJourney> journeys(String session) { return sessions.journeys(session); }

    /** The classes that embarked on {@code session} (telemetry, #112); empty for an unknown session. */
    public List<String> roles(String session) {
        return sessions.roles(session);
    }

    /** Whether the run's region is in outbreak for the next {@link #reply}. Log it with the command: a replay needs it. */
    public void outbreak(boolean active) { sessions.outbreak(active); }

    /** A v2 request envelope in, the authoritative v2 response envelope out (including rule rejections). */
    public Map<String, Object> reply(Object request) {
        return reply(request, null);
    }

    /**
     * Like {@link #reply(Object)}, with {@code worldModifier} (a world-modifier-v1 definition, or null for the pack's
     * file) as the modifier an Embark in this request pins (#111). A running expedition keeps the one it pinned.
     */
    public Map<String, Object> reply(Object request, Object worldModifier) {
        return reply(request, worldModifier, false);
    }

    public Map<String, Object> reply(Object request, Object worldModifier, boolean enableRecoveryForNewRuns) {
        return reply(request, worldModifier, enableRecoveryForNewRuns, null);
    }

    public Map<String, Object> reply(Object request, Object worldModifier, boolean enableRecoveryForNewRuns, Boolean dustDrop) {
        return reply(request, worldModifier, enableRecoveryForNewRuns, dustDrop, null);
    }

    public Map<String, Object> reply(Object request, Object worldModifier, boolean enableRecoveryForNewRuns, Boolean dustDrop,
                                     Long acceptedAt) {
        return reply(request, worldModifier, enableRecoveryForNewRuns, dustDrop, acceptedAt, null);
    }

    public Map<String, Object> reply(Object request, Object worldModifier, boolean enableRecoveryForNewRuns, Boolean dustDrop,
                                     Long acceptedAt, Integer variant) {
        return reply(request, worldModifier, enableRecoveryForNewRuns, dustDrop, acceptedAt, variant, DungeonRotation.VERSION);
    }

    public Map<String, Object> reply(Object request, Object worldModifier, boolean enableRecoveryForNewRuns, Boolean dustDrop,
                                     Long acceptedAt, Integer variant, int layoutVersion) {
        return reply(request, worldModifier, enableRecoveryForNewRuns, dustDrop, acceptedAt, variant, layoutVersion, false);
    }

    public Map<String, Object> reply(Object request, Object worldModifier, boolean enableRecoveryForNewRuns, Boolean dustDrop,
                                     Long acceptedAt, Integer variant, int layoutVersion, boolean miningEnabled) {
        return reply(request, worldModifier, enableRecoveryForNewRuns, dustDrop, acceptedAt, variant, layoutVersion, miningEnabled, false);
    }

    public Map<String, Object> reply(Object request, Object worldModifier, boolean enableRecoveryForNewRuns, Boolean dustDrop,
                                     Long acceptedAt, Integer variant, int layoutVersion, boolean miningEnabled, boolean forgeEnabled) {
        return reply(request, worldModifier, enableRecoveryForNewRuns, dustDrop, acceptedAt, variant, layoutVersion,
                miningEnabled, forgeEnabled, false);
    }

    public Map<String, Object> reply(Object request, Object worldModifier, boolean enableRecoveryForNewRuns, Boolean dustDrop,
                                     Long acceptedAt, Integer variant, int layoutVersion, boolean miningEnabled, boolean forgeEnabled,
                                     boolean priestessEnabled) {
        this.worldModifier = worldModifier == null ? null : WorldModifier.parse(worldModifier);
        var routes = dustDrop == null || cooperativeCanto == null ? null
                : acceptedAt == null ? cooperativeCanto : new CantoExpeditions(cooperativeCanto.ranked(), null, variant == null ? OssuaryDungeon.VERSION : layoutVersion);
        sessions.useSoloRoutes(routes);
        this.acceptedAt = acceptedAt;
        try {
            return sessions.reply(request, enableRecoveryForNewRuns, dustDrop, variant, miningEnabled, forgeEnabled, priestessEnabled);
        } finally {
            this.acceptedAt = null;
        }
    }

    public FallenGear.Origin recoveryOrigin(String session) { return sessions.recoveryOrigin(session); }

    /** Validates a world-modifier-v1 definition (ADR-12 shape and 1-100 range); returns its canonical snapshot. */
    public static Map<String, Object> worldModifier(Object definition) {
        return WorldModifier.parse(definition).snapshot();
    }
}
