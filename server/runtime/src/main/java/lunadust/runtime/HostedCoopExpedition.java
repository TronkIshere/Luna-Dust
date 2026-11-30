package lunadust.runtime;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Supplier;
import lunadust.rules.ExpeditionConsequences;
import lunadust.rules.Exploration;
import lunadust.rules.ForgeSupplies;
import lunadust.rules.RankedBattle;
import lunadust.rules.StressMind;

/** A detached two-company expedition. The host reconstructs it from pinned inputs and recorded actions before mutation. */
public final class HostedCoopExpedition {
    public record Company(long account, HostedAuthority authority, List<String> roster) {
        public Company { roster = List.copyOf(roster); }

        boolean hasPriestess() {
            return roster.stream().map(authority::rosterRole).anyMatch(LocalSettlement.PRIESTESS::equals);
        }
    }

    public record Window(long decision, long battleSequence, String actor, long owner, Instant deadline) {}
    public record Encounter(long id, String room, long initiator, List<String> frozenActors, Window window) {}
    public record Movement(List<Map<String, Object>> events, Encounter opened, FallenGear.Transfer transfer,
                           Map<String, Long> nextMineralShare) {
        Movement(List<Map<String, Object>> events, Encounter opened) { this(events, opened, null); }
        Movement(List<Map<String, Object>> events, Encounter opened, FallenGear.Transfer transfer) {
            this(events, opened, transfer, Map.of());
        }
    }
    public record Decision(String outcome, String source, Map<String, Object> action, Instant decidedAt, Encounter encounter,
                           List<Map<String, Object>> events) {}
    public record Completion(Map<String, Object> receipt, Map<String, Object> effect) {}
    public record MineralSource(String item, String deposit, int quantity) {}

    public static final class Refused extends RuntimeException {
        public Refused(String reason) { super(reason); }
    }

    private record Player(CoopPartyRules.Company roster, ExpeditionSessions sessions, ExpeditionSessions.Run run) {
        long account() { return roster.account(); }
        Exploration.State state() { return run.snapshot.exploration(); }
        boolean ended() { return state().ending() != null; }
    }

    private static final class Fight {
        final long id;
        final Player initiator;
        final String room;
        final List<CoopPartyRules.Actor> actors;
        final List<Long> participants;
        final RankedBattle battle;
        final CoopCombatDecision engine;
        final Map<Long, Integer> startingStock;
        final Map<Long, Integer> startingOil;
        final Map<Long, Map<String, Integer>> startingField;
        final Map<String, RankedBattle.Unit> baseline;
        final List<RankedBattle.Skill> skills;
        final Map<Long, CoopDecisionPolicy.Receipt> receipts = new HashMap<>();
        CoopCombatDecision.Snapshot snapshot;
        CoopDecisionPolicy.Window window;

        Fight(long id, Player initiator, List<CoopPartyRules.Actor> actors, RankedBattle battle, CoopCombatDecision engine,
              CoopCombatDecision.Snapshot snapshot, Instant openedAt, List<RankedBattle.Unit> baseline) {
            this.id = id;
            this.initiator = initiator;
            room = initiator.state().roomId();
            this.actors = List.copyOf(actors);
            participants = this.actors.stream().map(CoopPartyRules.Actor::account).distinct().toList();
            this.battle = battle;
            this.engine = engine;
            startingStock = snapshot.bandages();
            startingOil = snapshot.oil();
            startingField = snapshot.fieldStock();
            this.baseline = baseline.stream().collect(java.util.stream.Collectors.toUnmodifiableMap(RankedBattle.Unit::id, unit -> unit));
            skills = initiator.run().rules.skills();
            this.snapshot = snapshot;
            if (snapshot.battle().actorId() != null) window = CoopDecisionPolicy.open(1, snapshot.battle(), engine.ownership(), openedAt);
        }

        Encounter describe() {
            Window live = window == null ? null : new Window(window.id(), window.battleSequence(), window.actorId(), window.ownerAccount(), window.deadline());
            return new Encounter(id, room, initiator.account(), actors.stream().map(CoopPartyRules.Actor::id).toList(), live);
        }
    }

    private final Map<Long, Player> players;
    private final String session;
    private final String scenario;
    private final boolean recovery;
    private final Map<String, FallenGear.Transfer> transfers = new TreeMap<>();
    private final Map<Long, Fight> fights = new TreeMap<>();
    private final Map<String, MineralDeposits.Claim> mineralClaims = new HashMap<>();
    private final Map<String, Long> mineralOddRecipients = new HashMap<>();
    private final Map<Long, List<MineralSource>> mined = new HashMap<>();
    private Long sharedRewardInitiator;
    private long nextFight = 1;

    public HostedCoopExpedition(String id, Company first, Company second, String scenario, String difficulty, int seed, Object modifier)
            throws IOException {
        this(id, first, second, scenario, difficulty, seed, modifier, false, null);
    }

    public HostedCoopExpedition(String id, Company first, Company second, String scenario, String difficulty, int seed,
                                Object modifier, boolean recovery, Boolean dustDrop) throws IOException {
        this(id, first, second, scenario, difficulty, seed, modifier, recovery, dustDrop, 4);
    }

    public HostedCoopExpedition(String id, Company first, Company second, String scenario, String difficulty, int seed,
                                Object modifier, boolean recovery, Boolean dustDrop, int layoutVersion) throws IOException {
        this(id, first, second, scenario, difficulty, seed, modifier, recovery, dustDrop, layoutVersion, 0);
    }

    public HostedCoopExpedition(String id, Company first, Company second, String scenario, String difficulty, int seed,
                                Object modifier, boolean recovery, Boolean dustDrop, int layoutVersion, long embarkedAt) throws IOException {
        this(id, first, second, scenario, difficulty, seed, modifier, recovery, dustDrop, layoutVersion, embarkedAt, null);
    }

    public HostedCoopExpedition(String id, Company first, Company second, String scenario, String difficulty, int seed,
                                Object modifier, boolean recovery, Boolean dustDrop, int layoutVersion, long embarkedAt,
                                Integer variant) throws IOException {
        this(id, first, second, scenario, difficulty, seed, modifier, recovery, dustDrop, layoutVersion, embarkedAt,
                variant, false);
    }

    public HostedCoopExpedition(String id, Company first, Company second, String scenario, String difficulty, int seed,
                                Object modifier, boolean recovery, Boolean dustDrop, int layoutVersion, long embarkedAt,
                                Integer variant, boolean forgeEnabled) throws IOException {
        try {
            session = id;
            this.scenario = scenario;
            this.recovery = recovery;
            WorldModifier pinned = modifier == null ? first.authority().cooperativeSessions().cooperativeModifier() : WorldModifier.parse(modifier);
            boolean sharedPriestessRules = first.hasPriestess() || second.hasPriestess();
            Player a = prepare(id, first, scenario, difficulty, seed, pinned, layoutVersion, variant, forgeEnabled, sharedPriestessRules);
            Player b = prepare(id, second, scenario, difficulty, seed, pinned, layoutVersion, variant, forgeEnabled, sharedPriestessRules);
            for (Player player : List.of(a, b)) {
                player.run().embarkedAt = embarkedAt;
                player.run().dustDrop = dustDrop;
                player.run().rewardScenario = scenario;
            }
            CoopPartyRules.validateBoth(a.roster(), b.roster());
            if (!a.state().rulesHash().equals(b.state().rulesHash())) throw new Refused("mismatched_content");
            players = Map.of(a.account(), a, b.account(), b);
        } catch (LocalSettlement.Refused invalid) {
            throw new Refused(invalid.reason);
        }
    }

    private static Player prepare(String id, Company company, String scenario, String difficulty, int seed,
                                  WorldModifier modifier, int layoutVersion, Integer variant, boolean forgeEnabled,
                                  boolean sharedPriestessRules)
            throws IOException, LocalSettlement.Refused {
        var sessions = company.authority().cooperativeSessions();
        var canto = company.authority().cooperativeCanto();
        if (canto != null && (layoutVersion >= DungeonRotation.VERSION || layoutVersion >= 7 && OssuaryDungeon.BOSS.equals(scenario))) {
            canto = new CantoExpeditions(canto.ranked(), null, layoutVersion);
        }
        var run = sessions.prepareCoop(id, company.roster(), scenario, difficulty, seed, modifier, canto, variant, forgeEnabled, sharedPriestessRules);
        var roster = new CoopPartyRules.Company(company.account(), run.party.units().stream()
                .map(unit -> new CoopPartyRules.Member(unit.id(), unit.size())).toList());
        return new Player(roster, sessions, run);
    }

    /** Pin the account pair's starting turns before applying any exploration events. */
    public void enableForge(Map<?, ?> reservedSupplies) {
        for (Player player : players.values()) {
            player.sessions().enableForge(player.run());
            if (reservedSupplies.get(Long.toString(player.account())) instanceof List<?> supplies) {
                var packed = player.sessions().coopSupplies(player.run(), supplies);
                replaceExploration(player, CoopExplorationBridge.replacePack(player.state(), packed));
            }
        }
    }

    public void enableMining(Map<?, ?> oddRecipients) {
        for (var entry : oddRecipients.entrySet()) {
            if (!(entry.getKey() instanceof String mineral) || !(entry.getValue() instanceof Number recipient)
                    || !players.containsKey(recipient.longValue())) {
                throw new IllegalArgumentException("Invalid pinned mineral split");
            }
            mineralOddRecipients.put(mineral, recipient.longValue());
        }
        for (Player player : players.values()) {
            player.run().minerals = player.sessions().mineralCatalogue();
            player.run().mineralOwner = player.account();
            player.run().mineralClaims = mineralClaims;
        }
    }

    public Map<String, Object> pinnedModifier() {
        return players.values().iterator().next().run().modifier.snapshot();
    }

    public String sessionId() { return session; }

    public long partner(long account) { return peer(account).account(); }

    public Long dangerEncounter(long account) {
        Fight fight = activeFight(account);
        return fight != null && fight.actors.stream().anyMatch(actor -> actor.account() == account
                && fight.snapshot.battle().fighter(actor.id()).lastBreath()) ? fight.id : null;
    }

    public boolean earlyExtractionAvailable(long account) {
        Player actor = player(account);
        return !actor.ended() && activeFight(account) == null && !actor.state().objectiveDone()
                && actor.run().engine.availableActions(actor.state()).contains("extract");
    }

    public Completion completion(long account) {
        Player player = player(account);
        if (!player.ended()) return null;
        var receipt = new HashMap<>(player.run().snapshot.settlement());
        if (sharedRewardInitiator != null) {
            long whole = ((Number) receipt.get("dust_awarded")).longValue();
            receipt.put("dust_awarded", whole / 2 + (account == sharedRewardInitiator ? whole % 2 : 0));
        }
        var cargo = claimedGear(account);
        FallenGear.removeCargoFromOrdinaryLoot(receipt, cargo.stream().map(FallenGear.Transfer::packId)
                .collect(java.util.stream.Collectors.toSet()));
        var recorded = Map.copyOf(receipt);
        var deferred = recovery ? FallenGear.deferredIds(player.run().snapshot) : java.util.Set.<String>of();
        var visibleReceipt = FallenGear.deferredReceipt(recorded, deferred);
        if (!cargo.isEmpty()) {
            var additions = cargo.stream().filter(transfer -> keepsClaim(account, transfer))
                    .map(transfer -> Map.of("id", transfer.packId(), "template_id", transfer.item().template())).toList();
            var published = new HashMap<>(visibleReceipt);
            var recovered = new ArrayList<Object>((List<?>) visibleReceipt.get("recovered_gear"));
            recovered.addAll(additions);
            published.put("recovered_gear", List.copyOf(recovered));
            visibleReceipt = Map.copyOf(published);
        }
        return new Completion(visibleReceipt, ExpeditionSessions.cooperativeEffect(session, player.run(), recorded, deferred));
    }

    /** Derives the banked claims from recorded mine actions and this account's actual returned pack. */
    public List<MineralSource> mineralSources(long account, Map<?, ?> receipt) {
        var remaining = new HashMap<String, Integer>();
        for (var entry : (List<?>) receipt.get("returned_pack")) {
            if (entry instanceof Map<?, ?> item && "mineral".equals(item.get("kind"))) {
                remaining.merge((String) item.get("id"), ((Number) item.get("quantity")).intValue(), Math::addExact);
            }
        }
        var returned = new ArrayList<MineralSource>();
        // Field use consumes the oldest indistinguishable units first.
        for (var part : mined.getOrDefault(account, List.of()).reversed()) {
            int left = remaining.getOrDefault(part.item(), 0);
            if (left == 0) continue;
            int count = Math.min(left, part.quantity());
            returned.add(new MineralSource(part.item(), part.deposit(), count));
            remaining.put(part.item(), left - count);
        }
        return List.copyOf(returned.reversed());
    }

    public FallenGear.Origin recoveryOrigin(long account) {
        Player owner = player(account);
        if (!recovery || !owner.ended()) return null;
        var items = FallenGear.unclaimed(owner.run().snapshot);
        return items.isEmpty() ? null : FallenGear.origin(owner.run(), scenario, items);
    }

    public List<FallenGear.Transfer> claimedGear(long account) {
        return transfers.values().stream().filter(row -> row.recipient() == account).toList();
    }

    public boolean keepsClaim(long account, FallenGear.Transfer transfer) {
        Player owner = player(account);
        if (!owner.ended() || owner.state().ending() == Exploration.Ending.PARTY_WIPE) return false;
        var receipt = owner.run().snapshot.settlement();
        return ((List<?>) receipt.get("secured_loot")).contains(transfer.packId())
                || ((List<?>) receipt.get("forfeited_loot")).contains(transfer.packId());
    }

    public Movement explore(long account, Map<?, ?> command, Instant at) {
        Player acting = player(account);
        if (acting.ended() || activeFight(account) != null) throw new Refused("exploration_unavailable");
        if (!(command.get("type") instanceof String kind)) throw new Refused("invalid_command");
        Player other = peer(account);
        var before = acting.state();
        if (kind.equals("mine")) return mine(acting, other, command.get("deposit_id"), at);
        if (kind.equals("loot_corpse")) return lootCorpse(acting, other, command);
        if (kind.equals("recover_gear") && command.get("item_id") instanceof String item
                && transfers.containsKey(FallenGear.inventoryId(account, item))) throw new Refused("fallen_gear_unavailable");
        String feature = acting.run().engine.visibleFeature(before);
        boolean sharedLoot = kind.equals("interact") && (feature.equals("curio") || feature.equals("treasure"));
        boolean canReceive = sharedLoot && !other.ended() && other.state().pendingEncounter() == null
                && other.state().roomId().equals(before.roomId()) && other.state().pack().size() < Exploration.MAX_PACK_SLOTS;
        var overflow = new ArrayList<Exploration.PackItem>(1);
        var accepted = advance(acting, kind, command, canReceive ? overflow::add : null, at);
        var shared = sharedOssuaryStep(acting, other, kind, command, accepted.snapshot(), at);
        var destination = accepted.snapshot().exploration();
        if (destination.pendingEncounter() != null && fights.values().stream().anyMatch(fight ->
                fight.window != null && fight.room.equals(destination.roomId()))) {
            throw new Refused("encounter_already_started");
        }
        if (kind.equals("move")) {
            acting.run().entered(destination, at.toEpochMilli());
            if (shared != null) other.run().entered(shared.exploration(), at.toEpochMilli());
        }
        acting.run().snapshot = accepted.snapshot();
        if (shared != null) other.run().snapshot = shared;
        if (sharedLoot && !other.ended() && destination.resolved().contains(destination.roomId())) {
            replaceExploration(other, CoopExplorationBridge.observeResolution(other.state(), destination, overflow));
        }
        if (acting.state().pendingEncounter() == null) return new Movement(accepted.events(), null);

        var frozen = CoopPartyRules.engage(acting.roster(), position(before), other.roster(), position(other.state()));
        frozen = currentActors(frozen);
        boolean joint = frozen.stream().anyMatch(actor -> actor.account() == other.account());
        if (joint) {
            var entry = CoopExplorationBridge.joinAtTrigger(acting.state(),
                    other.run().withReinforcements(other.state(), at.toEpochMilli()));
            replaceExploration(acting, entry.initiator());
            replaceExploration(other, entry.peer());
        }
        var events = new ArrayList<>(accepted.events());
        Fight fight = openFight(acting, frozen, at, events);
        return new Movement(List.copyOf(events), fight.describe());
    }

    private Movement mine(Player actor, Player other, Object id, Instant at) {
        var state = actor.run().withReinforcements(actor.state(), at.toEpochMilli());
        if (state.pendingEncounter() != null || actor.run().engine.encounterId(state) != null) throw new Refused("invalid_command");
        var deposit = actor.run().deposits(state).stream().filter(node -> node.id().equals(id)).findFirst().orElse(null);
        if (deposit == null) throw new Refused("invalid_command");

        var capacity = new HashMap<Long, Integer>();
        capacity.put(actor.account(), Exploration.mineralCapacity(actor.state().pack(), deposit.mineral()));
        if (!other.ended() && other.state().roomId().equals(state.roomId())) {
            capacity.put(other.account(), Exploration.mineralCapacity(other.state().pack(), deposit.mineral()));
        }
        var harvest = MineralDeposits.collect(deposit, mineralClaims.get(deposit.id()), actor.account(), capacity,
                mineralOddRecipients.get(deposit.mineral()));
        if (harvest == null) throw new Refused(capacity.get(actor.account()) == 0 ? "pack_full" : "invalid_command");
        harvest.collected().forEach((account, units) -> {
            Player owner = player(account);
            replaceExploration(owner, Exploration.carryMinerals(owner.state(), deposit.mineral(), units));
            if (units > 0) mined.computeIfAbsent(account, ignored -> new ArrayList<>())
                    .add(new MineralSource(deposit.mineral(), deposit.id(), units));
        });
        mineralClaims.put(deposit.id(), harvest.claim());
        Map<String, Long> next = Map.of();
        if (harvest.nextOddRecipient() != null) {
            mineralOddRecipients.put(deposit.mineral(), harvest.nextOddRecipient());
            next = Map.of(deposit.mineral(), harvest.nextOddRecipient());
        }
        return new Movement(List.of(ExpeditionSessions.packChanged(actor.state())), null, null, next);
    }

    private static ExpeditionSessions.Transition advance(Player player, String kind, Map<?, ?> command,
            java.util.function.Consumer<Exploration.PackItem> overflow, Instant at) {
        var step = player.sessions().advanceCoopExploration(player.run(), kind, command, overflow, at.toEpochMilli());
        if (step instanceof ExpeditionSessions.Rejected rejected) {
            throw new Refused(Objects.requireNonNullElse(rejected.reason(), "invalid_command"));
        }
        return (ExpeditionSessions.Transition) step;
    }

    private static ExpeditionSessions.Snapshot sharedOssuaryStep(Player acting, Player other, String kind, Map<?, ?> command,
                                                                  ExpeditionSessions.Snapshot accepted, Instant at) {
        var before = acting.run().snapshot;
        if (before.ossuary() == null || other.ended()) return null;
        var peer = other.run().snapshot;
        if (!before.ossuary().equals(accepted.ossuary())) {
            return new ExpeditionSessions.Snapshot(peer.exploration(), peer.fight(), peer.minds(), peer.revealedThrough(),
                    peer.consequences(), peer.settlement(), accepted.ossuary());
        }
        boolean pickedUp = !before.exploration().objectiveDone() && accepted.exploration().objectiveDone();
        String room = before.exploration().roomId();
        boolean extractsTogether = kind.equals("extract") && (room.equals(acting.run().layout.extraction())
                || acting.run().sharedCamp(room));
        if (!kind.equals("move") && !pickedUp && !extractsTogether) return null;
        if (!acting.state().roomId().equals(other.state().roomId())) throw new Refused("partner_not_in_room");
        var peerCommand = command;
        if (pickedUp) {
            var member = other.state().party().stream().filter(value -> !value.dead()).findFirst().orElseThrow();
            peerCommand = Map.of("type", "interact", "member_id", member.id());
        }
        return advance(other, kind, peerCommand, null, at).snapshot();
    }

    private Movement lootCorpse(Player acting, Player owner, Map<?, ?> command) {
        if (!recovery || !(command.get("item_id") instanceof String id) || !roomOpen(acting.state().roomId())) {
            throw new Refused("fallen_gear_unavailable");
        }
        var item = peerCorpse(acting, owner).stream().filter(candidate -> candidate.id().equals(id)).findFirst()
                .orElseThrow(() -> new Refused("fallen_gear_unavailable"));
        var transfer = new FallenGear.Transfer(owner.account(), acting.account(), item,
                FallenGear.origin(owner.run(), scenario, List.of(item)));
        replaceExploration(acting, CoopExplorationBridge.carry(acting.state(), transfer.packId()));
        transfers.put(transfer.packId(), transfer);
        return new Movement(List.of(Map.of("type", "pack_changed", "used_slots", acting.state().pack().size(),
                "capacity", Exploration.MAX_PACK_SLOTS)), null, transfer);
    }

    private boolean roomOpen(String room) {
        return fights.values().stream().noneMatch(fight -> fight.room.equals(room) && fight.window != null);
    }

    private List<FallenGear.Item> peerCorpse(Player acting, Player owner) {
        if (!recovery || !roomOpen(acting.state().roomId()) || acting.ended()) return List.of();
        return ExpeditionConsequences.fallenInRoom(owner.run().snapshot.consequences(), acting.state().roomId()).stream()
                .filter(row -> !row.gear().id().contains(":forge:")
                        && !transfers.containsKey(FallenGear.inventoryId(owner.account(), row.gear().id())))
                .map(row -> {
                    var wear = owner.run().wear.get(FallenGear.inventoryId(owner.account(), row.gear().id()));
                    if (wear != null && row.gear().kind() == ExpeditionConsequences.GearKind.TRINKET) wear = wear.lose(1);
                    return new FallenGear.Item(row.gear().id(), row.gear().templateId(), row.gear().kind(), row.memberId(), row.roomId(), wear);
                }).toList();
    }

    public Decision decide(long account, long encounter, long decision, Object action, Supplier<Instant> clock) {
        player(account);
        Fight fight = findFight(encounter);
        if (!fight.participants.contains(account)) throw new Refused("encounter_unavailable");
        return resolve(fight, new CoopDecisionPolicy.Manual(decision, account, CoopDecisionAction.read(action)), clock);
    }

    public Decision expire(long encounter, long decision, Supplier<Instant> clock) {
        return resolve(findFight(encounter), new CoopDecisionPolicy.Expiry(decision), clock);
    }

    public Encounter encounter(long id) { return findFight(id).describe(); }

    /** Replay applies the recorded action and deadline without consulting the server clock or selecting fallback again. */
    public Decision replay(long encounter, long decision, String source, Object action, Instant decidedAt, Instant nextDeadline) {
        Fight fight = findFight(encounter);
        var previous = fight.window;
        if (previous == null || previous.id() != decision) throw new IllegalStateException("Co-op action does not match replay window");
        var chosen = CoopDecisionAction.read(action);
        var accepted = fight.engine.apply(fight.snapshot, chosen).orElseThrow(() -> new IllegalStateException("Recorded co-op action rejected"));
        var state = accepted.snapshot().battle();
        if ((state.actorId() == null) != (nextDeadline == null)) throw new IllegalStateException("Recorded deadline does not match next battle state");
        var next = nextDeadline == null ? null : CoopDecisionPolicy.restore(Math.incrementExact(decision), state, fight.engine.ownership(), nextDeadline);
        var receipt = new CoopDecisionPolicy.Receipt(decision, previous.actorId(), previous.ownerAccount(),
                CoopDecisionPolicy.Source.valueOf(source.toUpperCase(Locale.ROOT)), chosen, decidedAt);
        accept(fight, receipt, accepted, next);
        return new Decision("applied", source, CoopDecisionAction.write(chosen), decidedAt, fight.describe(), accepted.events());
    }

    private Decision resolve(Fight fight, CoopDecisionPolicy.Trigger trigger, Supplier<Instant> clock) {
        var events = new ArrayList<Map<String, Object>>();
        CoopDecisionPolicy.Store<CoopCombatDecision.Accepted> store = (ignored, transact) -> transact.apply(new CoopDecisionPolicy.Locked<>() {
            public CoopDecisionPolicy.Live live() {
                return fight.window == null ? null : fight.engine.live(fight.window, fight.snapshot, null);
            }
            public CoopDecisionPolicy.Receipt receipt(long decision) { return fight.receipts.get(decision); }
            public Instant now() { return clock.get(); }
            public Optional<CoopDecisionPolicy.Applied<CoopCombatDecision.Accepted>> apply(RankedBattle.Action action) {
                return fight.engine.apply(fight.snapshot, action)
                        .map(accepted -> new CoopDecisionPolicy.Applied<>(accepted, accepted.snapshot().battle()));
            }
            public void save(CoopDecisionPolicy.Receipt receipt, CoopDecisionPolicy.Applied<CoopCombatDecision.Accepted> applied,
                             CoopDecisionPolicy.Window next) {
                var accepted = applied.snapshot();
                events.addAll(accepted.events());
                accept(fight, receipt, accepted, next);
            }
        });
        var outcome = new CoopDecisionPolicy<>(store, fight.skills).resolve(Long.toString(fight.id), trigger);
        var receipt = outcome.receipt();
        return new Decision(RankedSessions.token(outcome.outcome()), receipt == null ? null : RankedSessions.token(receipt.source()),
                receipt == null ? Map.of() : CoopDecisionAction.write(receipt.action()), receipt == null ? null : receipt.decidedAt(),
                fight.describe(), List.copyOf(events));
    }

    private void accept(Fight fight, CoopDecisionPolicy.Receipt receipt, CoopCombatDecision.Accepted accepted,
                        CoopDecisionPolicy.Window next) {
        fight.snapshot = accepted.snapshot();
        applyWear(fight, accepted.events());
        fight.window = next;
        fight.receipts.put(receipt.decisionId(), receipt);
        recordDeaths(fight, accepted.events());
        if (next == null) finish(fight, receipt.decidedAt());
    }

    private void applyWear(Fight fight, List<Map<String, Object>> events) {
        var changed = new java.util.TreeSet<String>();
        String encounter = fight.snapshot.battle().encounterId();
        for (long account : fight.participants) {
            var run = player(account).run();
            for (var event : events) run.recordWear(event, account + ":", encounter, changed);
        }
        var saved = fight.snapshot;
        if (changed.isEmpty() || saved.battle().actorId() == null) return;
        var units = new TreeMap<String, RankedBattle.Unit>();
        for (var actor : fight.actors) {
            if (changed.contains(actor.id())) units.put(actor.id(), player(actor.account()).run()
                    .tune(fight.baseline.get(actor.id()), actor.localId(), saved.battle().light()));
        }
        fight.snapshot = new CoopCombatDecision.Snapshot(fight.battle.refreshGear(saved.battle(), units), saved.minds(),
                saved.revealedThrough(), saved.bandages(), saved.oil(), saved.fieldStock());
    }

    private Fight openFight(Player initiator, List<CoopPartyRules.Actor> actors, Instant at, List<Map<String, Object>> events) {
        var prepared = new TreeMap<Long, RankedSessions.PreparedParty>();
        var bandages = new TreeMap<Long, Integer>();
        var oil = new TreeMap<Long, Integer>();
        var minds = new TreeMap<String, StressMind.State>();
        for (var actor : actors) {
            Player owner = player(actor.account());
            prepared.putIfAbsent(owner.account(), owner.run().party);
            bandages.putIfAbsent(owner.account(), (int) owner.state().pack().stream()
                    .filter(item -> item.kind() == Exploration.ItemKind.SUPPLY && item.id().equals("bandage")).count());
            oil.putIfAbsent(owner.account(), (int) owner.state().pack().stream()
                    .filter(item -> item.kind() == Exploration.ItemKind.SUPPLY && item.id().equals(Exploration.OIL)).count());
            minds.put(actor.id(), owner.run().snapshot.minds().get(actor.localId()));
        }
        var combined = CoopCombatFormation.combine(actors, prepared);
        var expedition = initiator.state();
        var pending = expedition.pendingEncounter();
        var setup = initiator.sessions().prepareBattle(initiator.run(), expedition, combined.features());
        int light = bandages.keySet().stream().mapToInt(owner -> player(owner).state().light()).min().orElseThrow();
        bandages.keySet().forEach(owner -> player(owner).run().battleWorn.clear());
        var deployed = new ArrayList<RankedBattle.Unit>();
        for (int i = 0; i < actors.size(); i++) {
            var actor = actors.get(i);
            var unit = player(actor.account()).run().tune(combined.units().get(i), actor.localId(), light);
            var local = member(player(actor.account()), actor.localId());
            deployed.add(new RankedBattle.Unit(unit.id(), unit.size(), unit.stats(), unit.weaponMin(), unit.weaponMax(), unit.skills(), local.hp(), unit.conditions()));
        }
        long priorSequence = bandages.keySet().stream().mapToLong(owner -> player(owner).state().sequence()).max().orElseThrow();
        int retreat = switch (Exploration.LightBand.at(light)) { case BRIGHT -> 5; case DIM -> 0; case DARK -> -5; case PITCH -> -10; };
        var mind = new ExpeditionMind(combined.minds(), minds, 0);
        var battle = setup.battle();
        var stock = new TreeMap<>(Map.of("bandage", bandages.values().stream().mapToInt(Integer::intValue).sum()));
        var fields = new TreeMap<Long, Map<String, Integer>>();
        for (long account : bandages.keySet()) {
            var owned = new TreeMap<String, Integer>();
            for (String item : ForgeSupplies.COMBAT) {
                int quantity = ForgeSupplies.count(player(account).state().pack(), item);
                if (quantity > 0) {
                    owned.put(item, quantity);
                    stock.merge(item, quantity, Math::addExact);
                }
            }
            fields.put(account, Map.copyOf(owned));
        }
        if (setup.enemies().stream().anyMatch(unit -> unit.id().equals("foe_canto1:root_mother")))
            stock.put(Exploration.OIL, oil.values().stream().mapToInt(Integer::intValue).sum());
        else oil.clear();
        var begun = battle.begin(expedition.seed(), priorSequence, pending.id(), deployed, setup.enemies(), light, retreat, pending.sealed(),
                pending.opening(), stock, mind);
        var engine = new CoopCombatDecision(battle, combined.minds(), actors);
        var snapshot = new CoopCombatDecision.Snapshot(begun.state(), mind.snapshot(), mind.revealedThrough(), bandages, oil, fields);
        long id = nextFight++;
        var fight = new Fight(id, initiator, actors, battle, engine, snapshot, at, combined.units());
        fights.put(id, fight);
        events.addAll(begun.events());
        applyWear(fight, begun.events());
        recordDeaths(fight, begun.events());
        if (fight.window == null) finish(fight, at);
        return fight;
    }

    private void recordDeaths(Fight fight, List<Map<String, Object>> events) {
        for (var event : events) {
            if (!"unit_died".equals(event.get("type"))) continue;
            for (var actor : fight.actors) {
                if (!actor.id().equals(event.get("unit_id"))) continue;
                Player owner = player(actor.account());
                var start = owner.run().snapshot;
                var consequences = ExpeditionConsequences.recordDeath(start.consequences(), actor.localId(), "combat", fight.room, "battle-" + fight.id);
                owner.run().snapshot = new ExpeditionSessions.Snapshot(start.exploration(), null, start.minds(), start.revealedThrough(), consequences,
                        start.settlement(), start.ossuary());
            }
        }
    }

    private void finish(Fight fight, Instant at) {
        var result = fight.snapshot;
        if (sharedRewardInitiator == null && fight.participants.size() == 2 && result.battle().outcome() == RankedBattle.Outcome.VICTORY) {
            sharedRewardInitiator = fight.initiator.account();
        }
        for (long account : fight.participants) {
            Player player = player(account);
            var previous = player.run().snapshot;
            int spent = fight.startingStock.get(account) - result.bandages().get(account);
            int oilSpent = fight.startingOil.getOrDefault(account, 0) - result.oil().getOrDefault(account, 0);
            var fieldSpent = new TreeMap<String, Integer>();
            fight.startingField.getOrDefault(account, Map.of()).forEach((id, before) ->
                    fieldSpent.put(id, before - result.fieldStock().getOrDefault(account, Map.of()).getOrDefault(id, 0)));
            var resolved = CoopExplorationBridge.resolve(player.run().engine, player.state(), account, result.battle(),
                    fight.actors, result.minds(), spent, oilSpent, fieldSpent);
            var minds = new TreeMap<>(previous.minds());
            fight.actors.stream().filter(actor -> actor.account() == account).forEach(actor -> minds.put(actor.localId(), result.minds().get(actor.id())));
            var consequences = previous.consequences();
            if (result.battle().outcome() == RankedBattle.Outcome.VICTORY && resolved.state().ending() == null) {
                player.run().recordBossVictory(result.battle().encounterId());
                if (player.run().recordPatrolVictory(result.battle().encounterId(), fight.room, at.toEpochMilli())) {
                    consequences = ExpeditionConsequences.recordVictory(consequences, "battle-" + fight.id);
                }
            }
            if (!player.state().roomId().equals(resolved.state().roomId())) player.run().entered(resolved.state(), at.toEpochMilli());
            var mind = new ExpeditionMind(player.run().party.minds(), minds, result.revealedThrough());
            player.run().snapshot = ExpeditionSessions.snapshot(player.run(), resolved.state(), null, mind, consequences, resolved.packBeforeEnding());
        }
        if (result.battle().outcome() == RankedBattle.Outcome.VICTORY && fight.participants.size() == 1) {
            Player other = peer(fight.initiator.account());
            if (!other.ended()) {
                other.run().recordPatrolVictory(result.battle().encounterId(), fight.room, at.toEpochMilli());
                replaceExploration(other, CoopExplorationBridge.observeResolution(other.state(), fight.initiator.state(), List.of()));
            }
        }
    }

    public Map<String, Object> view(long account) { return view(account, Instant.now()); }

    public Map<String, Object> view(long account, Instant at) {
        Player player = player(account);
        Fight fight = activeFight(account);
        var view = new HashMap<String, Object>();
        view.put("peer_room_id", peer(account).state().roomId());
        if (fight == null) {
            var shown = new HashMap<>(player.sessions().view(player.run(), player.run().snapshot, at.toEpochMilli()));
            if (player.ended()) shown.put("settlement", completion(account).receipt());
            if (recovery && shown.get("expedition") instanceof Map<?, ?> original) {
                @SuppressWarnings("unchecked")
                var data = new HashMap<>((Map<String, Object>) original);
                var gear = ((List<?>) data.get("fallen_gear")).stream().map(Map.class::cast)
                        .filter(row -> !transfers.containsKey(FallenGear.inventoryId(account, (String) row.get("id")))).toList();
                data.put("fallen_gear", gear);
                if (gear.isEmpty()) data.put("actions", ((List<?>) data.get("actions")).stream()
                        .filter(action -> !action.equals("recover_gear")).toList());
                data.put("peer_corpse_gear", peerCorpse(player, peer(account)).stream().map(item -> Map.of(
                        "id", item.id(), "template_id", item.template(), "member_id", item.member(), "room_id", item.room())).toList());
                data.put("pack", ((List<?>) data.get("pack")).stream().map(Map.class::cast).map(row -> {
                    var transfer = transfers.get(row.get("id"));
                    if (transfer == null) return row;
                    return Map.of("id", transfer.packId(), "kind", "recovered_gear", "template_id", transfer.item().template());
                }).toList());
                shown.put("expedition", Map.copyOf(data));
            }
            view.put("view", Map.copyOf(shown));
            return Map.copyOf(view);
        }
        var state = fight.snapshot.battle();
        var rules = fight.initiator.run().rules;
        var panel = new HashMap<>(rules.combatView(fight.battle, state,
                id -> fight.snapshot.minds().getOrDefault(id, StressMind.initial(0)).stress(), false));
        var projection = fight.engine.projection(rules, fight.snapshot);
        panel.put("frame", RankedSessions.token(projection.frame()));
        panel.put("intents", projection.intents().stream().map(StressMind.VisibleIntent::payload).toList());
        if (fight.window.ownerAccount() != account) {
            panel.put("actions", List.of());
            panel.put("items", List.of());
            panel.put("move_target_ids", List.of());
            panel.put("retreat", Map.of("available", false));
        } else {
            if (fight.snapshot.oil().getOrDefault(account, 0) == 0) {
                panel.put("actions", ((List<?>) panel.get("actions")).stream()
                        .map(Map.class::cast).filter(row -> !"canto1:burn_root_bed".equals(row.get("skill_id"))).toList());
            }
            var owned = new TreeMap<>(fight.snapshot.fieldStock().getOrDefault(account, Map.of()));
            owned.put("bandage", fight.snapshot.bandages().getOrDefault(account, 0));
            panel.put("items", fight.battle.options(state).itemTargets().entrySet().stream()
                    .filter(row -> owned.getOrDefault(row.getKey(), 0) > 0 && !row.getValue().isEmpty())
                    .map(row -> Map.of("item_id", row.getKey(), "target_ids", row.getValue(), "remaining", owned.get(row.getKey())))
                    .toList());
        }
        view.put("view", Map.copyOf(panel));
        view.put("encounter_id", fight.id);
        view.put("decision_id", fight.window.id());
        view.put("deadline_at", fight.window.deadline().toString());
        view.put("turn_owner", Long.toString(fight.window.ownerAccount()));
        view.put("controlled_ids", fight.actors.stream().filter(actor -> actor.account() == account && !state.fighter(actor.id()).dead())
                .map(CoopPartyRules.Actor::id).toList());
        return Map.copyOf(view);
    }

    public Map<String, Object> presentation(long account, String skill, String target) {
        Player player = player(account);
        Fight fight = activeFight(account);
        if (fight == null) {
            var moonwatch = player.sessions().defeatedMoonwatch() || fights.values().stream().anyMatch(previous ->
                    previous.participants.contains(account)
                            && ExpeditionPresentation.MOONWATCH.equals(previous.snapshot.battle().encounterId())
                            && previous.snapshot.battle().outcome() == RankedBattle.Outcome.VICTORY);
            return ExpeditionPresentation.exploration(player.run().snapshot, moonwatch);
        }
        var rules = fight.initiator.run().rules;
        var company = new TreeMap<String, ExpeditionConsequences.Member>();
        for (var actor : fight.actors) {
            var member = ExpeditionPresentation.company(player(actor.account()).run().snapshot).get(actor.localId());
            if (member != null) company.put(actor.id(), member);
        }
        return ExpeditionPresentation.combat(rules, fight.battle, fight.snapshot.battle(), company, fight.snapshot.minds(),
                fight.window.ownerAccount() == account, fight.engine.projection(rules, fight.snapshot).frame() == StressMind.Frame.NORMAL,
                skill, target);
    }

    private List<CoopPartyRules.Actor> currentActors(List<CoopPartyRules.Actor> starting) {
        var actors = new ArrayList<CoopPartyRules.Actor>();
        int rank = 1;
        for (var actor : starting) {
            Player player = player(actor.account());
            if (player.ended() || member(player, actor.localId()).dead()) continue;
            actors.add(new CoopPartyRules.Actor(actor.id(), actor.account(), actor.localId(), rank, actor.size()));
            rank += actor.size();
        }
        return List.copyOf(actors);
    }

    private static Exploration.Member member(Player player, String id) {
        return player.state().party().stream().filter(member -> member.id().equals(id)).findFirst().orElseThrow();
    }

    private static CoopPartyRules.Position position(Exploration.State state) {
        return new CoopPartyRules.Position(state.roomId(), state.pendingEncounter() != null || state.ending() != null);
    }

    private static void replaceExploration(Player player, Exploration.State state) {
        var previous = player.run().snapshot;
        player.run().snapshot = new ExpeditionSessions.Snapshot(state, null, previous.minds(), previous.revealedThrough(),
                previous.consequences(), previous.settlement(), previous.ossuary());
    }

    private Player player(long account) { return Optional.ofNullable(players.get(account)).orElseThrow(() -> new Refused("expedition_unavailable")); }
    private Player peer(long account) { return players.values().stream().filter(player -> player.account() != account).findFirst().orElseThrow(); }
    private Fight findFight(long id) { return Optional.ofNullable(fights.get(id)).orElseThrow(() -> new Refused("encounter_unavailable")); }
    private Fight activeFight(long account) {
        return fights.values().stream().filter(fight -> fight.window != null && fight.participants.contains(account)).findFirst().orElse(null);
    }
}
