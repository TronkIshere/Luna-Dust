package lunadust.runtime;

import lunadust.content.ContentJson;
import lunadust.rules.CharacterCombat;
import lunadust.rules.CommandRandom;
import lunadust.rules.DungeonGenerator;
import lunadust.rules.ExpeditionConsequences;
import lunadust.rules.DungeonRisk;
import lunadust.rules.Exploration;
import lunadust.rules.ForgeSupplies;
import lunadust.rules.RankedBattle;
import lunadust.rules.StressMind;
import lunadust.wire.WireContract;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.Function;
import java.util.function.ToLongFunction;
import java.util.function.LongSupplier;

import static lunadust.runtime.RankedSessions.VERSIONS;
import static lunadust.runtime.RankedSessions.token;
import static lunadust.runtime.WireReplies.error;
import static lunadust.runtime.WireReplies.requestId;
import lunadust.content.ContentText;

/** Composes the exploration and ranked authorities for one continuous local expedition. */
final class ExpeditionSessions {
    private ExpeditionContent content;
    private RankedSessions ranked;
    private final WireContract wire;
    private final WorldModifier.Source modifier;
    private final IntSupplier seeds;
    private final LongSupplier ossuaryClock;
    private final Consumer<Map<String, Object>> record;
    private final LocalSettlement settlement;
    private CantoExpeditions canto;
    private RankedSessions cantoRoster;
    private long account;
    private boolean goldServices;
    private static final Set<String> HUB = Set.of("recruit", "dismiss", "rest");
    /** Placeholder fear barks (#235). The writing team owns the final voice (GDD §7.2). */
    private static final List<String> FEAR_LINES = List.of("fear_1", "fear_2", "fear_3");
    private Function<String, Integer> localOssuarySeed;
    private final Map<String, Long> unseenDraws = new HashMap<>();
    private ToLongFunction<String> layoutHistory = scenario -> unseenDraws.merge(scenario, 1L, Long::sum) - 1;
    private String layoutOwner = "local";
    private final Map<String, Integer> lastOssuaryVariant = new HashMap<>();
    private final Map<String, Run> sessions = new HashMap<>();
    // shortcut: Sanctuary idempotency receipts live in memory, so a retry after a restart sees stale_revision.
    private final Map<String, Receipt> hubReceipts = new HashMap<>();

    ExpeditionSessions(ExpeditionContent content, RankedSessions ranked, WireContract wire,
                       WorldModifier.Source modifier, IntSupplier seeds,
                       Consumer<Map<String, Object>> record) {
        this(content, ranked, wire, modifier, seeds, record, new LocalSettlement(null));
    }

    ExpeditionSessions(ExpeditionContent content, RankedSessions ranked, WireContract wire,
                       WorldModifier.Source modifier, IntSupplier seeds,
                       Consumer<Map<String, Object>> record, LocalSettlement settlement) {
        this(content, ranked, wire, modifier, seeds, record, settlement, null);
    }

    ExpeditionSessions(ExpeditionContent content, RankedSessions ranked, WireContract wire,
                       WorldModifier.Source modifier, IntSupplier seeds,
                       Consumer<Map<String, Object>> record, LocalSettlement settlement, CantoExpeditions canto) {
        this(content, ranked, wire, modifier, seeds, record, settlement, canto,
                () -> System.nanoTime() / 1_000_000);
    }

    ExpeditionSessions(ExpeditionContent content, RankedSessions ranked, WireContract wire,
                       WorldModifier.Source modifier, IntSupplier seeds, Consumer<Map<String, Object>> record,
                       LocalSettlement settlement, CantoExpeditions canto, LongSupplier ossuaryClock) {
        this.ossuaryClock = ossuaryClock;
        this.content = content;
        this.ranked = ranked;
        this.wire = wire;
        this.modifier = modifier;
        this.seeds = seeds;
        this.record = record;
        this.settlement = settlement;
        this.canto = canto;
    }

    /** True while any expedition has not reached its ending (its content is pinned until then). */
    synchronized boolean hasSession(String id) { return sessions.containsKey(id); }

    synchronized boolean hasActiveRun() {
        return sessions.values().stream().anyMatch(run -> run.snapshot == null || run.snapshot.exploration().ending() == null);
    }

    void useOssuarySeeds(Function<String, Integer> source) { localOssuarySeed = source; }

    void useLayoutHistory(ToLongFunction<String> history, String owner) {
        layoutHistory = history;
        layoutOwner = owner;
    }

    private boolean outbreak;

    /** #519: the region state for the next solo command. The caller logs it with the command. */
    synchronized void outbreak(boolean active) { outbreak = active; }

    synchronized void useSoloRoutes(CantoExpeditions routes) { canto = routes; }

    synchronized void useCantoRoster(CantoExpeditions source) {
        cantoRoster = source == null ? null : new RankedSessions(source.ranked(), wire, seeds, ignored -> {});
    }

    synchronized void bindAccount(long account) {
        if (account <= 0) throw new IllegalArgumentException("Invalid account");
        this.account = account;
    }

    synchronized HostedAuthority.TradeCompany tradeCompany(long account) {
        var basis = settlement.tradeBasis();
        TradeInventory previous = basis.inventory();
        var gear = previous == null ? new TreeMap<String, TradeInventory.Item>() : new TreeMap<>(previous.gear());
        var stock = previous == null ? new TreeMap<String, Integer>() : new TreeMap<>(previous.supplies());
        var issued = previous == null ? new TreeSet<String>() : new TreeSet<>(previous.issuedRoster());
        int observed = previous == null ? 0 : previous.observedSettlements();
        var current = new TreeSet<String>();
        for (var member : basis.roster()) {
            current.add(member.id());
            if (!issued.add(member.id())) continue;
            var rules = LocalSettlement.PRIESTESS.equals(member.role()) ? cantoRoster : ranked;
            if (rules == null) throw new IllegalStateException("Priestess roster requires the Canto I class catalogue");
            for (var item : rules.starterGear(member)) {
                gear.put(instanceId(account, item.id()), new TradeInventory.Item(item.templateId(), item.kind(), member.id(), false));
            }
        }
        for (var recent : basis.receipts().subList(observed, basis.receipts().size())) {
            applyReceiptToTradeInventory(account, recent, gear, stock);
        }
        gear.replaceAll((id, item) -> item.equippedMember() == null || current.contains(item.equippedMember()) ? item
                : item.equipped(null));
        var inventory = new TradeInventory(gear, stock, issued, basis.receipts().size());
        return new HostedAuthority.TradeCompany(inventory, basis.dust(), Exploration.MAX_PACK_SLOTS, hasActiveRun());
    }

    private void applyReceiptToTradeInventory(long account, Map<String, Object> receipt, Map<String, TradeInventory.Item> gear,
                                              Map<String, Integer> stock) {
        for (Object entry : (List<?>) receipt.getOrDefault("burns", List.of())) {
            var burn = (Map<?, ?>) entry;
            if (!"pack_wipe".equals(burn.get("source"))) gear.remove(instanceId(account, (String) burn.get("item_id")));
        }
        var recordedWear = receipt.get("gear_wear") instanceof Map<?, ?> rows ? rows : Map.of();
        for (Object entry : (List<?>) receipt.getOrDefault("recovered_gear", List.of())) {
            var recovered = (Map<?, ?>) entry;
            String template = (String) recovered.get("template_id");
            var kind = ranked.equipmentKind(template);
            if (kind != null) {
                String id = instanceId(account, (String) recovered.get("id"));
                var wear = ForgeWear.read(recordedWear.get(id));
                if (wear != null) gear.put(id, new TradeInventory.Item(template, kind, null, id.contains(":forge:"), null, wear));
                else gear.putIfAbsent(id, new TradeInventory.Item(template, kind, null, false));
            }
        }
        recordedWear.forEach((id, condition) -> gear.computeIfPresent((String) id, (key, item) -> {
            var wear = ForgeWear.read(condition);
            return (wear.broken() ? item.equipped(null) : item).withWear(wear);
        }));
        if (receipt.get("consumed_coop_supplies") instanceof Map<?, ?> used) {
            used.forEach((id, amount) -> stock.computeIfPresent((String) id, (key, previous) -> {
                int left = previous - ((Number) amount).intValue();
                if (left < 0) throw new IllegalStateException("Co-op supplies overdraw the account");
                return left == 0 ? null : left;
            }));
        }
        for (Object entry : (List<?>) receipt.getOrDefault("secured_loot", List.of())) {
            if (entry instanceof String id && ranked.equipmentKind(id) == null) stock.merge(id, 1, Math::addExact);
        }
    }

    private static String instanceId(long account, String legacyId) {
        return FallenGear.inventoryId(account, legacyId);
    }

    /** The classes that embarked on {@code session}, in party order; empty for an unknown session. */
    synchronized java.time.Instant bossAt(String session) {
        Run run = sessions.get(session);
        return run == null ? null : run.journey.bossAt;
    }

    synchronized List<CharacterJourney> journeys(String session) {
        Run run = sessions.get(session);
        return run == null ? List.of() : run.journey.report(run, run.rewardScenario, "");
    }

    synchronized List<String> roles(String session) {
        Run run = sessions.get(session);
        if (run == null) return List.of();
        if (run.embarked != null) return run.embarked.stream().map(LocalSettlement.Character::role).toList();
        return ((List<?>) run.commands.get(0).get("party_roles")).stream().map(String::valueOf).toList();
    }

    /** Switches to another content version between expeditions (ADR-04 part 2); the company is kept. */
    synchronized void use(ExpeditionContent next, RankedSessions nextRanked) {
        if (hasActiveRun()) throw new IllegalStateException("Content is pinned while an expedition is active");
        content = next;
        ranked = nextRanked;
    }

    synchronized Map<String, Object> reply(Object payload) {
        return reply(payload, false, null, null, true);
    }

    synchronized FallenGear.Origin recoveryOrigin(String session) {
        Run run = sessions.get(session);
        if (run == null || !run.recoveryEnabled) return null;
        var items = FallenGear.unclaimed(run.snapshot);
        if (items.isEmpty()) return null;
        return FallenGear.origin(run, (String) run.commands.getFirst().get("scenario_id"), items);
    }

    synchronized Map<String, Object> reply(Object payload, boolean enableRecoveryForNewRuns, Boolean dustDrop) {
        return reply(payload, enableRecoveryForNewRuns, dustDrop, null);
    }

    synchronized Map<String, Object> reply(Object payload, boolean enableRecoveryForNewRuns, Boolean dustDrop, Integer pinnedVariant) {
        return reply(payload, enableRecoveryForNewRuns, dustDrop, pinnedVariant, false);
    }

    synchronized Map<String, Object> reply(Object payload, boolean enableRecoveryForNewRuns, Boolean dustDrop,
                                           Integer pinnedVariant, boolean miningEnabled) {
        return reply(payload, enableRecoveryForNewRuns, dustDrop, pinnedVariant, miningEnabled, false);
    }

    synchronized Map<String, Object> reply(Object payload, boolean enableRecoveryForNewRuns, Boolean dustDrop,
                                           Integer pinnedVariant, boolean miningEnabled, boolean forgeEnabled) {
        return reply(payload, enableRecoveryForNewRuns, dustDrop, pinnedVariant, miningEnabled, forgeEnabled, false);
    }

    synchronized Map<String, Object> reply(Object payload, boolean enableRecoveryForNewRuns, Boolean dustDrop,
                                           Integer pinnedVariant, boolean miningEnabled, boolean forgeEnabled,
                                           boolean priestessEnabled) {
        priestessEnabled = priestessEnabled && cantoRoster != null;
        goldServices = dustDrop != null;
        String id = requestId(payload);
        if (!wire.validRequest(payload)) return error(id, "invalid_message", false);
        var request = (Map<?, ?>) payload;
        if (!VERSIONS.equals(request.get("versions"))) return error(id, "unsupported_version", false);
        String session = (String) request.get("session_id");
        Run run = sessions.get(session);
        if ("query_request".equals(request.get("type"))) {
            var query = (Map<?, ?>) request.get("query");
            if ("get_sanctuary".equals(query.get("type"))) {
                try {
                    var response = envelope("view_result", id, session, settlement.revision());
                    response.put("view", sanctuary(true, priestessEnabled));
                    return wire.validResponse(response) ? response : error(id, "temporarily_unavailable", true);
                } catch (IOException unavailable) {
                    return error(id, "temporarily_unavailable", true);
                }
            }
            return run == null ? error(id, "unknown_session", false) : query(id, session, run, query);
        }
        String key = (String) request.get("idempotency_key");
        long expected = ((Number) request.get("expected_revision")).longValue();
        var command = (Map<?, ?>) request.get("command");
        String kind = (String) command.get("type");
        if (HUB.contains(kind)) return hub(id, session, key, expected, command, priestessEnabled);
        var receipt = run == null ? null : run.receipts.get(key);
        if (receipt != null) {
            if (expected != receipt.revision() || !receipt.command().equals(command)) return error(id, "idempotency_conflict", false);
            var repeated = new HashMap<>(receipt.response());
            repeated.put("request_id", id);
            return repeated;
        }
        if (expected != (run == null ? 0 : run.revision)) return error(id, "stale_revision", true);

        long now = ossuaryClock.getAsLong();
        Transition accepted;
        if (kind.equals("start_run")) {
            Object roles = command.get("party_roles");
            Object ids = command.get("party_ids");
            String scenario = (String) command.get("scenario_id");
            boolean isCanto = !"expedition".equals(scenario);
            if (run != null || isCanto && (canto == null || !canto.soloRoutes().contains(scenario))
                    || (roles == null) == (ids == null) || isCanto && dustDrop != null && ids == null) {
                return error(id, "invalid_command", false);
            }
            var rules = isCanto ? new RankedSessions(canto.ranked(), wire, seeds, ignored -> {}) : ranked;
            if (roles instanceof List<?> listed && !rules.fits(listed)) {
                return error(id, "invalid_command", false);
            }
            WorldModifier pinned;
            List<LocalSettlement.Character> embarked = null;
            var tier = content.tier((String) command.get("tier"));
            var fearful = new ArrayList<String>();
            try {
                if (settlement.contains(session)) return rejection(id, new Rejected("expedition_already_settled", false));
                if (ids instanceof List<?> chosen) {
                    embarked = settlement.embark(chosen, away());
                    for (var member : embarked) {
                        var answer = tier.willingness(member.level());
                        if (answer == ExpeditionContent.Willingness.REFUSES) {
                            return rejection(id, new Rejected(tier.refusal(member.level()), false));
                        }
                        if (answer == ExpeditionContent.Willingness.AFRAID) fearful.add(member.id());
                    }
                    roles = embarked.stream().map(LocalSettlement.Character::role).toList();
                }
            } catch (LocalSettlement.Refused refused) {
                return rejection(id, new Rejected(refused.reason, false));
            } catch (IOException unavailable) {
                return error(id, "temporarily_unavailable", true);
            }
            try {
                pinned = modifier.load();
            } catch (IOException | IllegalArgumentException invalidModifier) {
                return error(id, "invalid_command", false);
            }
            if (!isCanto && embarked != null && ((List<?>) roles).contains(LocalSettlement.PRIESTESS)) {
                if (cantoRoster == null) return error(id, "invalid_command", false);
                rules = cantoRoster;
            }
            if (!rules.fits((List<?>) roles)) return error(id, "invalid_command", false);
            SupplySelection selected = null;
            if (command.containsKey("supplies")) {
                if (account == 0 || embarked == null) return error(id, "invalid_command", false);
                selected = selectSupplies(tradeCompany(account).inventory(), (List<?>) command.get("supplies"));
                if (selected == null) return error(id, "invalid_command", false);
            }
            if (dustDrop != null && embarked != null && selected == null) {
                selected = new SupplySelection(tradeCompany(account).inventory(), List.of());
            }
            boolean rotate = pinnedVariant != null || canto != null && canto.version() >= DungeonRotation.VERSION;
            boolean vary = !rotate && isCanto && canto.version() >= OssuaryDungeon.VERSION
                    && OssuaryDungeon.usesVariants(scenario, tier.id());
            int seed = vary && localOssuarySeed != null ? localOssuarySeed.apply(tier.id()) : seeds.getAsInt();
            if (vary && localOssuarySeed == null && Integer.valueOf(OssuaryDungeon.variant(seed)).equals(lastOssuaryVariant.get(tier.id()))) seed++;
            Integer variant = pinnedVariant;
            if (rotate && variant == null) {
                try {
                    int version = canto.version();
                    long ordinal = DungeonRotation.tracksHistory(tier.id())
                            ? layoutHistory.applyAsLong(DungeonRotation.historyKey(scenario, version)) : 0;
                    variant = DungeonRotation.pick(scenario, tier.id(), layoutOwner, ordinal, seed, version);
                } catch (java.io.UncheckedIOException unavailable) {
                    return error(id, "temporarily_unavailable", true);
                }
            }
            var route = isCanto ? canto.route(scenario, tier.id(), seed, variant) : null;
            run = start(session, (List<?>) roles, embarked, seed, pinned, tier, rules, route,
                    selected == null ? content.supplies() : selected.items(), variant,
                    forgeEnabled && account > 0 ? tradeCompany(account).inventory() : settlement.tradedInventory());
            run.embarkedAt = now;
            if (miningEnabled && variant != null) run.minerals = content.minerals();
            if (forgeEnabled && embarked != null && account > 0) enableForge(run);
            if (selected != null) {
                settlement.restoreTrade(selected.inventory(), 0);
                run.ownedSupplies = true;
            }
            run.rewardScenario = scenario;
            run.hostedEconomy = dustDrop != null;
            run.recoveryEnabled = enableRecoveryForNewRuns && embarked != null;
            var opening = new ArrayList<Map<String, Object>>();
            opening.add(Map.of("type", "run_started", "room_id", run.layout.entry()));
            // A frightened member still embarks on a tier they fear, and says so (#235).
            var lines = new CommandRandom(run.snapshot.exploration().seed() ^ 0x5EA4F00D, 1);
            for (String member : fearful) {
                opening.add(Map.of("type", "fear_spoken", "member_id", member,
                        "line_id", FEAR_LINES.get(lines.below(FEAR_LINES.size()))));
            }
            accepted = new Transition(run.snapshot, List.copyOf(opening));
        } else {
            if (run == null) return error(id, "unknown_session", false);
            run.outbreak = outbreak;
            Step result = advance(run, kind, command, true, null, now);
            if (result instanceof Rejected rejected) return rejection(id, rejected);
            accepted = (Transition) result;
        }

        long revision = Math.incrementExact(expected);
        var response = envelope("command_result", id, session, revision);
        if (!run.snapshot.exploration().roomId().equals(accepted.snapshot().exploration().roomId())) {
            run.entered(accepted.snapshot().exploration(), now);
        }
        var claims = run.mineralClaims;
        if (accepted.pickup() != null) {
            claims = new HashMap<>(claims);
            claims.put(accepted.pickup().id(), accepted.pickup().claim());
        }
        response.put("view", view(run, accepted.snapshot(), now, claims, accepted.dustHit()));
        response.put("events", accepted.events());
        if (!wire.validResponse(response)) throw new IllegalStateException("Invalid expedition authority projection");
        if (accepted.snapshot().settlement() != null) {
            try {
                settlement.settle(session, accepted.snapshot().settlement(),
                        run.embarked == null ? null : accepted.snapshot().minds(), run.tier.xp(),
                        run.recoveryEnabled ? FallenGear.deferredIds(accepted.snapshot()) : Set.of());
                if (run.ownedSupplies) returnSupplies(accepted.snapshot().settlement());
            } catch (IOException unavailable) {
                return error(id, "temporarily_unavailable", true);
            }
        }
        run.revision = revision;
        run.snapshot = accepted.snapshot();
        run.mineralClaims = claims;
        run.acceptDust(accepted.dustHit());
        run.commands.add(Map.copyOf(command));
        if (run.snapshot.ossuary() != null || run.variant != null) run.operationTimes.add(now);
        run.journey.observe(accepted.events());
        run.events.addAll(accepted.events());
        run.receipts.put(key, new Receipt(expected, Map.copyOf(command), Map.copyOf(response)));
        sessions.putIfAbsent(session, run);
        if (kind.equals("start_run") && run.variant == null && run.variableOssuary()) {
            lastOssuaryVariant.put(run.tier.id(), OssuaryDungeon.variant(run.snapshot.exploration().seed()));
        }
        if (run.snapshot.exploration().ending() != null) record.accept(run.trace());
        return response;
    }

    WorldModifier cooperativeModifier() throws IOException { return modifier.load(); }

    void enableForge(Run run) {
        run.gearAccount = account;
        var items = tradeCompany(account).inventory().gear();
        for (var member : run.party.roster()) {
            for (var gear : member.loadout()) {
                String id = instanceId(account, gear.id());
                var item = items.get(id);
                var condition = item == null ? ForgeWear.starter(gear.templateId()) : item.condition();
                if (condition != null) {
                    run.wear.put(id, condition);
                    run.wearGear.put(id, new WornGear(member.id(), gear.kind()));
                }
            }
        }
    }

    List<Exploration.PackItem> coopSupplies(Run run, List<?> requested) {
        var selected = selectSupplies(tradeCompany(account).inventory(), requested);
        if (selected == null) throw new HostedCoopExpedition.Refused("invalid_supplies");
        var reserved = new TreeMap<String, Integer>();
        selected.items().forEach(item -> reserved.merge(item.id(), 1, Math::addExact));
        run.coopSupplies = Map.copyOf(reserved);
        return selected.items();
    }

    private record WornGear(String member, ExpeditionConsequences.GearKind kind) {}

    MineralDeposits mineralCatalogue() { return content.minerals(); }

    /** Prepares a detached company for a party that has checked both company locks. */
    synchronized Run prepareCoop(String session, List<String> selected, String scenario, String difficulty, int seed, WorldModifier pinned, CantoExpeditions cooperativeCanto, Integer variant,
                                 boolean forgeEnabled, boolean sharedPriestessRules) throws IOException, LocalSettlement.Refused {
        boolean isCanto = !"expedition".equals(scenario);
        if (selected.size() != CoopPartyRules.JOINT_MEMBERS && selected.size() != CoopPartyRules.COMBAT_RANKS || hasActiveRun()
                || isCanto && (cooperativeCanto == null || !CantoExpeditions.ROUTES.contains(scenario))) {
            throw new LocalSettlement.Refused("invalid_party");
        }
        var tier = content.tier(difficulty);
        var roster = settlement.embark(selected, away());
        for (var member : roster) {
            if (tier.willingness(member.level()) == ExpeditionContent.Willingness.REFUSES) {
                throw new LocalSettlement.Refused(tier.refusal(member.level()));
            }
        }
        var rules = isCanto ? new RankedSessions(cooperativeCanto.ranked(), wire, seeds, ignored -> {})
                : sharedPriestessRules ? cantoRoster : ranked;
        if (rules == null) throw new LocalSettlement.Refused("invalid_party");
        var route = isCanto ? cooperativeCanto.route(scenario, tier.id(), seed, variant) : null;
        return start(session, roster.stream().map(LocalSettlement.Character::role).toList(), roster, seed, pinned, tier, rules, route,
                content.supplies(), variant, forgeEnabled ? tradeCompany(account).inventory() : settlement.tradedInventory());
    }

    static Map<String, Object> cooperativeEffect(String session, Run run, Map<String, Object> receipt, Set<String> deferred) {
        var roster = run.embarked.stream().map(member -> member.with(run.snapshot.minds().get(member.id()), member.restingUntil()).stored()).toList();
        if (!deferred.isEmpty()) return Map.of("session", session, "receipt", receipt, "roster", roster, "experience", run.tier.xp(),
                "deferred_gear_ids", deferred.stream().sorted().toList());
        return Map.of("session", session, "receipt", receipt, "roster", roster, "experience", run.tier.xp());
    }

    private Run start(String session, List<?> roles, List<LocalSettlement.Character> embarked, int seed,
                      WorldModifier pinned, ExpeditionContent.Tier tier, RankedSessions rules, CantoExpeditions.Route route,
                      List<Exploration.PackItem> supplies, Integer variant, TradeInventory inventory) {
        int layoutSeed = variant == null ? seed : tier.id().equals("easy") ? 417 : variant;
        var layout = route == null ? content.generator().generate(layoutSeed, true, true) : route.layout();
        boolean ossuary = route != null && route.version() >= 5 && route.boss().equals(OssuaryDungeon.BOSS);
        boolean moonwatch = route != null && route.version() >= DungeonRotation.VERSION && route.boss().equals(MoonwatchDungeon.BOSS);
        boolean riptide = route != null && route.version() >= RiptideDungeon.VERSION && route.boss().equals(RiptideDungeon.BOSS);
        boolean tidewardenGrotto = route != null && route.version() >= TidewardenDungeon.VERSION && route.boss().equals(TidewardenDungeon.BOSS);
        boolean directRoute = route != null && route.version() >= CantoExpeditions.EXPLORE_AND_FIGHT;
        var exploration = new Exploration(layout, route == null ? content.features(layout, layoutSeed) : route.features(),
                tidewardenGrotto ? TidewardenDungeon.CAMPS : riptide ? RiptideDungeon.CAMPS : moonwatch ? MoonwatchDungeon.CAMPS : ossuary ? OssuaryDungeon.CAMPS : Set.of(),
                directRoute);
        var party = embarked == null ? rules.prepare(roles, seed) : rules.prepare(roles,
                embarked.stream().map(LocalSettlement.Character::id).toList(),
                embarked.stream().map(LocalSettlement.Character::seed).toList(),
                embarked.stream().map(LocalSettlement.Character::level).toList(), inventory);
        var carried = new TreeMap<String, StressMind.State>();
        if (embarked != null) embarked.forEach(member -> carried.put(member.id(), member.mind()));
        var members = party.units().stream().map(unit -> new Exploration.Member(unit.id(), unit.stats().maxHp(),
                unit.hp(), carried.getOrDefault(unit.id(), StressMind.initial(0)).stress(), unit.stats().dexterity(),
                unit.id().startsWith("rogue_") ? 15 : 0, unit.stats().deathblowResistance(), false)).toList();
        var started = exploration.start(seed, route == null ? content.light() : route.light(), pinned.decay(), members, supplies);
        var minds = new TreeMap<String, StressMind.State>();
        members.forEach(member -> minds.put(member.id(), carried.getOrDefault(member.id(), StressMind.initial(0))));
        var consequences = ExpeditionConsequences.embark(session, party.roster());
        return new Run(exploration, layout, pinned, party, embarked, tier, rules, route, variant, new Snapshot(started, null, Map.copyOf(minds), 0,
                consequences, null, directRoute ? null : tidewardenGrotto ? TidewardenDungeon.START : riptide ? RiptideDungeon.START : moonwatch ? MoonwatchDungeon.START : ossuary ? OssuaryDungeon.Progress.EMPTY : null));
    }

    private record SupplySelection(TradeInventory inventory, List<Exploration.PackItem> items) {}

    private static SupplySelection selectSupplies(TradeInventory inventory, List<?> requested) {
        var remaining = new TreeMap<>(inventory.supplies());
        var items = new ArrayList<Exploration.PackItem>();
        var seen = new TreeSet<String>();
        for (Object value : requested) {
            var row = (Map<?, ?>) value;
            String item = (String) row.get("id");
            int quantity = ((Number) row.get("quantity")).intValue();
            int available = remaining.getOrDefault(item, 0);
            if (!ForgeSupplies.carryable(item) || !seen.add(item) || quantity < 1 || quantity > available || items.size() + quantity > Exploration.MAX_PACK_SLOTS) return null;
            if (quantity == available) remaining.remove(item); else remaining.put(item, available - quantity);
            for (int index = 0; index < quantity; index++) items.add(new Exploration.PackItem(item, Exploration.ItemKind.SUPPLY));
        }
        return new SupplySelection(new TradeInventory(inventory.gear(), remaining, inventory.issuedRoster(),
                inventory.observedSettlements()), List.copyOf(items));
    }

    private void returnSupplies(Map<String, Object> receipt) {
        var inventory = tradeCompany(account).inventory();
        var stock = new TreeMap<>(inventory.supplies());
        for (Object value : (List<?>) receipt.get("returned_pack")) {
            var row = (Map<?, ?>) value;
            if ("supply".equals(row.get("kind"))) stock.merge((String) row.get("id"), 1, Math::addExact);
        }
        settlement.restoreTrade(new TradeInventory(inventory.gear(), stock, inventory.issuedRoster(),
                inventory.observedSettlements()), 0);
    }

    /** The Sanctuary projection with each member's answer to every tier and the tier experience (#235). */
    private Map<String, Object> sanctuary(boolean includeDeathTarget, boolean priestessEnabled) throws IOException {
        var view = new HashMap<String, Object>(settlement.sanctuary(away(), priestessEnabled));
        var roster = new ArrayList<Map<String, Object>>();
        for (var row : (List<?>) view.get("roster")) {
            var member = new HashMap<String, Object>();
            ((Map<?, ?>) row).forEach((key, value) -> member.put((String) key, value));
            int level = ((Number) member.get("level")).intValue();
            var answers = new TreeMap<String, Object>();
            for (String tier : ExpeditionContent.TIERS) {
                answers.put(tier, content.tier(tier).willingness(level).name().toLowerCase(Locale.ROOT));
            }
            member.put("willingness", answers);
            roster.add(Map.copyOf(member));
        }
        view.put("roster", List.copyOf(roster));
        if (canto != null) view.put("routes", canto.soloRoutes());
        if (goldServices) view.put("rest_currency", "gold");
        view.put("tiers", ExpeditionContent.TIERS.stream().map(tier -> {
            long xp = content.tier(tier).xp();
            return includeDeathTarget ? Map.<String, Object>of("id", tier, "xp", xp,
                    "death_risk_target_percent", (long) DungeonRisk.target(tier)) : Map.<String, Object>of("id", tier, "xp", xp);
        }).toList());
        try {
            view.put("modifier", modifier.load().snapshot());  // the risk preview: what the next Embark pins (#111)
        } catch (IllegalArgumentException invalid) {
            // no preview; Embark rejects the same modifier with invalid_command
        }
        return Map.copyOf(view);
    }

    /** Characters on an expedition that has not ended cannot be embarked or serviced. */
    synchronized boolean canDepart(List<String> roster) {
        try {
            settlement.embark(roster, away());
            return true;
        } catch (LocalSettlement.Refused refused) {
            return false;
        } catch (IOException failure) {
            throw new java.io.UncheckedIOException(failure);
        }
    }

    private Set<String> away() {
        var away = new TreeSet<String>();
        sessions.values().stream().filter(run -> run.embarked != null && run.snapshot.exploration().ending() == null)
                .forEach(run -> run.embarked.forEach(member -> away.add(member.id())));
        return away;
    }

    private Map<String, Object> hub(String id, String session, String key, long expected, Map<?, ?> command,
                                    boolean priestessEnabled) {
        var receipt = hubReceipts.get(key);
        if (receipt != null) {
            if (expected != receipt.revision() || !receipt.command().equals(command)) return error(id, "idempotency_conflict", false);
            var repeated = new HashMap<>(receipt.response());
            repeated.put("request_id", id);
            return repeated;
        }
        try {
            if (expected != settlement.revision()) return error(id, "stale_revision", true);
            String kind = (String) command.get("type");
            settlement.act(kind, (String) command.get(kind.equals("rest") ? "member_id" : "recruit_id"),
                    seeds.getAsInt(), away(), goldServices, priestessEnabled);
            var response = envelope("command_result", id, session, settlement.revision());
            response.put("view", sanctuary(false, priestessEnabled));
            response.put("events", List.of());
            if (!wire.validResponse(response)) throw new IllegalStateException("Invalid Sanctuary projection");
            hubReceipts.put(key, new Receipt(expected, Map.copyOf(command), Map.copyOf(response)));
            return response;
        } catch (LocalSettlement.Refused refused) {
            return rejection(id, new Rejected(refused.reason, false));
        } catch (IOException unavailable) {
            return error(id, "temporarily_unavailable", true);
        }
    }

    Step advanceCoopExploration(Run run, String kind, Map<?, ?> command, Consumer<Exploration.PackItem> overflow, long now) {
        return advance(run, kind, command, false, overflow, now);
    }

    private Step advance(Run run, String kind, Map<?, ?> command, boolean openRankedBattle,
                         Consumer<Exploration.PackItem> overflow, long now) {
        var state = run.withReinforcements(run.snapshot.exploration(), now);
        if (state.ending() != null) return new Rejected("expedition_ended", false);
        var fight = run.snapshot.fight();
        var consequences = run.snapshot.consequences();
        var mind = new ExpeditionMind(run.party.minds(), run.snapshot.minds(), run.snapshot.revealedThrough());
        if (fight != null) {
            var action = RankedSessions.action(kind, command);
            if (action == null) return new Rejected("combat_active", false);
            if (!(fight.engine().command(fight.state(), action, mind) instanceof RankedBattle.Accepted accepted)) {
                return Rejected.INVALID;
            }
            return acceptBattle(run, state, fight.engine(), accepted, mind, consequences, List.of(), now);
        }
        if (kind.equals("mine")) {
            Object id = command.get("deposit_id");
            return DustVeins.isVein(id) ? mineDust(run, state, id, mind, consequences, openRankedBattle, now)
                    : mineSolo(run, state, id);
        }
        var progress = run.snapshot.ossuary();
        String routedDestination = null;
        if ("move".equals(kind) && run.shifting()) {
            if (!(command.get("ossuary_shift") instanceof Number shift) || shift.longValue() != run.ossuaryShift(now)) {
                return new Rejected("ossuary_passage_shifted", true);
            }
            routedDestination = run.visibleExits(state, now).get(command.get("exit_id"));
            // A closed door can still exist in the static layout. Never fall back to a
            // static Move for a hidden exit in an explore-and-fight expedition.
            if (routedDestination == null && run.route != null && run.route.version() >= CantoExpeditions.EXPLORE_AND_FIGHT)
                return Rejected.INVALID;
        }
        if (progress != null) {
            String room = state.roomId();
            boolean working = !progress.complete(room);
            var mechanism = run.mechanism(room);
            if ("move".equals(kind)) {
                routedDestination = run.gatedExits(state, run.visibleExits(state, now), progress).get(command.get("exit_id"));
                if (routedDestination == null || mechanism != null && progress.startedAt() != null) {
                    return new Rejected("ossuary_route_locked", false);
                }
            }
            if ("extract".equals(kind) && room.equals(run.layout.extraction()) && (working || !state.objectiveDone())) {
                return new Rejected("ossuary_route_locked", false);
            }
            if ("interact".equals(kind) && working) {
                if (!progress.input(room, mechanism).equals(command.get("supply_id")) || run.engine.encounterId(state) != null
                        || state.party().stream().noneMatch(member -> !member.dead() && member.id().equals(command.get("member_id")))) {
                    return Rejected.INVALID;
                }
                var next = progress.advance(room, now, mechanism);
                if (next == null) return new Rejected("ossuary_operation_in_progress", true);
                return new Transition(new Snapshot(state, null, run.snapshot.minds(), run.snapshot.revealedThrough(),
                        consequences, null, next), List.of());
            }
        }
        String field = "use_field_item".equals(kind) ? (String) command.get("item_id") : null;
        String subject = (String) command.get("member_id");
        boolean onePerRun = ForgeSupplies.SPLINT.equals(field) || ForgeSupplies.SHIM.equals(field) || ForgeSupplies.WHETSTONE.equals(field);
        String use = onePerRun ? subject + "/" + field : null;
        if (use != null && run.usedField.contains(use)) return Rejected.INVALID;
        var action = run.shifting() && routedDestination != null
                ? new Exploration.RoutedMove(routedDestination)
                : explorationCommand(kind, command);
        Map<String, Object> recovered = null;
        ForgeWear patch = null;
        String patchedItem = null;
        if ("patch_in_camp".equals(kind)) {
            patchedItem = (String) command.get("gear_id");
            var condition = run.wear.get(patchedItem);
            if (condition == null || !run.campForPatch(state) || run.engine.encounterId(state) != null
                    || run.campPatches.getOrDefault(patchedItem, -1) == state.transitions()
                    || state.party().stream().noneMatch(member -> !member.dead() && member.id().equals(run.wearGear.get((String) command.get("gear_id")).member())))
                return Rejected.INVALID;
            try { patch = condition.patch(run.wearGear.get(patchedItem).kind()); }
            catch (IllegalStateException invalid) { return Rejected.INVALID; }
            action = new Exploration.UseCampKit("canto1:forge_" + condition.kit().toLowerCase(Locale.ROOT));
        }
        if ("recover_gear".equals(kind)) {
            String member = (String) command.get("member_id");
            String item = (String) command.get("item_id");
            try {
                var recovery = ExpeditionConsequences.recover(consequences, state.roomId(), member, item, state.pack());
                consequences = recovery.run();
                boolean tongs = ForgeSupplies.count(state.pack(), ForgeSupplies.TONGS) > 0 && recovery.stressCost() > 0;
                action = new Exploration.RecoverGear(member, item, Math.max(0, recovery.stressCost() - (tongs ? 2 : 0)), tongs);
                recovered = Map.of("type", "gear_recovered", "member_id", member, "item_id", item);
            } catch (ExpeditionConsequences.RuleError failure) {
                return new Rejected(failure.code(), "pack_full".equals(failure.code()));
            }
        }
        if (action == null) return Rejected.INVALID;
        if ("move".equals(kind)) state = run.engine.withLightDecay(state, Math.min(100, run.modifier.decay() + (run.outbreak ? OUTBREAK_LIGHT : 0)));
        var result = overflow != null && action instanceof Exploration.Interact interaction
                ? run.engine.interactWithOverflow(state, interaction, mind, overflow) : run.engine.apply(state, action, mind);
        if (result instanceof Exploration.Rejected failure) return new Rejected(failure.code(), failure.retryable());
        var accepted = (Exploration.Accepted) result;
        var events = project(accepted.events());
        if (recovered != null) events.add(recovered);
        if (use != null) {
            run.usedField.add(use);
            if (!ForgeSupplies.SPLINT.equals(field)) run.preparedField.add(use);
        }
        if (patch != null) {
            run.wear.put(patchedItem, patch);
            run.campPatches.put(patchedItem, state.transitions());
        }
        var next = accepted.state();
        for (var event : accepted.events()) {
            if ("member_died".equals(event.kind())) {
                consequences = ExpeditionConsequences.recordDeath(consequences, (String) event.data().get("member_id"),
                        (String) event.data().get("source"), (String) event.data().get("room_id"), null);
            }
        }
        if ("move".equals(kind) && run.patrolWaits(next)) next = run.engine.meetPatrol(next, OssuaryDungeon.PATROL);
        if (next.pendingEncounter() == null || !openRankedBattle) {
            return new Transition(snapshot(run, next, null, mind, consequences, accepted.packBeforeEnding()), events);
        }
        return openBattle(run, next, mind, consequences, events, now);
    }

    private Transition openBattle(Run run, Exploration.State next, ExpeditionMind mind,
                                  ExpeditionConsequences.Run consequences, List<Map<String, Object>> events, long now) {
        var encounter = next.pendingEncounter();
        var baseline = new HashMap<String, RankedBattle.Unit>();
        run.party.units().forEach(unit -> baseline.put(unit.id(), unit));
        run.battleWorn.clear();
        run.hastened = false;
        var deployed = new ArrayList<RankedBattle.Unit>();
        for (var member : next.party()) {
            if (member.dead()) continue;
            var unit = run.tune(baseline.get(member.id()), member.id(), next.light());
            deployed.add(new RankedBattle.Unit(unit.id(), unit.size(), unit.stats(), unit.weaponMin(), unit.weaponMax(),
                    unit.skills(), member.hp(), unit.conditions()));
        }
        var features = liveOaths(run.party.features(), deployed);
        var setup = prepareBattle(run, next, features);
        int bandages = (int) next.pack().stream().filter(ExpeditionSessions::bandage).count();
        int retreatAdjustment = switch (next.lightBand()) {
            case BRIGHT -> 5;
            case DIM -> 0;
            case DARK -> -5;
            case PITCH -> -10;
        };
        mind.startBattle();
        var combatStock = new TreeMap<>(Map.of("bandage", bandages));
        ForgeSupplies.COMBAT.forEach(id -> {
            int count = ForgeSupplies.count(next.pack(), id);
            if (count > 0) combatStock.put(id, count);
        });
        if (setup.enemies().stream().anyMatch(unit -> unit.id().equals("foe_canto1:root_mother"))) {
            combatStock.put(Exploration.OIL, (int) next.pack().stream().filter(ExpeditionSessions::oil).count());
        }
        var opened = setup.battle().begin(next.seed(), next.sequence(), encounter.id(), deployed, setup.enemies(), next.light(),
                retreatAdjustment, encounter.sealed(), encounter.opening(), combatStock, mind);
        return acceptBattle(run, next, setup.battle(), opened, mind, consequences, events, now);
    }

    RankedSessions.BattleSetup prepareBattle(Run run, Exploration.State next, CharacterCombat features) {
        String encounter = next.pendingEncounter().id();
        var drawn = run.route == null
                ? content.formation(encounter, run.tier, new CommandRandom(next.seed() ^ 0x4F0E5EED, next.sequence()))
                : run.route.formations().get(encounter);
        // #521: only the fights placed in a room grow with the tier. A patrol met on the way there is one foe.
        if (run.route != null && encounter.equals(OssuaryDungeon.PATROL)
                && !(run.route.features().get(next.roomId()) instanceof Exploration.Encounter)) drawn = drawn.subList(0, 1);
        boolean authoredBoss = run.route != null && run.route.boss().equals(encounter);
        var setup = authoredBoss ? run.rules.prepareBattle(drawn, features)
                : run.rules.prepareBattle(drawn, features, run.tier.enemyLevel(), run.tier.damageBonus(), run.tier.hpBonus());
        if (!authoredBoss || run.route.version() < CantoExpeditions.EXPLORE_AND_FIGHT) return setup;
        var foes = run.route.version() < CantoExpeditions.BOSS_TIERS ? setup.enemies()
                : setup.enemies().stream().map(unit -> DungeonTier.boss(unit, encounter, run.tier.id())).toList();
        var battle = setup.battle().withoutRoomInteractions();
        if (run.route.version() >= CantoExpeditions.STILLED && encounter.equals(TidewardenDungeon.BOSS)) battle = battle.withStilling();
        return new RankedSessions.BattleSetup(battle, foes);
    }

    private Transition acceptBattle(Run run, Exploration.State state, RankedBattle engine, RankedBattle.Accepted accepted,
                                    ExpeditionMind mind, ExpeditionConsequences.Run consequences, List<Map<String, Object>> before, long now) {
        var battle = accepted.state();
        var changed = new TreeSet<String>();
        for (var event : accepted.events()) run.recordWear(event, "", battle.encounterId(), changed);
        if (!changed.isEmpty() && battle.outcome() == RankedBattle.Outcome.ACTIVE) {
            var units = new TreeMap<String, RankedBattle.Unit>();
            run.party.units().stream().filter(unit -> changed.contains(unit.id()))
                    .forEach(unit -> units.put(unit.id(), run.tune(unit, unit.id(), state.light())));
            battle = engine.refreshGear(battle, units);
        }
        // The accepted turn keeps its order. Ordinary foes are faster from the next plan, until this fight ends.
        if (run.hastens(battle) && !run.hastened) {
            run.hastened = true;
            battle = engine.hasten(battle, OUTBREAK_SPEED);
        }
        var events = new ArrayList<>(before);
        String battleId = "battle-" + state.sequence();
        for (var event : accepted.events()) {
            if ("unit_died".equals(event.get("type")) && run.party.minds().containsKey(event.get("unit_id"))) {
                consequences = ExpeditionConsequences.recordDeath(consequences, (String) event.get("unit_id"),
                        "combat", state.roomId(), battleId);
            }
        }
        var next = snapshot(run, state, new Fight(engine, battle), mind, consequences, List.of());
        // Projections publish the current intents. An intermediate reroll has no separate visibility grant.
        boolean fullIntents = state.lightBand().showsFullIntent() && battle.outcome() == RankedBattle.Outcome.ACTIVE
                && projection(run, next).frame() == StressMind.Frame.NORMAL
                && (run.snapshot.fight() == null || projection(run, run.snapshot).frame() == StressMind.Frame.NORMAL);
        accepted.events().stream().filter(event -> fullIntents || !"intent_changed".equals(event.get("type")))
                .forEach(events::add);

        if (battle.outcome() == RankedBattle.Outcome.ACTIVE) {
            return new Transition(next, events);
        }
        var members = battleParty(state, battle, next.minds());
        var pack = battlePack(state.pack(), battle.items());
        var outcome = switch (battle.outcome()) {
            case DEFEAT -> Exploration.BattleOutcome.WIPE;
            case RETREAT -> Exploration.BattleOutcome.RETREAT;
            case VICTORY -> Exploration.BattleOutcome.VICTORY;
            case ACTIVE -> throw new IllegalStateException("Cannot settle an active battle");
        };
        if (outcome == Exploration.BattleOutcome.VICTORY) {
            if (run.embarked != null) run.journey.victory(battle, run.embarked.stream()
                    .map(LocalSettlement.Character::id).toList(), run.route == null ? "" : run.route.boss(),
                    next.minds(), Map.of());
            if (run.journey.bossAt == null && run.route != null && run.route.boss().equals(battle.encounterId()))
                run.journey.bossAt = java.time.Instant.ofEpochMilli(now);
            if (run.recordPatrolVictory(battle.encounterId(), state.roomId(), now)) {
                consequences = ExpeditionConsequences.recordVictory(consequences, battleId);
            }
        }
        var handoff = new Exploration.ResolveBattle(outcome, members, battle.light(), pack, battle.sequence());
        if (!(run.engine.apply(state, handoff) instanceof Exploration.Accepted resolved)) {
            throw new IllegalStateException("Invalid internal ranked expedition handoff");
        }
        events.addAll(project(resolved.events()));
        return new Transition(snapshot(run, resolved.state(), null, mind, consequences, resolved.packBeforeEnding()), events);
    }

    private static CharacterCombat liveOaths(CharacterCombat original, List<RankedBattle.Unit> deployed) {
        var alive = deployed.stream().map(RankedBattle.Unit::id).collect(java.util.stream.Collectors.toSet());
        var perks = new TreeMap<>(original.fighterPerks());
        perks.replaceAll((id, value) -> !value.oathWardId().isEmpty() && !alive.contains(value.oathWardId())
                ? new CharacterCombat.Perks(value.opportunist(), value.fieldSurgery(), "") : value);
        return new CharacterCombat(perks, original.skillRules());
    }

    static Snapshot snapshot(Run run, Exploration.State state, Fight fight, ExpeditionMind mind,
                                     ExpeditionConsequences.Run consequences, List<Exploration.PackItem> endingPack) {
        Map<String, Object> receipt = null;
        if (state.ending() != null) {
            var settled = ExpeditionConsequences.settle(ExpeditionConsequences.Home.empty(), consequences,
                    state.ending(), endingPack, List.of(), run.carriedDust);
            receipt = receiptView(settled.receipt());
            if (!run.wear.isEmpty() || !run.coopSupplies.isEmpty()) {
                var equipment = new TreeMap<String, Object>();
                var recovered = settled.receipt().recoveredGear().stream().map(gear -> instanceId(run.gearAccount, gear.id()))
                        .collect(java.util.stream.Collectors.toSet());
                run.wear.forEach((id, condition) -> {
                    var worn = run.wearGear.get(id);
                    if (worn.kind() == ExpeditionConsequences.GearKind.TRINKET) condition = condition.lose(1);
                    if (recovered.contains(id)) condition = condition.recovered();
                    equipment.put(id, condition.snapshot());
                });
                var result = new HashMap<>(receipt);
                if (!equipment.isEmpty()) result.put("gear_wear", equipment);
                if (!run.coopSupplies.isEmpty()) {
                    var consumed = new TreeMap<>(run.coopSupplies);
                    for (var item : settled.receipt().returnedPack()) {
                        if (item.kind() == Exploration.ItemKind.SUPPLY && consumed.containsKey(item.id()))
                            consumed.compute(item.id(), (id, amount) -> amount - 1);
                    }
                    consumed.values().removeIf(amount -> amount <= 0);
                    if (!consumed.isEmpty()) result.put("consumed_coop_supplies", consumed);
                }
                receipt = Map.copyOf(result);
            }
            var rewards = new HashMap<>(receipt);
            boolean quest = run.rewardScenario != null && run.rewardScenario.startsWith("canto1:quest_");
            rewards.put("gold_awarded", run.embarked == null ? 0 : ExpeditionReward.gold(state.ending(), quest,
                    consequences.victories().size(), !settled.receipt().securedLoot().isEmpty()));
            if (run.embarked == null && run.hostedEconomy) {
                for (String key : List.of("secured_loot", "recovered_gear", "burns")) rewards.put(key, List.of());
            }
            receipt = Map.copyOf(rewards);
        }
        return new Snapshot(state, fight, mind.snapshot(), mind.revealedThrough(), consequences, receipt, run.snapshot.ossuary());
    }

    // #519 trial values, off unless luna.director.effects is set. Dust, gold, the boss and running fights do not change.
    static final int OUTBREAK_LIGHT = 1;
    static final int OUTBREAK_PATROL_PERCENT = 15;
    static final int OUTBREAK_SPEED = 1;

    private static Step mineSolo(Run run, Exploration.State state, Object id) {
        if (state.pendingEncounter() != null || run.engine.encounterId(state) != null) {
            return new Rejected("invalid_command", false);
        }
        var deposit = run.deposits(state).stream().filter(node -> node.id().equals(id)).findFirst().orElse(null);
        if (deposit == null) return new Rejected("invalid_command", false);
        long owner = run.mineralOwner;
        int capacity = Exploration.mineralCapacity(state.pack(), deposit.mineral());
        var harvest = MineralDeposits.collect(deposit, run.mineralClaims.get(deposit.id()), owner, Map.of(owner, capacity), null);
        if (harvest == null) return new Rejected(capacity == 0 ? "pack_full" : "invalid_command", false);
        var carried = Exploration.carryMinerals(state, deposit.mineral(), harvest.collected().get(owner));
        return new Transition(withPack(run.snapshot, carried), List.of(packChanged(carried)),
                new MineralPickup(deposit.id(), harvest.claim()));
    }

    private Step mineDust(Run run, Exploration.State state, Object id, ExpeditionMind mind,
                          ExpeditionConsequences.Run consequences, boolean openRankedBattle, long now) {
        var hit = run.canMineDust(state) ? run.dustVeins.strike(state.roomId(), id) : null;
        if (hit == null) return new Rejected("invalid_command", false);

        String encounter = null;
        String patrol = run.route == null ? "watch_post" : OssuaryDungeon.PATROL;
        if (hit.strikes() == 4 && new CommandRandom(state.seed() ^ 0x44555354 ^ hit.id().hashCode(), 1).below(100) < 25
                && (run.route == null || run.route.formations().containsKey(patrol))) {
            encounter = patrol;
        }
        var mined = run.engine.mineDust(state, encounter);
        var events = project(mined.events());
        if (encounter != null && openRankedBattle) {
            var result = openBattle(run, mined.state(), mind, consequences, events, now);
            return new Transition(result.snapshot(), result.events(), null, hit);
        }
        return new Transition(withPack(run.snapshot, mined.state()), events, null, hit);
    }

    static Snapshot withPack(Snapshot snapshot, Exploration.State carried) {
        return new Snapshot(carried, snapshot.fight(), snapshot.minds(), snapshot.revealedThrough(),
                snapshot.consequences(), snapshot.settlement(), snapshot.ossuary());
    }

    static Map<String, Object> packChanged(Exploration.State state) {
        return Map.of("type", "pack_changed", "used_slots", state.pack().size(), "capacity", Exploration.MAX_PACK_SLOTS);
    }

    private static List<Exploration.Member> battleParty(Exploration.State state, RankedBattle.State battle,
                                                      Map<String, StressMind.State> stress) {
        var members = new ArrayList<Exploration.Member>();
        for (var member : state.party()) {
            if (member.dead()) members.add(member);
            else {
                var fighter = battle.fighter(member.id());
                members.add(new Exploration.Member(member.id(), member.maxHp(), fighter.hp(), stress.get(member.id()).stress(),
                        member.checkAttribute(), member.stealthModifier(), member.deathblowResistance(), fighter.dead()));
            }
        }
        members.sort(Comparator.comparingInt(member -> member.dead() ? 5 : battle.fighter(member.id()).rank()));
        return members;
    }

    private static List<Exploration.PackItem> battlePack(List<Exploration.PackItem> pack, Map<String, Integer> stock) {
        long spent = pack.stream().filter(ExpeditionSessions::bandage).count() - stock.getOrDefault("bandage", 0);
        long oil = stock.containsKey(Exploration.OIL)
                ? pack.stream().filter(ExpeditionSessions::oil).count() - stock.get(Exploration.OIL) : 0;
        if (spent < 0 || oil < 0) throw new IllegalStateException("Battle created supply stock");
        var remaining = new ArrayList<Exploration.PackItem>();
        for (var item : pack) {
            if (spent > 0 && bandage(item)) spent--;
            else if (oil > 0 && oil(item)) oil--;
            else remaining.add(item);
        }
        var fieldUse = new TreeMap<String, Integer>();
        for (String id : ForgeSupplies.COMBAT) {
            int used = ForgeSupplies.count(pack, id) - stock.getOrDefault(id, 0);
            if (used != 0) fieldUse.put(id, used);
        }
        return fieldUse.isEmpty() ? remaining : ForgeSupplies.spend(remaining, fieldUse);
    }

    private static boolean oil(Exploration.PackItem item) {
        return item.kind() == Exploration.ItemKind.SUPPLY && item.id().equals(Exploration.OIL);
    }

    private static boolean bandage(Exploration.PackItem item) {
        return item.kind() == Exploration.ItemKind.SUPPLY && item.id().equals("bandage");
    }

    private static Exploration.Command explorationCommand(String kind, Map<?, ?> command) {
        String member = (String) command.get("member_id");
        return switch (kind) {
            case "move" -> new Exploration.Move((String) command.get("exit_id"));
            case "interact" -> new Exploration.Interact(member, (String) command.get("supply_id"));
            case "approach" -> new Exploration.Approach(member, false, command.get("initiative") == null ? null
                    : Exploration.Initiative.valueOf(((String) command.get("initiative")).toUpperCase(Locale.ROOT)));
            case "avoid" -> new Exploration.Approach(member, true);
            case "camp" -> new Exploration.CampRest(member,
                    Exploration.CampSkill.valueOf(((String) command.get("skill")).toUpperCase(Locale.ROOT)));
            case "discard" -> new Exploration.Discard(((Number) command.get("slot")).intValue());
            case "use_oil" -> new Exploration.UseOil();
            case "use_field_item" -> new Exploration.UseFieldItem(member, (String) command.get("item_id"));
            case "extract" -> new Exploration.Extract();
            case "desperate_retreat" -> new Exploration.DesperateRetreat();
            default -> null;
        };
    }

    private static List<Map<String, Object>> project(List<Exploration.Event> events) {
        var visible = new ArrayList<Map<String, Object>>();
        for (var event : events) {
            var data = event.data();
            switch (event.kind()) {
                case "encounter_started" -> { /* RankedBattle produces the shared battle_started event. */ }
                case "room_entered" -> visible.add(Map.of("type", "room_entered", "room_id", data.get("room_id")));
                case "hp_changed" -> visible.add(Map.of("type", "hp_changed", "unit_id", data.get("member_id"), "hp", data.get("hp")));
                case "last_breath_started" -> visible.add(Map.of("type", "last_breath", "unit_id", data.get("member_id")));
                case "last_breath_ended" -> visible.add(Map.of("type", "last_breath_ended", "unit_id", data.get("member_id")));
                case "member_died" -> visible.add(Map.of("type", "unit_died", "unit_id", data.get("member_id"),
                        "source", data.get("source")));
                default -> {
                    var fields = new HashMap<String, Object>(data);
                    fields.put("type", event.kind());
                    for (String key : List.of("band", "outcome", "skill", "ending", "reward")) {
                        if (fields.get(key) instanceof String value) fields.put(key, value.toLowerCase(Locale.ROOT));
                    }
                    visible.add(Map.copyOf(fields));
                }
            }
        }
        return visible;
    }

    private Map<String, Object> query(String id, String session, Run run, Map<?, ?> query) {
        if ("get_view".equals(query.get("type"))) {
            var response = envelope("view_result", id, session, run.revision);
            response.put("view", view(run, run.snapshot));
            return response;
        }
        var fight = run.snapshot.fight();
        if (fight == null) return error(id, "invalid_command", false);
        var preview = fight.engine().preview(fight.state(), (String) query.get("skill_id"), (String) query.get("target_id"));
        if (preview == null) return error(id, "invalid_command", false);
        var response = envelope("preview_result", id, session, run.revision);
        response.put("preview", Map.of("frame", token(projection(run, run.snapshot).frame()),
                "skill_id", preview.skillId(), "target_id", preview.targetId(),
                "hit_percent", preview.hitPercent()));
        return response;
    }

    synchronized Map<String, Object> presentation(String session, long revision, String skill, String target) {
        Run run = sessions.get(session);
        if (run == null || run.revision != revision) return Map.of();
        var snapshot = run.snapshot;
        var fight = snapshot.fight();
        var moonwatch = defeatedMoonwatch();
        var data = fight == null ? ExpeditionPresentation.exploration(run, moonwatch)
                : ExpeditionPresentation.combat(run.rules, fight.engine(), fight.state(), ExpeditionPresentation.company(snapshot),
                        snapshot.minds(), true, projection(run, snapshot).frame() == StressMind.Frame.NORMAL, skill, target);
        return Map.of("version", 1, "expedition", session, "revision", revision, "metadata", data);
    }

    synchronized boolean defeatedMoonwatch() {
        return sessions.values().stream().anyMatch(run -> ExpeditionPresentation.defeatedMoonwatch(run.events));
    }

    Map<String, Object> view(Run run, Snapshot snapshot) {
        return view(run, snapshot, ossuaryClock.getAsLong());
    }

    Map<String, Object> view(Run run, Snapshot snapshot, long now) {
        return view(run, snapshot, now, run.mineralClaims, null);
    }

    private Map<String, Object> view(Run run, Snapshot snapshot, long now,
                                     Map<String, MineralDeposits.Claim> claims, DustVeins.Hit pendingDust) {
        var state = run.withReinforcements(snapshot.exploration(), now);
        var fight = snapshot.fight();
        if (fight != null) {
            var projected = projection(run, snapshot);
            var view = new HashMap<>(run.rules.combatView(fight.engine(), fight.state(), id -> {
                var mind = snapshot.minds().get(id);
                return mind == null ? 0 : mind.stress();
            }, false));
            view.put("frame", token(projected.frame()));
            view.put("intents", projected.intents().stream().map(StressMind.VisibleIntent::payload).toList());
            return view;
        }
        if (state.ending() != null) return Map.of("type", "complete", "outcome", outcome(state.ending()),
                "ending", token(state.ending()), "reward", token(state.ending().reward()), "pack", packView(state.pack()),
                "settlement", run.recoveryEnabled ? FallenGear.deferredReceipt(snapshot.settlement(), FallenGear.deferredIds(snapshot)) : snapshot.settlement());
        var room = run.layout.rooms().get(state.roomId());
        long living = state.party().stream().filter(member -> !member.dead()).count();
        var fallen = run.engine.availableActions(state).contains("desperate_retreat")
                ? ExpeditionConsequences.recoverable(snapshot.consequences(), state.roomId()) : List.<ExpeditionConsequences.Fallen>of();
        var actions = new ArrayList<>(run.engine.availableActions(state));
        if (!fallen.isEmpty()) actions.add("recover_gear");
        if (!run.wear.isEmpty() && run.campForPatch(state) && run.engine.encounterId(state) == null) actions.add("patch_in_camp");
        var exits = run.visibleExits(state, now);
        var progress = snapshot.ossuary();
        if (progress != null) {
            exits = run.gatedExits(state, exits, progress);
            if (progress.startedAt() != null && run.mechanism(room.id()) != null) exits = Map.of();
            if (exits.isEmpty()) actions.remove("move");
            if (!progress.complete(room.id())) {
                actions.remove("extract");
                actions.remove("interact");
                if (run.engine.encounterId(state) == null) actions.add("interact");
            }
        }
        String chartMode = switch (run.tier.id()) {
            case "easy" -> "provided";
            case "hell" -> "none";
            default -> "sketch";
        };
        var chartRooms = switch (chartMode) {
            case "provided" -> run.layout.rooms().values().stream()
                    .filter(cell -> cell.kind() != DungeonGenerator.Kind.HIDDEN || state.discoveredHidden().contains(cell.id()))
                    .sorted(Comparator.comparing(DungeonGenerator.Room::id)).toList();
            case "sketch" -> List.of(room);
            default -> List.<DungeonGenerator.Room>of();
        };
        var expedition = new HashMap<String, Object>(Map.of("light_band", token(state.lightBand()), "room_template", room.template(),
                "feature", run.engine.visibleFeature(state), "actions", List.copyOf(actions),
                "party", state.party().stream().filter(member -> !member.dead()).map(member -> Map.of("id", member.id(), "hp", member.hp(),
                        "max_hp", member.maxHp(), "stress", member.stress())).toList(), "pack", packView(state.pack()),
                "hunger", Map.of("rooms_until_meal", 6 - state.transitions() % 6, "rations_required", (living + 1) / 2),
                "map", chartRooms.stream().map(cell -> Map.<String, Object>of("room_id", cell.id(),
                        "x", cell.cell().x(), "y", cell.cell().y(), "visited", state.visited().contains(cell.id()),
                        "template", cell.template())).toList(),
                "fallen_gear", fallen.stream().map(item -> gearView(item.gear(), item.memberId())).toList()));
        if (!run.wear.isEmpty()) expedition.put("forge_gear", run.wear.entrySet().stream().map(row -> {
            String id = row.getKey();
            return Map.of("id", id, "member_id", run.wearGear.get(id).member(), "wear", row.getValue().snapshot(),
                    "camp_available", run.campPatches.getOrDefault(id, -1) != state.transitions());
        }).toList());
        var deposits = new ArrayList<Map<String, Object>>();
        if (state.pendingEncounter() == null && run.engine.encounterId(state) == null) {
            for (var deposit : run.deposits(state)) {
                var claim = claims.get(deposit.id());
                int left = claim == null ? deposit.quantity() : claim.remaining().getOrDefault(run.mineralOwner, 0);
                if (left > 0) deposits.add(Map.of("id", deposit.id(), "mineral", deposit.mineral(), "quantity", left));
            }
        }
        if (!deposits.isEmpty()) expedition.put("mineral_deposits", List.copyOf(deposits));
        if (run.dustVeins != null) {
            expedition.put("dust_budget", run.dustVeins.budget);
            int incoming = pendingDust != null && pendingDust.strikes() == DustVeins.STRIKES ? DustVeins.YIELD : 0;
            expedition.put("dust_carried", run.carriedDust + incoming);
            if (run.canMineDust(state)) {
                var veins = run.dustVeins.view(state.roomId(), pendingDust);
                if (!veins.isEmpty()) expedition.put("dust_veins", veins);
            }
        }
        expedition.put("chart_mode", chartMode);
        if (run.shifting()) expedition.put("ossuary_shift", run.ossuaryShift(now));
        if (run.reinforcements()) {
            expedition.put("ossuary_reinforcements", run.patrolVictories.containsKey(state.roomId()) && run.engine.encounterId(state) != null);
        }
        if (chartMode.equals("provided")) {
            var ids = new TreeSet<String>();
            chartRooms.forEach(cell -> ids.add(cell.id()));
            expedition.put("chart_links", chartRooms.stream().flatMap(cell -> cell.exits().values().stream()
                    .filter(ids::contains).map(target -> cell.id().compareTo(target) < 0
                            ? List.of(cell.id(), target) : List.of(target, cell.id())))
                    .distinct().sorted(Comparator.comparing(link -> String.join(" ", link))).toList()); // Map.of order differs per JVM
        }
        if (run.procedural() && ProceduralDungeon.generated(room)) {
            expedition.put("room_plan", run.roomPlan(room, exits.keySet()));
        }
        if (!expedition.containsKey("room_plan") && run.route != null
                && (run.route.version() == 4 || run.variant != null && progress == null
                && (run.route.version() < CantoExpeditions.EXPLORE_AND_FIGHT || !run.tier.id().equals("easy")))
                && room.template().startsWith("canto1:")) {
            expedition.put("room_seed", CantoDungeon.roomSeed(run.variant == null ? state.seed() : run.variant, room.id()));
        }
        String encounter = run.engine.encounterId(state);
        if (progress != null) {
            if (!progress.complete(room.id()) && encounter == null) {
                expedition.put("ossuary_station", progress.station(room.id(), now,
                        run.mechanism(room.id()), run.route.version()));
            }
            if (room.id().equals("h1") && run.route.boss().equals(OssuaryDungeon.BOSS)) {
                expedition.put("ossuary_seals", (progress.complete("w3") ? 1 : 0) + (progress.complete("e3") ? 1 : 0));
            }
            if (run.tidewardenGrotto() && room.id().equals("h0")) {
                expedition.put("tidewarden_anchors", TidewardenDungeon.anchors(progress));
            }
        }
        if (progress != null && run.route.version() >= 6 && state.objectiveDone()) {
            expedition.put("ossuary_evidence", true);
        }
        // #288: the room's visible foe is the lead type of the encounter pool, so the client can show its art.
        if (encounter != null) expedition.put("foe_type_id", (run.route == null
                ? content.enemies(encounter, run.tier) : run.route.formations().get(encounter)).getFirst());
        return Map.of("type", "exploration", "room_id", state.roomId(), "light", state.light(), "encounters", List.of(),
                "exits", List.copyOf(exits.keySet()), "expedition", expedition);
    }

    private static Map<String, Object> receiptView(ExpeditionConsequences.Receipt receipt) {
        return Map.ofEntries(Map.entry("ending", token(receipt.ending())), Map.entry("dust_awarded", receipt.lunaDustGained()),
                Map.entry("deaths", receipt.memorials().stream().map(death -> Map.of("character", death.name(),
                        "member_id", death.memberId(), "portrait", death.portrait(), "history", death.history(),
                        "cause", death.cause(), "place", death.roomId(), "epitaph", death.epitaph())).toList()),
                Map.entry("burns", receipt.tombstones().stream().map(ExpeditionSessions::burnView).toList()),
                Map.entry("secured_loot", receipt.securedLoot().stream().map(Exploration.PackItem::id).toList()),
                Map.entry("forfeited_loot", receipt.forfeitedLoot().stream().map(Exploration.PackItem::id).toList()),
                Map.entry("returned_pack", packView(receipt.returnedPack())),
                Map.entry("recovered_gear", receipt.recoveredGear().stream().map(gear ->
                        Map.of("id", gear.id(), "template_id", gear.templateId())).toList()),
                Map.entry("equipped_gear", receipt.survivors().stream().flatMap(member -> member.loadout().stream().map(gear ->
                        gearView(gear, member.id()))).toList()),
                Map.entry("survivors", receipt.survivors().stream().map(ExpeditionConsequences.Member::id).toList()));
    }

    private static Map<String, String> gearView(ExpeditionConsequences.Gear gear, String member) {
        return Map.of("id", gear.id(), "template_id", gear.templateId(), "member_id", member);
    }

    private static Map<String, Object> burnView(ExpeditionConsequences.Tombstone burn) {
        var row = new HashMap<String, Object>(Map.of("item", burn.templateId(), "item_id", burn.itemId(),
                "source", token(burn.source()), "quantity", burn.quantity()));
        if (burn.memberId() != null) row.put("member_id", burn.memberId());
        return Map.copyOf(row);
    }

    private StressMind.Projection projection(Run run, Snapshot snapshot) {
        var fight = snapshot.fight();
        var state = fight.state();
        var actor = state.actorId();
        var lastBreath = new TreeSet<String>();
        state.living(RankedBattle.Side.PARTY).stream().filter(RankedBattle.Fighter::lastBreath)
                .forEach(unit -> lastBreath.add(unit.id()));
        return StressMind.project(snapshot.minds().get(actor), run.party.minds().get(actor),
                run.rules.mindIntents(fight.engine(), state, lastBreath),
                lastBreath, state.round() <= snapshot.revealedThrough(), snapshot.exploration().lightBand().showsFullIntent(),
                state.seed(), state.sequence());
    }

    /** The route-aware simulation reads the run in-process even at tiers which project no navigation data. */
    synchronized String simulationExit(String session, String current) {
        var run = sessions.get(session);
        String next = "room-" + (Integer.parseInt(current.substring("room-".length())) + 1);
        return run.engine.visibleExits(run.snapshot.exploration()).entrySet().stream()
                .filter(exit -> exit.getValue().equals(next)).map(Map.Entry::getKey).findFirst().orElseThrow();
    }

    /** For the outbreak study: the exit towards {@code target}, or towards the nearest unseen room when it is null. */
    synchronized String simulationStep(String session, String target) { return simulationStep(sessions.get(session), target); }

    static String simulationStep(Run run, String target) {
        var state = run.snapshot.exploration();
        var layout = run.layout;
        var from = new HashMap<String, String>();
        var queue = new java.util.ArrayDeque<>(List.of(state.roomId()));
        from.put(state.roomId(), null);
        while (!queue.isEmpty()) {
            String room = queue.removeFirst();
            boolean found = target == null ? !state.visited().contains(room) && !room.equals(layout.extraction()) : room.equals(target);
            if (found && from.get(room) != null) {
                String step = room;
                while (!from.get(step).equals(state.roomId())) step = from.get(step);
                String next = step;
                return run.visibleExits(state, run.embarkedAt).entrySet().stream().filter(exit -> exit.getValue().equals(next))
                        .map(Map.Entry::getKey).findFirst().orElseThrow();
            }
            // Exploring stops short of the boss, so the last leg is the same for both study paths.
            if (target == null && run.route.boss().equals(encounterIn(run, room))) continue;
            var exits = room.equals(state.roomId()) ? run.visibleExits(state, run.embarkedAt) : layout.exitsByRoom().get(room);
            for (String next : exits.values()) if (!from.containsKey(next)) {
                if (target == null && run.route.boss().equals(encounterIn(run, next))) continue;
                from.put(next, room);
                queue.add(next);
            }
        }
        return null;
    }

    private static String encounterIn(Run run, String room) {
        return run.route.features().get(room) instanceof Exploration.Encounter encounter ? encounter.id() : null;
    }

    synchronized List<String> simulationTargets(String session) {
        var layout = sessions.get(session).layout;
        return List.of(layout.objective(), layout.extraction());
    }

    private static List<Map<String, Object>> packView(List<Exploration.PackItem> pack) {
        return pack.stream().map(item -> item.kind() == Exploration.ItemKind.MINERAL
                ? Map.<String, Object>of("id", item.id(), "kind", token(item.kind()), "quantity", item.quantity())
                : Map.<String, Object>of("id", item.id(), "kind", token(item.kind()))).toList();
    }

    private static String outcome(Exploration.Ending ending) {
        return switch (ending) {
            case FULL_EXTRACTION, PARTIAL_EXTRACTION -> "victory";
            case DESPERATE_RETREAT -> "retreat";
            case PARTY_WIPE -> "defeat";
        };
    }

    private static Map<String, Object> envelope(String type, String id, String session, long revision) {
        return new HashMap<>(Map.of("type", type, "request_id", id, "session_id", session, "versions", VERSIONS, "revision", revision));
    }

    private static Map<String, Object> rejection(String id, Rejected rejected) {
        var response = error(id, "invalid_command", rejected.retryable());
        if (rejected.reason() == null) return response;
        var result = new HashMap<>(response);
        result.put("error", Map.of("code", "invalid_command", "retryable", rejected.retryable(), "reason", rejected.reason()));
        return result;
    }

    sealed interface Step permits Transition, Rejected {}
    record Transition(Snapshot snapshot, List<Map<String, Object>> events, MineralPickup pickup,
                      DustVeins.Hit dustHit) implements Step {
        Transition(Snapshot snapshot, List<Map<String, Object>> events, MineralPickup pickup) {
            this(snapshot, events, pickup, null);
        }
        Transition(Snapshot snapshot, List<Map<String, Object>> events) { this(snapshot, events, null); }
    }
    private record MineralPickup(String id, MineralDeposits.Claim claim) {}
    record Rejected(String reason, boolean retryable) implements Step {
        static final Rejected INVALID = new Rejected(null, false);
    }
    record Snapshot(Exploration.State exploration, Fight fight, Map<String, StressMind.State> minds,
                            int revealedThrough, ExpeditionConsequences.Run consequences, Map<String, Object> settlement,
                            OssuaryDungeon.Progress ossuary) {
        Snapshot(Exploration.State exploration, Fight fight, Map<String, StressMind.State> minds,
                 int revealedThrough, ExpeditionConsequences.Run consequences, Map<String, Object> settlement) {
            this(exploration, fight, minds, revealedThrough, consequences, settlement, null);
        }
    }
    record Fight(RankedBattle engine, RankedBattle.State state) {}
    private record Receipt(long revision, Map<?, ?> command, Map<String, Object> response) {}

    static final class Run {
        final CharacterJourney.Log journey = new CharacterJourney.Log();
        final Exploration engine;
        final DungeonGenerator.Layout layout;
        final WorldModifier modifier;
        final RankedSessions.PreparedParty party;
        final List<LocalSettlement.Character> embarked;
        final ExpeditionContent.Tier tier;
        final RankedSessions rules;
        final CantoExpeditions.Route route;
        final Integer variant;
        final Map<String, Receipt> receipts = new HashMap<>();
        final List<Map<?, ?>> commands = new ArrayList<>();
        final List<Long> operationTimes = new ArrayList<>();
        final List<Map<String, Object>> events = new ArrayList<>();
        Snapshot snapshot;
        long revision;
        boolean recoveryEnabled;
        boolean ownedSupplies;
        long gearAccount;
        final Map<String, ForgeWear> wear = new TreeMap<>();
        final Map<String, WornGear> wearGear = new TreeMap<>();
        final Set<String> battleWorn = new TreeSet<>();
        final Set<String> usedField = new TreeSet<>();
        final Set<String> preparedField = new TreeSet<>();
        final Map<String, Integer> campPatches = new HashMap<>();

        boolean campForPatch(Exploration.State state) {
            return engine.visibleFeature(state).equals("camp") || sharedCamp(state.roomId())
                    || OssuaryDungeon.CAMPS.contains(state.roomId()) && route != null && route.boss().equals(OssuaryDungeon.BOSS);
        }
        Map<String, Integer> coopSupplies = Map.of();

        RankedBattle.Unit tune(RankedBattle.Unit unit, String member, int light) {
            var equipment = wearGear.entrySet().stream().filter(entry -> entry.getValue().member().equals(member))
                    .map(entry -> wear.get(entry.getKey())).toList();
            var tuned = equipment.isEmpty() ? unit : ForgeWear.tune(unit, equipment, light);
            var conditions = new ArrayList<>(tuned.conditions());
            if (preparedField.contains(member + "/" + ForgeSupplies.SHIM))
                conditions.add(new RankedBattle.Condition(RankedBattle.Status.SHIM, unit.id(), 1, 2, 1));
            if (preparedField.contains(member + "/" + ForgeSupplies.WHETSTONE))
                conditions.add(new RankedBattle.Condition(RankedBattle.Status.HONED, unit.id(), 1, 1, 1));
            return new RankedBattle.Unit(tuned.id(), tuned.size(), tuned.stats(), tuned.weaponMin(), tuned.weaponMax(), tuned.skills(),
                    tuned.hp(), conditions);
        }

        void recordWear(Map<String, Object> event, String prefix, String encounter, Set<String> changed) {
            if ("status_expired".equals(event.get("type")) && event.get("unit_id") instanceof String unit && unit.startsWith(prefix)) {
                String member = unit.substring(prefix.length());
                if ("shim".equals(event.get("status_id"))) preparedField.remove(member + "/" + ForgeSupplies.SHIM);
                if ("honed".equals(event.get("status_id"))) preparedField.remove(member + "/" + ForgeSupplies.WHETSTONE);
            }
            if (!"action_resolved".equals(event.get("type")) || wear.isEmpty()) return;
            String actor = (String) event.get("actor_id"), target = (String) event.get("target_id");
            int loss = route != null && route.boss().equals(encounter) ? 4 : 2;
            var skill = rules.skills().stream().filter(spec -> spec.id().equals(event.get("skill_id"))).findFirst().orElse(null);
            if (skill == null) return;
            wearGear.forEach((id, worn) -> {
                String member = prefix + worn.member();
                boolean weapon = worn.kind() == ExpeditionConsequences.GearKind.WEAPON && actor.equals(member);
                boolean armour = worn.kind() == ExpeditionConsequences.GearKind.ARMOR && target.equals(member)
                        && !"miss".equals(event.get("result"))
                        && (skill.kind() == RankedBattle.Kind.STRENGTH || skill.kind() == RankedBattle.Kind.DEXTERITY);
                if ((weapon || armour) && battleWorn.add(id)) {
                    ForgeWear before = wear.get(id), after = before.lose(loss);
                    wear.put(id, after);
                    if (before.durability() != 0 && after.durability() == 0) changed.add(member);
                }
            });
        }
        String rewardScenario;
        boolean hostedEconomy;
        MineralDeposits minerals;
        Map<String, MineralDeposits.Claim> mineralClaims = new HashMap<>();
        long mineralOwner;
        DustVeins dustVeins;
        int carriedDust;

        boolean canMineDust(Exploration.State state) {
            return dustVeins != null && state.pendingEncounter() == null && engine.encounterId(state) == null;
        }

        void acceptDust(DustVeins.Hit hit) {
            if (hit == null) return;
            carriedDust = Math.addExact(carriedDust, dustVeins.accept(hit));
        }

        List<MineralDeposits.Deposit> deposits(Exploration.State state) {
            return minerals == null ? List.of() : minerals.available(layout.rooms().get(state.roomId()).template(),
                    tier.id(), state.seed(), state.objectiveDone(), state.light());
        }
        /** Whether the region is in outbreak for the command being applied. The caller records it for the replay. */
        boolean outbreak;
        /** Rooms any member of the party has entered. Empty for a solo run, which has its own list. */
        Set<String> partyVisited = Set.of();

        boolean hastened;

        boolean hastens(RankedBattle.State battle) {
            return outbreak && route != null && !tier.id().equals("easy") && battle.outcome() == RankedBattle.Outcome.ACTIVE
                    && !route.boss().equals(battle.encounterId());
        }

        /** Only a room nobody has entered, without an encounter, objective or exit, can hide the extra patrol. Never on Easy. */
        boolean patrolWaits(Exploration.State entered) {
            String room = entered.roomId();
            return outbreak && !tier.id().equals("easy") && route != null && route.formations().containsKey(OssuaryDungeon.PATROL) && snapshot.ossuary() == null
                    && entered.pendingEncounter() == null && entered.ending() == null && engine.encounterId(entered) == null
                    && !snapshot.exploration().visited().contains(room) && !partyVisited.contains(room)
                    && !room.equals(layout.objective()) && !room.equals(layout.extraction()) && !sharedCamp(room)
                    && !"camp".equals(engine.visibleFeature(entered)) && !(OssuaryDungeon.CAMPS.contains(room) && route.boss().equals(OssuaryDungeon.BOSS))
                    && new CommandRandom(entered.seed() ^ 0x5190B4EA ^ room.hashCode(), 1).below(100) < OUTBREAK_PATROL_PERCENT;
        }

        long embarkedAt;
        String annexEntry;
        private final Map<String, Long> patrolVictories = new HashMap<>();

        boolean variableOssuary() {
            return route != null && route.boss().equals(OssuaryDungeon.BOSS)
                    && route.version() >= OssuaryDungeon.VERSION && !tier.id().equals("easy");
        }

        boolean moonwatch() { return route != null && route.boss().equals(MoonwatchDungeon.BOSS) && variant != null; }
        boolean riptide() { return route != null && route.boss().equals(RiptideDungeon.BOSS) && route.version() >= RiptideDungeon.VERSION; }
        boolean tidewardenGrotto() { return route != null && route.boss().equals(TidewardenDungeon.BOSS) && route.version() >= TidewardenDungeon.VERSION; }
        boolean sharedCamp(String room) {
            return moonwatch() && MoonwatchDungeon.CAMPS.contains(room) || riptide() && RiptideDungeon.CAMPS.contains(room)
                    || tidewardenGrotto() && TidewardenDungeon.CAMPS.contains(room);
        }
        private long geometryEpoch;
        void matchRoomGeometry(Run occupant) { geometryEpoch = occupant.geometryEpoch; }

        boolean procedural() {
            return route != null && variant != null && (route.version() == ProceduralDungeon.VERSION
                    || route.version() >= CantoExpeditions.EXPLORE_AND_FIGHT && ProceduralDungeon.supports(route.boss())
                    && !tier.id().equals("easy"));
        }

        Map<String, Object> roomPlan(DungeonGenerator.Room room, Set<String> exits) {
            if (route.version() < CantoExpeditions.EXPLORE_AND_FIGHT)
                return ProceduralDungeon.plan(room, variant, geometryEpoch, exits);
            return ProceduralDungeon.travelPlan(room, variant, geometryEpoch, exits, tier.id());
        }

        boolean shifting() { return (variant != null || variableOssuary()) && tier.id().equals("hell"); }
        boolean reinforcements() { return shifting() || (variant != null || variableOssuary()) && tier.id().equals("hard"); }
        long ossuaryShift(long now) { return Math.max(0, now - embarkedAt) / DungeonRotation.SHIFT_MS; }

        OssuaryDungeon.Station mechanism(String room) {
            if (tidewardenGrotto()) return TidewardenDungeon.mechanism(room);
            if (riptide()) return RiptideDungeon.mechanism(room);
            return moonwatch() ? MoonwatchDungeon.mechanism(room) : OssuaryDungeon.mechanism(room, route.version());
        }

        Map<String, String> gatedExits(Exploration.State state, Map<String, String> exits, OssuaryDungeon.Progress progress) {
            if (tidewardenGrotto()) return TidewardenDungeon.gated(state, exits, progress);
            if (riptide()) return RiptideDungeon.gated(state, exits, progress);
            return moonwatch() ? MoonwatchDungeon.gated(state, exits, progress) : progress.exits(state, exits);
        }

        Map<String, String> visibleExits(Exploration.State state, long now) {
            var exits = engine.visibleExits(state);
            if (!shifting()) return exits;
            long phase = ossuaryShift(now);
            if (procedural() && state.roomId().startsWith("gen_")) return ProceduralDungeon.shiftingPassage(state.roomId(), exits, phase);
            if (tidewardenGrotto()) return TidewardenDungeon.shifted(state, layout, exits, phase, annexEntry);
            if (riptide()) return RiptideDungeon.shifted(state, layout, exits, phase, annexEntry);
            if (moonwatch()) return MoonwatchDungeon.shifted(state, layout, exits, phase, annexEntry);
            if (variableOssuary()) return OssuaryDungeon.exits(state, layout, exits, phase, annexEntry);
            return DungeonRotation.rotateDoors(exits, phase);
        }

        void entered(Exploration.State state, long now) {
            if (procedural() && shifting()) geometryEpoch = ossuaryShift(now);
            if (shifting() && state.previousRoom() != null) {
                if (tidewardenGrotto()) annexEntry = TidewardenDungeon.annexEntry(state.previousRoom(), state.roomId(), annexEntry);
                else if (riptide()) annexEntry = RiptideDungeon.annexEntry(state.previousRoom(), state.roomId(), annexEntry);
                else if (moonwatch()) annexEntry = MoonwatchDungeon.annexEntry(state.previousRoom(), state.roomId(), annexEntry);
                else if (variableOssuary()) annexEntry = OssuaryDungeon.annexEntry(state.previousRoom(), state.roomId(), annexEntry);
            }
        }

        Exploration.State withReinforcements(Exploration.State state, long now) {
            Long cleared = patrolVictories.get(state.roomId());
            return cleared != null && now - cleared >= DungeonRotation.REINFORCEMENT_MS ? engine.reopenEncounter(state) : state;
        }

        boolean recordPatrolVictory(String encounter, String room, long now) {
            if (!reinforcements()) return true;
            boolean patrol = route != null ? OssuaryDungeon.PATROL.equals(encounter)
                    : layout.rooms().get(room).kind() != DungeonGenerator.Kind.SEALED;
            return !patrol || patrolVictories.put(room, now) == null;
        }

        Run(Exploration engine, DungeonGenerator.Layout layout, WorldModifier modifier,
            RankedSessions.PreparedParty party, List<LocalSettlement.Character> embarked, ExpeditionContent.Tier tier,
            RankedSessions rules, CantoExpeditions.Route route, Integer variant, Snapshot snapshot) {
            this.engine = engine;
            this.layout = layout;
            this.modifier = modifier;
            this.party = party;
            this.embarked = embarked;
            if (embarked != null) dustVeins = new DustVeins(layout, tier.id());
            this.tier = tier;
            this.rules = rules;
            this.route = route;
            this.variant = variant;
            this.snapshot = snapshot;
        }

        Map<String, Object> trace() {
            var state = snapshot.exploration();
            var trace = new HashMap<String, Object>(Map.of("versions", VERSIONS, "seed", state.seed(), "commands", List.copyOf(commands), "events", List.copyOf(events),
                    "modifier", modifier.snapshot(), "ending", token(state.ending()), "outcome", outcome(state.ending()),
                    "state_hash", digest(state.hash() + "\n" + ContentJson.write(modifier.snapshot())
                            + "\n" + party.units() + "\n" + party.features() + "\n" + new TreeMap<>(party.minds())
                            + "\n" + new TreeMap<>(snapshot.minds()) + "\n" + ContentJson.write(snapshot.settlement()))));
            if (snapshot.ossuary() != null || variant != null) trace.put("operation_times", List.copyOf(operationTimes));
            if (variant != null) {
                trace.put("layout_version", DungeonRotation.VERSION);
                trace.put("layout_variant", variant);
            }
            if (route != null && route.version() > 1) trace.put("layout_version", route.version());
            if (route != null && route.version() >= 3) {
                var chunks = new TreeMap<String, Object>();
                var exits = route.layout().exitsByRoom();
                route.layout().rooms().forEach((id, room) -> chunks.put(id, List.of(room.cell().x(), room.cell().y(),
                        room.kind().name(), room.template(), exits.get(id))));
                if (route.version() == 4) chunks.put("tile_seed", state.seed());
                trace.put("layout_hash", digest(ContentJson.write(chunks)));
            }
            // Rest timing is a Sanctuary concern. The replay needs each member's identity and carried mind.
            if (embarked != null) trace.put("embarked", embarked.stream().map(member -> member.with(member.mind(), 0)
                    .stored()).toList());
            return Map.copyOf(trace);
        }
    }

    static void replay(Path root, Path log) throws IOException {
        if (!(ContentJson.read(ContentText.read(log)) instanceof Map<?, ?> expected)
                || !(expected.get("commands") instanceof List<?> commands) || commands.isEmpty()
                || !(expected.get("seed") instanceof Long seed) || seed.intValue() != seed) {
            throw new IllegalArgumentException("Invalid expedition replay input");
        }
        int version = expected.get("layout_version") instanceof Long value ? Math.toIntExact(value) : 1;
        if (!matchesReplay(root, expected, commands, seed, version)) {
            boolean oldCanto = !expected.containsKey("layout_version") && commands.getFirst() instanceof Map<?, ?> start
                    && String.valueOf(start.get("scenario_id")).startsWith("canto1:");
            // The first v2 preview predated layout_version. Its checksum still
            // validates after replay with that specific grammar.
            if (!oldCanto || !matchesReplay(root, expected, commands, seed, 2)) {
                throw new IllegalArgumentException("Expedition replay trace or state hash mismatch");
            }
        }
        System.out.println("EXPEDITION REPLAY MATCH " + expected.get("ending") + " " + expected.get("state_hash"));
    }

    private static boolean matchesReplay(Path root, Map<?, ?> expected, List<?> commands, Long seed, int version)
            throws IOException {
        WorldModifier modifier = WorldModifier.parse(expected.get("modifier"));
        var wire = new WireContract(root.resolve("contracts/wire/schema.json"));
        var content = RankedEncounterContent.load(root);
        var ranked = new RankedSessions(content, wire, seed::intValue, ignored -> {});
        var results = new ArrayList<Map<String, Object>>();
        var replayClock = new AtomicLong();
        var sessions = new ExpeditionSessions(ExpeditionContent.load(root, content), ranked, wire,
                () -> modifier, seed::intValue, results::add, expected.get("embarked") instanceof List<?> embarked
                        ? LocalSettlement.replaying(embarked) : new LocalSettlement(null),
                CantoExpeditions.load(root, version), replayClock::get);
        List<?> operationTimes = expected.get("operation_times") instanceof List<?> times ? times : List.of();
        if (version >= 5 && operationTimes.size() != commands.size()) return false;
        Integer variant = expected.get("layout_variant") instanceof Number value ? value.intValue() : null;
        if (version >= DungeonRotation.VERSION && variant == null) return false;
        int revision = 0;
        long previous = Long.MIN_VALUE;
        for (Object command : commands) {
            if (version >= 5) {
                if (!(operationTimes.get(revision) instanceof Long now) || now < previous) return false;
                replayClock.set(now);
                previous = now;
            }
            var response = sessions.reply(Map.of("type", "command_request", "session_id", "replay", "versions", VERSIONS,
                    "request_id", "r-" + revision, "idempotency_key", "c-" + revision,
                    "expected_revision", revision, "command", command), false, null, variant);
            if (!"command_result".equals(response.get("type")) || !wire.validResponse(response)) {
                return false;
            }
            revision++;
        }
        if (results.size() != 1) return false;
        var actual = new HashMap<>(results.getFirst());
        if (!expected.containsKey("layout_version") && version == 2) actual.remove("layout_version");
        return ContentJson.write(expected).equals(ContentJson.write(actual));
    }

    private static String digest(String projection) {
        try {
            return ContentText.hex(MessageDigest.getInstance("SHA-256").digest(projection.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("Required SHA-256 implementation missing", impossible);
        }
    }
}
